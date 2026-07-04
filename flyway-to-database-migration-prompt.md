# Flyway 迁移到 Java 代码迁移方案提示词

我有一个Spring Boot项目，当前使用Flyway管理数据库迁移，会产生很多SQL迁移文件。我想把Flyway删掉，改为一种自研的Java代码管理方式，应用启动时通过JdbcTemplate自动执行DDL来补齐缺失的表结构。

## 你需要完成的工作

1. 分析我项目中所有Flyway迁移文件（src/main/resources/db/migration/ 下的所有SQL文件）
2. 将它们合并整理为幂等的Java ensure方法（多个迁移文件涉及同一张表的要合并为一个方法，取最终状态）
3. 创建DatabaseMigration组件
4. 删除Flyway依赖和配置
5. 保留一个最终状态的schema.sql作为基线

## 实现规范

### 一、DatabaseMigration 组件结构

创建一个 @Component 类，通过 @PostConstruct 在应用启动时自动执行所有迁移逻辑：

```java
package com.xxx.common.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import javax.annotation.PostConstruct;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;

@Component
public class DatabaseMigration {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public DatabaseMigration(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void migrate() throws Exception {
        // 按依赖顺序调用：先建表，再加列，再加索引，最后初始化数据
        ensureUserTable();
        ensureOrderTable();
        ensureConfigTable();
        // ... 其他表
        ensureDefaultData();
    }
}
```

### 二、建表模式

每个表对应一个 private 方法，使用 CREATE TABLE IF NOT EXISTS，保证幂等：

```java
private void ensureUserTable() {
    jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS user (" +
            "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
            "username VARCHAR(50) NOT NULL, " +
            "email VARCHAR(100) NULL, " +
            "status TINYINT NOT NULL DEFAULT 1, " +
            "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
            "updated_at TIMESTAMP NULL DEFAULT NULL, " +
            "UNIQUE KEY uk_username (username)" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
}
```

关键点：
- CREATE TABLE IF NOT EXISTS 保证幂等
- DDL 中写的是表的最终完整结构，不是增量变更
- 多个Flyway迁移文件如果都修改同一张表，合并为一个方法，只保留最终状态
- 如果Flyway中有 V1 建表 + V5 加列 + V8 加索引，合并后 ensureXxxTable() 中直接写完整的最终DDL，包含所有列和索引

### 三、新增列模式

对于Flyway中独立的 ALTER TABLE ADD COLUMN，使用 ensureColumn() 辅助方法：

```java
private void ensureColumn(String tableName, String columnName, String ddl) throws Exception {
    try (Connection conn = dataSource.getConnection()) {
        ResultSet rs = conn.getMetaData().getColumns(null, null, tableName, columnName);
        if (!rs.next()) {
            jdbcTemplate.execute(ddl);
        }
    }
}

// 使用方式：
private void ensureUserMobileColumn() throws Exception {
    ensureColumn("user", "mobile", "ALTER TABLE user ADD COLUMN mobile VARCHAR(20) NULL AFTER nickname");
    // 如果需要给已有数据补充默认值
    jdbcTemplate.update("UPDATE user SET mobile = '' WHERE mobile IS NULL");
}
```

注意：如果这个列已经在 ensureXxxTable() 的 CREATE TABLE IF NOT EXISTS 中包含了，就不要再写 ensureColumn，避免重复。

### 四、新增索引模式

```java
private void ensureIndex(String tableName, String indexName, String ddl) throws Exception {
    try (Connection conn = dataSource.getConnection()) {
        ResultSet rs = conn.getMetaData().getIndexInfo(null, null, tableName, false, false);
        boolean found = false;
        while (rs.next()) {
            if (indexName.equals(rs.getString("INDEX_NAME"))) {
                found = true;
                break;
            }
        }
        if (!found) {
            jdbcTemplate.execute(ddl);
        }
    }
}

// 使用方式：
private void ensureUserMobileIndex() throws Exception {
    ensureIndex("user", "uk_mobile", "ALTER TABLE user ADD UNIQUE KEY uk_mobile (mobile)");
}
```

同理，如果索引已经在 CREATE TABLE IF NOT EXISTS 中定义了，就不用再写 ensureIndex。

### 五、数据初始化模式

检查数据是否存在，不存在才插入：

```java
private void ensureDefaultAdmin() {
    Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM admin_account", Integer.class);
    if (count != null && count > 0) {
        return;
    }
    jdbcTemplate.update("INSERT INTO admin_account (username, password_hash) VALUES (?, ?)",
            "admin", passwordEncoder.encode("Admin@123"));
}
```

### 六、Upsert模式（更新或插入）

用于工具、配置等可变基础数据，有则更新，无则插入：

```java
private void upsertConfig(String key, String value) {
    Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM app_config WHERE config_key = ?", Integer.class, key);
    if (count != null && count > 0) {
        jdbcTemplate.update("UPDATE app_config SET config_value = ?, updated_at = NOW() WHERE config_key = ?",
                value, key);
    } else {
        jdbcTemplate.update("INSERT INTO app_config (config_key, config_value) VALUES (?, ?)",
                key, value);
    }
}
```

### 七、数据清理/修复模式

用于修复脏数据或清理旧数据，执行前先检查表是否存在：

```java
private boolean hasTable(String tableName) throws Exception {
    try (Connection conn = dataSource.getConnection()) {
        ResultSet rs = conn.getMetaData().getTables(null, null, tableName, new String[]{"TABLE"});
        return rs.next();
    }
}

private void cleanupDuplicateRecords() throws Exception {
    if (!hasTable("some_table")) {
        return;
    }
    jdbcTemplate.update("DELETE FROM some_table WHERE id IN (...去重SQL...)");
}
```

### 八、Flyway迁移文件转Java方法的合并规则

将现有Flyway SQL文件转为Java方法时，按以下规则合并：

1. V1__create_user_table.sql（CREATE TABLE）→ ensureUserTable()，改为 CREATE TABLE IF NOT EXISTS，写入最终完整结构
2. V5__add_mobile_to_user.sql（ALTER TABLE ADD COLUMN）→ 如果 ensureUserTable() 中还没有这个列，就补进DDL里；如果有单独的表在迁移文件中只有ALTER没有CREATE，则用 ensureColumn()
3. V8__add_index_on_user_mobile.sql（ALTER TABLE ADD INDEX）→ 补进 ensureUserTable() 的DDL里；或者用 ensureIndex()
4. V2__insert_default_data.sql、V6__update_default_data.sql（DML）→ 合并为 ensureDefaultXxxData()，用 count 检查或 upsert 实现幂等
5. 最终每个表只对应一个 ensure 方法（包含完整的列和索引），而不是多个增量方法

### 九、migrate() 方法的调用顺序

确保顺序正确，先建表再加列再加索引再插数据：

```java
@PostConstruct
public void migrate() throws Exception {
    // 第一层：基础表（无外键依赖）
    ensureAdminAccountTable();
    ensureUserTable();
    ensureConfigTable();
    ensureContentTable();
    
    // 第二层：依赖基础表的业务表
    ensureOrderTable();            // 依赖 user 表
    ensureGenerationRecordTable(); // 依赖 user 表
    
    // 第三层：新增列（确保表已存在）
    ensureUserMobileColumn();
    ensureOrderPayMethodColumn();
    
    // 第四层：新增索引
    ensureUserMobileIndex();
    
    // 第五层：数据初始化
    ensureDefaultAdmin();
    ensureDefaultConfig();
    ensureDefaultTools();
}
```

### 十、删除Flyway的步骤

1. 删除 pom.xml 或 build.gradle 中的 flyway-core 依赖
2. 删除 src/main/resources/db/migration/ 下所有 SQL 迁移文件
3. 删除 application.yml / application.properties 中所有 spring.flyway.* 配置
4. 数据库中已有的 flyway_schema_history 表可以保留（不影响运行），也可以手动删除
5. 数据库中已有的业务表保留不动，新的变更通过 DatabaseMigration 执行
6. 在项目根目录保留一个 schema.sql 作为数据库基线快照（所有表的最终CREATE语句）

### 十一、关键设计原则总结

- 每个 ensure 方法都是幂等的，重复执行不会报错、不会丢数据
- CREATE TABLE IF NOT EXISTS 是建表的唯一方式
- ensureColumn() 是给已有表加列的方式（如果列没有在建表DDL中包含）
- ensureIndex() 是给已有表加索引的方式（如果索引没有在建表DDL中包含）
- 数据初始化用 count 检查或 upsert 保证幂等
- migrate() 方法按依赖顺序调用
- 新增表/列时只需要添加新的 ensure 方法并在 migrate() 中调用即可
- schema.sql 只作为基线参考，不参与运行时迁移

请按以上规范，帮我完成从Flyway到Java代码迁移的全部工作。
