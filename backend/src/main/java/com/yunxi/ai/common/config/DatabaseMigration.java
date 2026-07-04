package com.yunxi.ai.common.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;

@Component
public class DatabaseMigration {

    private static final Logger log = LoggerFactory.getLogger(DatabaseMigration.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public DatabaseMigration(DataSource dataSource, JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder, ObjectMapper objectMapper) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void migrate() throws Exception {
        ensureAdminAccountTable();
        ensureDefaultAdmin();
        ensureAuthTokenTable();
        ensureContentTables();
        ensureAnnouncementTable();
        ensureTutorialTables();
        ensureArticleChannelTable();
        ensureMailTemplateTable();
        ensureMemberPackageTable();
        ensureMemberPackageTypeColumn();
        ensureMemberPackageGiftColumn();
        ensureMemberPackageCommissionColumn();
        ensureMemberPackageRightBadgeColumn();
        ensureMemberOrderTable();
        ensureMemberOrderColumns();
        ensureProfileMenuTable();
        ensureUserEmailColumns();
        ensureUserMobileIndex();
        ensureUserAgentColumns();
        ensureUserInviteColumns();
        ensureAgentCommissionTable();
        ensureUserPaymentAccountColumns();
        ensureAgentWithdrawalTable();
        ensureEmailVerificationTable();
        ensureSmsVerificationTable();
        ensureDefaultContent();
        ensureDefaultTutorialData();
        ensureDefaultArticleChannels();
        ensureDefaultAgentPackages();
        ensureDefaultMailTemplates();
        ensureProfileMenuRoutes();
        ensureToolCategoryTable();
        ensureToolCategoryModelCodeColumn();
        ensureAiToolTable();
        ensureDefaultToolCategories();
        ensureAiProviderTable();
        ensureDefaultProviders();
        ensureAiModelTable();
        ensureAiModelRuntimeColumns();
        ensureToolModelCodeColumn();
        ensureDefaultTools();
        ensureRemoveAiTraceStyleOptions();
        ensureArticleLengthOptions();
        cleanupRemovedDefaultTools();
        cleanupDuplicateRoleChatHistory();
        ensureHumanizedRoleChatPrompts();
        ensureDefaultModels();
    }

    private void ensureAdminAccountTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS admin_account (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "username VARCHAR(50) NOT NULL, " +
                "password_hash VARCHAR(255) NOT NULL, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_username (username)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureDefaultAdmin() {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM admin_account", Integer.class);
        if (count != null && count > 0) {
            return;
        }
        // 安全修复：默认密码从环境变量读取，未配置时使用 Admin@123 并打印警告强制要求修改
        String defaultPassword = System.getenv("YUNXI_ADMIN_DEFAULT_PASSWORD");
        if (defaultPassword == null || defaultPassword.trim().isEmpty()) {
            defaultPassword = "Admin@123";
            log.warn("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
            log.warn("!! SECURITY WARNING: YUNXI_ADMIN_DEFAULT_PASSWORD 环境变量未设置");
            log.warn("!! 使用默认密码 admin/Admin@123，请在登录后立即修改！");
            log.warn("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
        }
        String defaultUsername = System.getenv("YUNXI_ADMIN_DEFAULT_USERNAME");
        if (defaultUsername == null || defaultUsername.trim().isEmpty()) {
            defaultUsername = "admin";
        }
        jdbcTemplate.update(
                "INSERT INTO admin_account (username, password_hash) VALUES (?, ?)",
                defaultUsername,
                passwordEncoder.encode(defaultPassword)
        );
    }

    private void ensureAuthTokenTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS auth_token (" +
                "token VARCHAR(64) PRIMARY KEY, " +
                "user_id BIGINT NOT NULL, " +
                "expires_at DATETIME NOT NULL, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "KEY idx_user_id (user_id), " +
                "KEY idx_expires_at (expires_at)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureContentTables() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS app_content (" +
                "code VARCHAR(50) PRIMARY KEY, " +
                "title VARCHAR(100) NOT NULL, " +
                "content MEDIUMTEXT NOT NULL, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS app_config (" +
                "config_key VARCHAR(80) PRIMARY KEY, " +
                "config_value MEDIUMTEXT NULL, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS user_feedback (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "user_id BIGINT NULL, " +
                "feedback_type VARCHAR(30) NOT NULL, " +
                "content VARCHAR(1000) NOT NULL, " +
                "contact VARCHAR(100) NULL, " +
                "status VARCHAR(30) NOT NULL DEFAULT 'PENDING', " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "KEY idx_status_created (status, created_at), " +
                "KEY idx_user_id (user_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureAnnouncementTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS app_announcement (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "title VARCHAR(100) NOT NULL, " +
                "content MEDIUMTEXT NOT NULL, " +
                "enabled TINYINT NOT NULL DEFAULT 0, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "KEY idx_enabled_sort (enabled, sort_order, id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureTutorialTables() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS tutorial_category (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "name VARCHAR(50) NOT NULL, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "enabled TINYINT NOT NULL DEFAULT 1, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "KEY idx_enabled_sort (enabled, sort_order, id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS tutorial_article (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "category_id BIGINT NULL, " +
                "title VARCHAR(120) NOT NULL, " +
                "summary VARCHAR(255) NULL, " +
                "cover_url VARCHAR(500) NULL, " +
                "content MEDIUMTEXT NOT NULL, " +
                "view_count BIGINT NOT NULL DEFAULT 0, " +
                "enabled TINYINT NOT NULL DEFAULT 1, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "KEY idx_category_enabled (category_id, enabled, sort_order, id), " +
                "KEY idx_enabled_sort (enabled, sort_order, id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureArticleChannelTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS article_channel (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "name VARCHAR(50) NOT NULL, " +
                "hot TINYINT NOT NULL DEFAULT 0, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "enabled TINYINT NOT NULL DEFAULT 1, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "KEY idx_enabled_sort (enabled, sort_order, id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureMailTemplateTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS mail_template (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "name VARCHAR(100) NOT NULL, " +
                "template_type VARCHAR(30) NOT NULL, " +
                "subject VARCHAR(200) NOT NULL, " +
                "content MEDIUMTEXT NOT NULL, " +
                "enabled TINYINT NOT NULL DEFAULT 0, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "KEY idx_type_enabled (template_type, enabled), " +
                "KEY idx_type_created (template_type, id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureMemberPackageTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS member_package (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "package_type VARCHAR(20) NOT NULL DEFAULT 'MEMBER', " +
                "name VARCHAR(100) NOT NULL, " +
                "description VARCHAR(255) NULL, " +
                "price DECIMAL(10, 2) NOT NULL, " +
                "original_price DECIMAL(10, 2) NULL, " +
                "generate_count INT NOT NULL DEFAULT 0, " +
                "valid_days INT NOT NULL DEFAULT 30, " +
                "badge_text VARCHAR(50) NULL, " +
                "right_badge_text VARCHAR(50) NULL, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "enabled TINYINT NOT NULL DEFAULT 1, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_name (name), " +
                "KEY idx_type_enabled_sort (package_type, enabled, sort_order), " +
                "KEY idx_enabled_sort (enabled, sort_order)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureMemberPackageTypeColumn() throws Exception {
        ensureColumn("member_package", "package_type", "ALTER TABLE member_package ADD COLUMN package_type VARCHAR(20) NOT NULL DEFAULT 'MEMBER' AFTER id");
        ensureIndex("member_package", "idx_type_enabled_sort", "ALTER TABLE member_package ADD KEY idx_type_enabled_sort (package_type, enabled, sort_order)");
        jdbcTemplate.update("UPDATE member_package SET package_type = 'MEMBER' WHERE package_type IS NULL OR package_type = ''");
    }

    private void ensureMemberPackageGiftColumn() throws Exception {
        ensureColumn("member_package", "gift_member_days", "ALTER TABLE member_package ADD COLUMN gift_member_days INT NULL AFTER valid_days");
        jdbcTemplate.update("UPDATE member_package SET gift_member_days = 90 WHERE package_type = 'AGENT' AND name = '初级代理' AND gift_member_days IS NULL");
        jdbcTemplate.update("UPDATE member_package SET gift_member_days = 0 WHERE package_type = 'AGENT' AND name = '高级代理' AND gift_member_days IS NULL");
    }

    private void ensureMemberPackageCommissionColumn() throws Exception {
        ensureColumn("member_package", "commission_rate", "ALTER TABLE member_package ADD COLUMN commission_rate DECIMAL(5, 2) NULL AFTER gift_member_days");
        jdbcTemplate.update("UPDATE member_package SET commission_rate = 30 WHERE package_type = 'AGENT' AND name = '初级代理' AND commission_rate IS NULL");
        jdbcTemplate.update("UPDATE member_package SET commission_rate = 50 WHERE package_type = 'AGENT' AND name = '高级代理' AND commission_rate IS NULL");
        jdbcTemplate.update("UPDATE member_package SET commission_rate = 0 WHERE package_type = 'AGENT' AND commission_rate IS NULL");
    }

    private void ensureMemberPackageRightBadgeColumn() throws Exception {
        ensureColumn("member_package", "right_badge_text", "ALTER TABLE member_package ADD COLUMN right_badge_text VARCHAR(50) NULL AFTER badge_text");
    }

    private void ensureMemberOrderTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS member_order (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "order_no VARCHAR(64) NOT NULL, " +
                "user_id BIGINT NOT NULL, " +
                "package_id BIGINT NOT NULL, " +
                "package_type VARCHAR(20) NOT NULL, " +
                "package_name VARCHAR(100) NOT NULL, " +
                "pay_method VARCHAR(20) NOT NULL, " +
                "amount DECIMAL(10, 2) NOT NULL, " +
                "status VARCHAR(30) NOT NULL DEFAULT 'PENDING', " +
                "pay_url VARCHAR(1000) NULL, " +
                "third_trade_no VARCHAR(100) NULL, " +
                "paid_at DATETIME NULL, " +
                "benefits_granted_at DATETIME NULL, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_order_no (order_no), " +
                "KEY idx_user_created (user_id, created_at), " +
                "KEY idx_status_created (status, created_at)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureMemberOrderColumns() throws Exception {
        ensureColumn("member_order", "order_no", "ALTER TABLE member_order ADD COLUMN order_no VARCHAR(64) NOT NULL DEFAULT ''");
        ensureColumn("member_order", "user_id", "ALTER TABLE member_order ADD COLUMN user_id BIGINT NOT NULL DEFAULT 0");
        ensureColumn("member_order", "package_id", "ALTER TABLE member_order ADD COLUMN package_id BIGINT NOT NULL DEFAULT 0");
        ensureColumn("member_order", "package_type", "ALTER TABLE member_order ADD COLUMN package_type VARCHAR(20) NOT NULL DEFAULT 'MEMBER'");
        ensureColumn("member_order", "package_name", "ALTER TABLE member_order ADD COLUMN package_name VARCHAR(100) NOT NULL DEFAULT ''");
        ensureColumn("member_order", "pay_method", "ALTER TABLE member_order ADD COLUMN pay_method VARCHAR(20) NOT NULL DEFAULT ''");
        ensureColumn("member_order", "amount", "ALTER TABLE member_order ADD COLUMN amount DECIMAL(10, 2) NOT NULL DEFAULT 0");
        ensureColumn("member_order", "status", "ALTER TABLE member_order ADD COLUMN status VARCHAR(30) NOT NULL DEFAULT 'PENDING'");
        ensureColumn("member_order", "pay_url", "ALTER TABLE member_order ADD COLUMN pay_url VARCHAR(1000) NULL");
        ensureColumn("member_order", "third_trade_no", "ALTER TABLE member_order ADD COLUMN third_trade_no VARCHAR(100) NULL");
        ensureColumn("member_order", "paid_at", "ALTER TABLE member_order ADD COLUMN paid_at DATETIME NULL");
        ensureColumn("member_order", "benefits_granted_at", "ALTER TABLE member_order ADD COLUMN benefits_granted_at DATETIME NULL AFTER paid_at");
        ensureColumn("member_order", "created_at", "ALTER TABLE member_order ADD COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP");
        ensureColumn("member_order", "updated_at", "ALTER TABLE member_order ADD COLUMN updated_at TIMESTAMP NULL DEFAULT NULL");
        normalizeLegacyMemberOrderColumns();
        ensureIndex("member_order", "uk_order_no", "ALTER TABLE member_order ADD UNIQUE KEY uk_order_no (order_no)");
        ensureIndex("member_order", "idx_status_created", "ALTER TABLE member_order ADD KEY idx_status_created (status, created_at)");
        ensureIndex("member_order", "idx_user_created", "ALTER TABLE member_order ADD KEY idx_user_created (user_id, created_at)");
    }

    private void normalizeLegacyMemberOrderColumns() throws Exception {
        if (hasColumn("member_order", "pay_channel")) {
            jdbcTemplate.execute("ALTER TABLE member_order MODIFY COLUMN pay_channel VARCHAR(30) NOT NULL DEFAULT ''");
            jdbcTemplate.update("UPDATE member_order SET pay_method = pay_channel WHERE (pay_method IS NULL OR pay_method = '') AND pay_channel IS NOT NULL AND pay_channel <> ''");
        }
        if (hasColumn("member_order", "pay_status")) {
            jdbcTemplate.execute("ALTER TABLE member_order MODIFY COLUMN pay_status VARCHAR(30) NOT NULL DEFAULT 'PENDING'");
            jdbcTemplate.update("UPDATE member_order SET status = pay_status WHERE (status IS NULL OR status = '') AND pay_status IS NOT NULL AND pay_status <> ''");
        }
    }

    private void ensureProfileMenuTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS profile_menu (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "code VARCHAR(50) NOT NULL, " +
                "name VARCHAR(50) NOT NULL, " +
                "icon VARCHAR(255) NULL, " +
                "action_type VARCHAR(30) NOT NULL, " +
                "action_value VARCHAR(500) NULL, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "enabled TINYINT NOT NULL DEFAULT 1, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_code (code), " +
                "KEY idx_enabled_sort (enabled, sort_order)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureUserEmailColumns() throws Exception {
        ensureColumn("sys_user", "email", "ALTER TABLE sys_user ADD COLUMN email VARCHAR(100) NULL AFTER mobile");
        ensureIndex("sys_user", "uk_email", "ALTER TABLE sys_user ADD UNIQUE KEY uk_email (email)");
    }

    private void ensureUserMobileIndex() throws Exception {
        ensureColumn("sys_user", "mobile", "ALTER TABLE sys_user ADD COLUMN mobile VARCHAR(20) NULL AFTER username");
        ensureIndex("sys_user", "uk_mobile", "ALTER TABLE sys_user ADD UNIQUE KEY uk_mobile (mobile)");
    }

    private void ensureUserAgentColumns() throws Exception {
        ensureColumn("sys_user", "agent_level", "ALTER TABLE sys_user ADD COLUMN agent_level VARCHAR(100) NULL AFTER member_expire_time");
        ensureColumn("sys_user", "agent_expire_time", "ALTER TABLE sys_user ADD COLUMN agent_expire_time DATETIME NULL AFTER agent_level");
        ensureIndex("sys_user", "idx_agent_expire_time", "ALTER TABLE sys_user ADD KEY idx_agent_expire_time (agent_expire_time)");
    }

    private void ensureUserInviteColumns() throws Exception {
        ensureColumn("sys_user", "invite_code", "ALTER TABLE sys_user ADD COLUMN invite_code VARCHAR(32) NULL AFTER agent_expire_time");
        ensureColumn("sys_user", "inviter_user_id", "ALTER TABLE sys_user ADD COLUMN inviter_user_id BIGINT NULL AFTER invite_code");
        ensureIndex("sys_user", "uk_invite_code", "ALTER TABLE sys_user ADD UNIQUE KEY uk_invite_code (invite_code)");
        ensureIndex("sys_user", "idx_inviter_user_id", "ALTER TABLE sys_user ADD KEY idx_inviter_user_id (inviter_user_id)");
    }

    private void ensureUserPaymentAccountColumns() throws Exception {
        ensureColumn("sys_user", "alipay_real_name", "ALTER TABLE sys_user ADD COLUMN alipay_real_name VARCHAR(50) NULL AFTER inviter_user_id");
        ensureColumn("sys_user", "alipay_account", "ALTER TABLE sys_user ADD COLUMN alipay_account VARCHAR(100) NULL AFTER alipay_real_name");
    }

    private void ensureAgentCommissionTable() throws Exception {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS agent_commission_record (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "agent_user_id BIGINT NOT NULL, " +
                "buyer_user_id BIGINT NOT NULL, " +
                "order_no VARCHAR(64) NOT NULL, " +
                "package_id BIGINT NOT NULL, " +
                "package_name VARCHAR(100) NOT NULL, " +
                "order_amount DECIMAL(10, 2) NOT NULL, " +
                "commission_rate DECIMAL(5, 2) NOT NULL DEFAULT 0, " +
                "commission_amount DECIMAL(10, 2) NOT NULL DEFAULT 0, " +
                "status VARCHAR(30) NOT NULL DEFAULT 'SETTLED', " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_order_no (order_no), " +
                "KEY idx_agent_created (agent_user_id, created_at), " +
                "KEY idx_buyer_user_id (buyer_user_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        ensureIndex("agent_commission_record", "idx_agent_status_created", "ALTER TABLE agent_commission_record ADD KEY idx_agent_status_created (agent_user_id, status, created_at, id)");
        ensureIndex("agent_commission_record", "idx_agent_package_created", "ALTER TABLE agent_commission_record ADD KEY idx_agent_package_created (agent_user_id, package_id, created_at, id)");
        ensureIndex("agent_commission_record", "idx_agent_buyer_package", "ALTER TABLE agent_commission_record ADD KEY idx_agent_buyer_package (agent_user_id, buyer_user_id, package_id)");
    }

    private void ensureAgentWithdrawalTable() throws Exception {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS agent_withdrawal_order (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "order_no VARCHAR(64) NOT NULL, " +
                "user_id BIGINT NOT NULL, " +
                "real_name VARCHAR(50) NOT NULL, " +
                "account VARCHAR(100) NOT NULL, " +
                "amount DECIMAL(10, 2) NOT NULL, " +
                "actual_amount DECIMAL(10, 2) NOT NULL, " +
                "status VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW', " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_order_no (order_no), " +
                "KEY idx_user_created (user_id, created_at), " +
                "KEY idx_status_created (status, created_at)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        ensureIndex("agent_withdrawal_order", "idx_user_status_created", "ALTER TABLE agent_withdrawal_order ADD KEY idx_user_status_created (user_id, status, created_at, id)");
    }

    private void ensureEmailVerificationTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS email_verification_code (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "email VARCHAR(100) NOT NULL, " +
                "scene VARCHAR(30) NOT NULL, " +
                "code_hash VARCHAR(255) NOT NULL, " +
                "expires_at DATETIME NOT NULL, " +
                "used_at DATETIME NULL, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "KEY idx_email_scene_created (email, scene, created_at), " +
                "KEY idx_expires_at (expires_at)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureSmsVerificationTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS sms_verification_code (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "mobile VARCHAR(20) NOT NULL, " +
                "scene VARCHAR(30) NOT NULL, " +
                "code_hash VARCHAR(255) NOT NULL, " +
                "expires_at DATETIME NOT NULL, " +
                "used_at DATETIME NULL, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "KEY idx_mobile_scene_created (mobile, scene, created_at), " +
                "KEY idx_expires_at (expires_at)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureDefaultContent() {
        upsertContentIfMissing("TERMS", "服务协议", "欢迎使用云羲AI。请在使用服务前仔细阅读本协议，继续使用即表示您已理解并同意本协议内容。");
        upsertContentIfMissing("PRIVACY", "隐私政策", "云羲AI重视您的隐私保护。我们会在提供服务所必需的范围内收集和使用信息，并采取合理措施保护您的数据安全。");
        upsertContentIfMissing("TUTORIAL", "平台使用教程&技巧", "欢迎使用云羲AI。\n\n您可以在后台内容配置中编辑平台使用教程、工具技巧、常见问题等内容。");
        upsertContentIfMissing("AGENT_NOTICE", "代理开通须知", "推广期间必须遵守国家相关法律法规，遵守微信平台相关规则，不能违反任何法律法规和相关规则。\n\n必须以真实产品情况进行推广，不能过分夸大宣传或作出虚假承诺。");
        upsertContentIfMissing("PAYMENT_AGREEMENT", "支付协议", defaultPaymentAgreement());
        upsertContentIfMissing("WITHDRAWAL_RULES", "提现规则", "1、请仔细核对您的提现信息，如果因信息填写错误导致转账失败或转给他人，责任自负；\n\n2、提现金额需大于等于1.0小于等于1000元之间的整数；\n\n3、提现需工作日1天的审核周期，审核通过后立即到账；\n\n4、提现手续费:3%；\n\n5、任务余额提现一天不超过1次。");
        upsertConfigIfMissing("customer_service_qr_url", "");
        upsertConfigIfMissing("customer_service_time", "09:00 - 12:00 至 13:30 - 18:00");
        upsertConfigIfMissing("customer_service_tip", "请勿着急，客服会在第一时间处理。");
        upsertConfigIfMissing("free_trial_generate_count", "10");
        upsertConfigIfMissing("mail_host", "");
        upsertConfigIfMissing("mail_port", "465");
        upsertConfigIfMissing("mail_username", "");
        upsertConfigIfMissing("mail_password", "");
        upsertConfigIfMissing("mail_from", "");
        upsertConfigIfMissing("mail_sender_name", "云羲AI");
        upsertConfigIfMissing("mail_smtp_auth", "1");
        upsertConfigIfMissing("mail_starttls_enable", "0");
        upsertConfigIfMissing("mail_ssl_enable", "1");
        upsertConfigIfMissing("mail_code_expire_minutes", "10");
        upsertConfigIfMissing("custom_mail_subject", "云羲AI通知");
        upsertConfigIfMissing("custom_mail_content", "<p>您好，{{用户名}}：</p><p>这里是云羲AI给您的通知内容。</p>");
        upsertConfigIfMissing("sms_enabled", "0");
        upsertConfigIfBlank("sms_provider", "ALIYUN_DYPNS");
        upsertConfigIfBlank("sms_endpoint", "https://dypnsapi.aliyuncs.com/");
        upsertConfigIfMissing("sms_access_key_id", "");
        upsertConfigIfMissing("sms_access_key_secret", "");
        upsertConfigIfBlank("sms_sign_name", "速通互联验证码");
        upsertConfigIfBlank("sms_template_code", "100001");
        upsertConfigIfMissing("sms_code_expire_minutes", "10");
        upsertConfigIfMissing("login_logo_url", "");
        upsertConfigIfBlank("password_login_enabled", "1");
        upsertConfigIfBlank("mobile_login_enabled", "1");
        upsertConfigIfBlank("wechat_login_enabled", "1");
        upsertConfigIfMissing("wechat_login_icon", "");
        upsertConfigIfBlank("account_login_icon", "/icons/account-login.png");
        upsertConfigIfBlank("mobile_login_icon", "/icons/mobile-login.png");
        upsertConfigIfBlank("tab_home_icon", "/icons/tab-home.png");
        upsertConfigIfBlank("tab_template_icon", "/icons/tab-template.png");
        upsertConfigIfBlank("tab_history_icon", "/icons/tab-history.png");
        upsertConfigIfBlank("tab_profile_icon", "/icons/tab-profile.png");
        upsertConfigIfBlank("wechat_pay_icon", "/icons/wechat-pay.png");
        upsertConfigIfBlank("alipay_icon", "/icons/alipay.png");
        upsertConfigIfBlank("member_promo_icon", "/icons/member-promo.png");
        upsertConfigIfBlank("agent_promo_icon", "/icons/agent-promo.png");
        upsertConfigIfMissing("home_hero_image", "");
    }

    private void ensureDefaultTutorialData() {
        Integer categoryCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tutorial_category", Integer.class);
        if (categoryCount == null || categoryCount == 0) {
            jdbcTemplate.update("INSERT INTO tutorial_category (name, sort_order, enabled) VALUES (?, ?, 1)", "使用教程", 10);
        }
        Integer articleCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tutorial_article", Integer.class);
        if (articleCount != null && articleCount > 0) {
            return;
        }
        Long categoryId = jdbcTemplate.queryForObject("SELECT id FROM tutorial_category ORDER BY sort_order ASC, id ASC LIMIT 1", Long.class);
        jdbcTemplate.update(
                "INSERT INTO tutorial_article (category_id, title, summary, cover_url, content, view_count, enabled, sort_order) VALUES (?, ?, ?, ?, ?, 0, 1, 10)",
                categoryId,
                "平台使用方法",
                "平台使用方法",
                "",
                "欢迎使用云羲AI。\n\n您可以在后台教程管理中添加平台使用教程、工具技巧、常见问题等文章。"
        );
    }

    private void ensureDefaultArticleChannels() {
        String[] names = new String[] {"全部", "综艺", "科普", "养老", "法律", "汽车", "搞笑", "情感", "影视", "生活", "热点", "科技", "娱乐", "财经", "国际", "体育"};
        for (int i = 0; i < names.length; i++) {
            upsertArticleChannelIfMissing(names[i], "全部".equals(names[i]) ? 0 : 1, (i + 1) * 10);
        }
    }

    private String defaultPaymentAgreement() {
        return "欢迎您使用本平台提供的虚拟产品服务！本协议是平台运营方（以下简称“我们”或“平台”）与您（以下简称“用户”或“您”）之间关于您购买、使用平台虚拟产品的具有法律约束力的协议。请您务必审慎阅读、充分理解本协议各条款内容，特别是免除或限制责任的条款、法律适用和争议解决条款。如您对协议内容有任何疑问，可联系平台客服进行咨询。\n\n" +
                "当您点击“同意”或“支付”按钮，或以任何方式确认接受本协议并完成支付行为，即视为您已充分理解并同意接受本协议的全部内容。如您不同意本协议，请您立即停止购买行为。\n\n" +
                "第一条 定义\n" +
                "1.1 云羲AI平台，包括但不限于其网站、移动应用程序、小程序及其他客户端。\n" +
                "1.2 虚拟产品：指您通过平台支付法定货币后获得的、仅限于在平台内使用的非实物产品，包括但不限于会员特权、代理特权、数字内容、增值服务等。\n\n" +
                "第二条 协议范围与变更\n" +
                "2.1 本协议内容同时包括平台已经发布或将来可能发布的各类规则、规范、公告、通知等，上述内容均为本协议不可分割的组成部分，与本协议具有同等法律效力。\n" +
                "2.2 平台有权根据法律法规变化、运营策略调整等原因修订本协议。修改后的协议会按法定程序在平台公布或以其他合理方式通知您。如您不同意变更，您应停止使用本服务；如您在变更生效后继续使用，则视为您同意变更后的协议。\n\n" +
                "第三条 购买与支付\n" +
                "3.1 您可通过平台指定的官方支付渠道购买虚拟产品。请您务必使用官方渠道，切勿轻信任何第三方代充服务，否则因此造成的损失由您自行承担。\n" +
                "3.2 虚拟产品与法定货币的兑换比例以支付页面实时显示为准。平台有权根据运营情况调整兑换比例，但调整前已完成的交易不受影响。\n" +
                "3.3 支付成功后，相应虚拟产品将发放至您的平台账户。支付成功即视为您与平台之间的购买合同成立并生效。\n\n" +
                "第四条 退款与售后\n" +
                "4.1 基于虚拟产品的特殊属性，除法律法规另有规定或平台技术原因导致您未收到虚拟产品、购买的产品无法按约定正常使用外，平台不支持退款。\n" +
                "4.2 如您在支付后未收到对应权益，请及时联系平台客服，我们将根据支付记录和账户情况协助核实处理。";
    }

    private void ensureDefaultAgentPackages() {
        upsertAgentPackageIfMissing("初级代理", "永久享受下级消费30%奖励；赠送三个月会员", "99.00", "196.00", 0, "限时特惠", 10);
        upsertAgentPackageIfMissing("高级代理", "永久享受下级消费50%奖励；赠送永久会员；联系客服领取引流获客教程", "598.00", "980.00", 0, "限时特惠", 20);
    }

    private void upsertAgentPackageIfMissing(String name, String description, String price, String originalPrice,
                                             int validDays, String badgeText, int sortOrder) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM member_package WHERE name = ?",
                Integer.class,
                name
        );
        if (count != null && count > 0) {
            jdbcTemplate.update("UPDATE member_package SET package_type = 'AGENT' WHERE name = ?", name);
            jdbcTemplate.update("UPDATE member_package SET gift_member_days = ? WHERE name = ? AND gift_member_days IS NULL", "初级代理".equals(name) ? 90 : 0, name);
            jdbcTemplate.update("UPDATE member_package SET commission_rate = ? WHERE name = ? AND commission_rate IS NULL", "初级代理".equals(name) ? 30 : 50, name);
            return;
        }
        jdbcTemplate.update(
                "INSERT INTO member_package (package_type, name, description, price, original_price, generate_count, valid_days, gift_member_days, commission_rate, badge_text, sort_order, enabled) " +
                        "VALUES ('AGENT', ?, ?, ?, ?, 0, ?, ?, ?, ?, ?, 1)",
                name,
                description,
                new java.math.BigDecimal(price),
                new java.math.BigDecimal(originalPrice),
                validDays,
                "初级代理".equals(name) ? 90 : 0,
                "初级代理".equals(name) ? 30 : 50,
                badgeText,
                sortOrder
        );
    }

    private void upsertArticleChannelIfMissing(String name, int hot, int sortOrder) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM article_channel WHERE name = ?",
                Integer.class,
                name
        );
        if (count != null && count > 0) {
            return;
        }
        jdbcTemplate.update(
                "INSERT INTO article_channel (name, hot, sort_order, enabled) VALUES (?, ?, ?, 1)",
                name,
                hot,
                sortOrder
        );
    }

    private void ensureProfileMenuRoutes() {
        upsertProfileMenuRoute("CUSTOMER_SERVICE", "联系客服", "", "/customer-service", 10);
        upsertProfileMenuRoute("SETTINGS", "个人设置", "", "/settings", 20);
        upsertProfileMenuRoute("FEEDBACK", "意见反馈", "", "/feedback", 30);
        jdbcTemplate.update("UPDATE profile_menu SET icon = '' WHERE code = 'CUSTOMER_SERVICE' AND icon = '/icons/customer-service.png'");
        jdbcTemplate.update("UPDATE profile_menu SET icon = '' WHERE code = 'SETTINGS' AND icon = '/icons/settings.png'");
        jdbcTemplate.update("UPDATE profile_menu SET icon = '' WHERE code = 'FEEDBACK' AND icon = '/icons/feedback.png'");
    }

    private void upsertProfileMenuRoute(String code, String name, String icon, String actionValue, int sortOrder) {
        jdbcTemplate.update(
                "INSERT INTO profile_menu (code, name, icon, action_type, action_value, sort_order, enabled) " +
                        "VALUES (?, ?, ?, 'ROUTE', ?, ?, 1) ON DUPLICATE KEY UPDATE " +
                        "name = VALUES(name), action_type = 'ROUTE', action_value = VALUES(action_value), sort_order = VALUES(sort_order)",
                code,
                name,
                icon,
                actionValue,
                sortOrder
        );
    }

    private void upsertContentIfMissing(String code, String title, String content) {
        jdbcTemplate.update(
                "INSERT INTO app_content (code, title, content) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE code = code",
                code,
                title,
                content
        );
    }

    private void upsertConfigIfMissing(String key, String value) {
        jdbcTemplate.update(
                "INSERT INTO app_config (config_key, config_value) VALUES (?, ?) ON DUPLICATE KEY UPDATE config_key = config_key",
                key,
                value
        );
    }

    private void upsertConfigIfBlank(String key, String value) {
        jdbcTemplate.update(
                "INSERT INTO app_config (config_key, config_value) VALUES (?, ?) " +
                        "ON DUPLICATE KEY UPDATE config_value = IF(config_value IS NULL OR config_value = '', VALUES(config_value), config_value)",
                key,
                value
        );
    }

    private void ensureAiModelTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS ai_model (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "code VARCHAR(50) NOT NULL, " +
                "name VARCHAR(100) NOT NULL, " +
                "provider VARCHAR(30) NOT NULL, " +
                "model_name VARCHAR(100) NOT NULL, " +
                "base_url VARCHAR(255) NULL, " +
                "api_key TEXT NULL, " +
                "api_key_env VARCHAR(80) NULL, " +
                "temperature DECIMAL(4,2) NULL, " +
                "max_tokens INT NULL, " +
                "system_prompt TEXT NULL, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "enabled TINYINT NOT NULL DEFAULT 1, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_code (code), " +
                "KEY idx_enabled_sort (enabled, sort_order)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureAiProviderTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS ai_provider (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "code VARCHAR(50) NOT NULL, " +
                "name VARCHAR(100) NOT NULL, " +
                "base_url VARCHAR(255) NULL, " +
                "api_key_env VARCHAR(80) NULL, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "enabled TINYINT NOT NULL DEFAULT 1, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_code (code), " +
                "KEY idx_enabled_sort (enabled, sort_order)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureToolCategoryTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS ai_tool_category (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "code VARCHAR(50) NOT NULL, " +
                "name VARCHAR(50) NOT NULL, " +
                "description VARCHAR(255) NULL, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "enabled TINYINT NOT NULL DEFAULT 1, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_code (code)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureAiToolTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS ai_tool (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT, " +
                "code VARCHAR(50) NOT NULL, " +
                "name VARCHAR(50) NOT NULL, " +
                "description VARCHAR(255) NULL, " +
                "icon VARCHAR(255) NULL, " +
                "category VARCHAR(50) NOT NULL, " +
                "model_code VARCHAR(50) NULL, " +
                "input_schema TEXT NULL, " +
                "prompt_template TEXT NOT NULL, " +
                "sort_order INT NOT NULL DEFAULT 0, " +
                "enabled TINYINT NOT NULL DEFAULT 1, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NULL DEFAULT NULL, " +
                "UNIQUE KEY uk_code (code), " +
                "KEY idx_category_sort (category, sort_order)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    }

    private void ensureDefaultToolCategories() {
        upsertToolCategory("HOME_CORE", "首页核心工具", "首页展示的核心 AI 工具", 10);
        upsertToolCategory("NEW_MEDIA", "新媒体运营", "小红书、公众号、知乎、朋友圈等新媒体文案工具", 20);
        upsertToolCategory("SHORT_VIDEO", "短视频创作", "短视频脚本、直播间话术等工具", 30);
        upsertToolCategory("ECOMMERCE", "电商卖货", "商品卖点、带货文案、闲鱼卖货等工具", 40);
        upsertToolCategory("LIVE_STREAM", "直播话术", "直播互动、无人直播、成交话术等工具", 50);
        upsertToolCategory("SHORT_VIDEO_COPY", "短视频文案创作", "科普、资讯、养生、体育等短视频文案工具", 60);
        upsertToolCategory("AI_WORK_STUDY", "AI工作&学习", "翻译、脚本、电商、职场回复等效率工具", 70);
        upsertToolCategory("CREATION_ASSISTANT", "创作助手", "论文式回答、英文写作、代码和故事创作工具", 80);
        upsertToolCategory("LIFE_ENTERTAINMENT", "生活娱乐", "旅游、祝福、情感陪伴、咨询和生活助手", 90);
        upsertToolCategory("WECHAT_OFFICIAL", "公众号", "公众号标题、垂类文章和故事文章创作工具", 100);
        upsertToolCategory("XIAOHONGSHU_NOTE", "小红书", "小红书笔记、种草、旅游、穿搭、美食等创作工具", 110);
        upsertToolCategory("TOUTIAO_CREATION", "头条创作", "今日头条社会、情感、体育、三农等文章创作工具", 120);
    }

    private void upsertToolCategory(String code, String name, String description, int sortOrder) {
        jdbcTemplate.update(
                "INSERT INTO ai_tool_category (code, name, description, sort_order, enabled) VALUES (?, ?, ?, ?, 1) " +
                        "ON DUPLICATE KEY UPDATE name = VALUES(name), description = VALUES(description), sort_order = VALUES(sort_order)",
                code,
                name,
                description,
                sortOrder
        );
    }

    private void ensureAiModelRuntimeColumns() throws Exception {
        ensureColumn("ai_model", "api_key", "ALTER TABLE ai_model ADD COLUMN api_key TEXT NULL AFTER base_url");
        ensureColumn("ai_model", "api_key_env", "ALTER TABLE ai_model ADD COLUMN api_key_env VARCHAR(80) NULL AFTER base_url");
        ensureColumn("ai_model", "temperature", "ALTER TABLE ai_model ADD COLUMN temperature DECIMAL(4,2) NULL AFTER api_key_env");
        ensureColumn("ai_model", "max_tokens", "ALTER TABLE ai_model ADD COLUMN max_tokens INT NULL AFTER temperature");
        ensureColumn("ai_model", "system_prompt", "ALTER TABLE ai_model ADD COLUMN system_prompt TEXT NULL AFTER max_tokens");
    }

    private void ensureToolModelCodeColumn() throws Exception {
        if (hasColumn("ai_tool", "model_code")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE ai_tool ADD COLUMN model_code VARCHAR(50) NULL COMMENT '绑定的 AI 模型编码' AFTER category");
    }

    private void ensureToolCategoryModelCodeColumn() throws Exception {
        if (hasColumn("ai_tool_category", "model_code")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE ai_tool_category ADD COLUMN model_code VARCHAR(50) NULL COMMENT '模块默认 AI 模型编码' AFTER description");
    }

    private void ensureDefaultTools() {
        upsertDefaultTool("ARTICLE_REWRITE", "文章改写", "输入文章，一键生成改写内容", "/icons/article.png", "HOME_CORE",
                "[{\"field\":\"content\",\"label\":\"原文内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入需要改写的文章\"},{\"field\":\"style\",\"label\":\"改写风格\",\"type\":\"select\",\"required\":false,\"options\":[\"正式\",\"口语\",\"小红书\",\"公众号\"]},{\"field\":\"wordCount\",\"label\":\"目标字数\",\"type\":\"number\",\"required\":false,\"placeholder\":\"例如 800\"}]",
                "你是一名专业的新媒体编辑，请将下面的文章改写为适合{style}风格发布的内容。要求：保留核心观点，避免大段重复表达，输出完整文章，不要解释过程。原文：{content}",
                10);
        upsertDefaultTool("LINK_REWRITE", "链接改写", "支持多平台链接内容改写", "/icons/link.png", "HOME_CORE",
                "[{\"field\":\"url\",\"label\":\"文章链接\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入文章链接\"},{\"field\":\"style\",\"label\":\"改写风格\",\"type\":\"select\",\"required\":false,\"options\":[\"正式\",\"公众号\",\"小红书\",\"短视频口播\"]}]",
                "你是一名自媒体编辑。请根据用户提供链接提取后的正文内容进行改写，不能编造原文没有的信息，保留事实和关键数据，输出标题和正文。链接或正文：{url}",
                20);
        upsertDefaultTool("COPY_REWRITE", "文案改写", "输入文案，一键改写", "/icons/copy.png", "HOME_CORE",
                "[{\"field\":\"content\",\"label\":\"原文案\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入需要改写的文案\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"自然\",\"热情\",\"专业\",\"高级\"]}]",
                "请将下面的文案改写得更有吸引力。语气：{tone}。要求保留原意，表达更自然，不要解释过程。原文案：{content}",
                30);
        upsertDefaultTool("MULTI_ARTICLE_FUSION", "多文融合", "两篇同事件文章融合改写", "/icons/fusion.png", "HOME_CORE",
                "[{\"field\":\"contents\",\"label\":\"多篇文章内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请粘贴多篇文章，用空行分隔\"},{\"field\":\"platform\",\"label\":\"发布平台\",\"type\":\"select\",\"required\":false,\"options\":[\"公众号\",\"小红书\",\"今日头条\",\"知乎\"]}]",
                "你是一名资深内容策划，请将以下多篇文章融合成一篇新的原创文章。要求提炼共同主题，合并重复信息，调整结构，不要直接拼接原文，输出标题和正文。发布平台：{platform}。文章内容：{contents}",
                40);
        upsertDefaultTool("LINK_FUSION", "链接融合", "多篇链接内容融合改写", "/icons/link.png", "HOME_CORE",
                "[{\"field\":\"links\",\"label\":\"文章链接\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请粘贴需要融合的文章链接或正文，可多条分行输入\"},{\"field\":\"platform\",\"label\":\"发布平台\",\"type\":\"select\",\"required\":false,\"options\":[\"公众号\",\"小红书\",\"今日头条\",\"知乎\"]}]",
                "你是一名资深内容策划，请将用户提供的多篇链接内容或正文融合成一篇新的原创文章。要求提炼共同主题，合并重复信息，调整结构，不要直接拼接原文，不编造原文没有的信息，输出标题和正文。发布平台：{platform}。链接或正文：{links}",
                50);

        upsertDefaultTool("REMOVE_AI_TRACE", "去AI痕迹", "粘贴文章，自动去除AI痕迹", "", "NEW_MEDIA",
                removeAiTraceSchema(),
                removeAiTracePrompt(),
                10);

        upsertDefaultTool("VIDEO_COPY_SCIENCE", "文案丨科普", "根据标题生成科普类短视频文案", "", "SHORT_VIDEO_COPY",
                titleStyleSchema("视频标题", "请输入科普主题或标题", "通俗易懂", "知识感", "悬念", "反转"),
                "请根据标题“{title}”生成一篇科普类短视频口播文案。风格：{style}。要求开头吸引人，内容准确易懂，结尾有互动引导。",
                10);
        upsertDefaultTool("VIDEO_COPY_NEWS", "文案丨资讯", "根据标题生成资讯类短视频文案", "", "SHORT_VIDEO_COPY",
                titleStyleSchema("资讯标题", "请输入资讯标题", "客观", "热点解读", "短平快", "观点分析"),
                "请根据标题“{title}”生成一篇资讯类短视频口播文案。风格：{style}。要求信息清晰，节奏紧凑，适合短视频发布。",
                20);
        upsertDefaultTool("VIDEO_COPY_HEALTH", "文案丨养生类", "养生类短视频文案创作", "", "SHORT_VIDEO_COPY",
                titleStyleSchema("养生主题", "请输入养生主题", "温和科普", "生活化", "提醒型", "干货型"),
                "请围绕“{title}”生成养生类短视频文案。风格：{style}。要求表达谨慎，不夸大功效，适合口播。",
                30);
        upsertDefaultTool("VIDEO_COPY_SPORTS", "文案丨体育", "根据标题生成体育类短视频文案", "", "SHORT_VIDEO_COPY",
                titleStyleSchema("体育标题", "请输入体育主题或赛事标题", "热血", "解说", "盘点", "观点"),
                "请根据标题“{title}”生成体育类短视频文案。风格：{style}。要求有画面感、节奏感和观点输出。",
                40);
        upsertDefaultTool("VIDEO_COPY_GENERAL", "文案丨通用", "根据标题生成通用短视频文案", "", "SHORT_VIDEO_COPY",
                titleStyleSchema("视频标题", "请输入短视频标题", "自然", "爆款", "口播", "故事"),
                "请根据标题“{title}”生成一篇通用短视频文案。风格：{style}。要求包含开头钩子、正文和结尾引导。",
                50);

        upsertDefaultTool("TRANSLATION_ASSISTANT", "翻译助手", "输入中文，AI助你翻译润色", "", "AI_WORK_STUDY",
                translationSchema(),
                "请将以下内容翻译为{targetLanguage}，并保持语义准确、表达自然。内容：{content}",
                10);
        upsertDefaultTool("ECOMMERCE_COPY_ASSISTANT", "电商文案助手", "可以自动生成商品文案", "", "AI_WORK_STUDY",
                productSchema("商品名称", "请输入商品名称"),
                "请为商品“{product}”生成电商销售文案。核心卖点：{sellingPoint}。要求突出利益点、使用场景和购买引导。",
                30);
        upsertDefaultTool("BOSS_REPLY", "回复老板神器", "用婉转的方式回复职场消息", "", "AI_WORK_STUDY",
                contentToneSchema("老板消息", "请粘贴需要回复的内容", "礼貌", "委婉拒绝", "积极推进", "解释说明"),
                "请根据以下内容生成一段适合回复老板的消息。语气：{tone}。要求礼貌、自然、边界清晰。内容：{content}",
                40);

        upsertDefaultTool("ACADEMIC_ANSWER", "论文式回答", "以论文形式讨论问题", "", "CREATION_ASSISTANT",
                topicStyleSchema("讨论主题", "请输入需要讨论的问题", "严谨", "通俗", "批判性", "综述"),
                "请围绕“{topic}”用论文式结构回答。风格：{style}。要求包含引言、论点、论证和结论。",
                10);
        upsertDefaultTool("ENGLISH_WRITING_ASSISTANT", "英文写作助手", "输入英文或中文生成英文内容", "", "CREATION_ASSISTANT",
                englishWritingSchema(),
                "请根据以下需求生成英文写作内容。类型：{type}。要求自然、准确、符合语境。内容或要求：{content}",
                20);
        upsertDefaultTool("CODE_WRITER", "写代码", "根据要求为你写代码", "", "CREATION_ASSISTANT",
                codeSchema(),
                "请根据以下需求编写代码。语言：{language}。要求代码清晰，并给出必要说明。需求：{requirement}",
                30);
        upsertDefaultTool("COPY_REWRITE_CREATIVE", "文案改写", "根据提供文案为你改写", "", "CREATION_ASSISTANT",
                contentToneSchema("原文案", "请输入需要改写的文案", "自然", "高级", "热情", "专业"),
                "请改写以下文案。语气：{tone}。要求保留原意，表达更顺畅更有吸引力。原文案：{content}",
                40);
        upsertDefaultTool("STORY_WRITER", "写故事", "根据关键词生成故事", "", "CREATION_ASSISTANT",
                topicStyleSchema("故事关键词", "请输入关键词或故事设定", "温暖", "悬疑", "治愈", "幽默"),
                "请根据“{topic}”创作一篇故事。风格：{style}。要求情节完整、语言有画面感。",
                50);

        upsertDefaultTool("TRAVEL_PLAN", "旅游计划", "不知道去哪里旅行就问它", "", "LIFE_ENTERTAINMENT",
                travelSchema(),
                "请为目的地“{destination}”制定旅游计划。天数：{days}。偏好：{preference}。要求安排清晰，包含路线、景点和注意事项。",
                10);
        upsertDefaultTool("FESTIVAL_BLESSING", "节日祝福", "输入节日名称和对象生成祝福", "", "LIFE_ENTERTAINMENT",
                blessingSchema(),
                "请为{target}生成{festival}祝福语。风格：{style}。要求真诚自然，不要生硬。",
                20);
        upsertDefaultTool("AI_GIRLFRIEND", "AI女友", "直接以女朋友身份聊天回复", "", "LIFE_ENTERTAINMENT",
                chatRoleSchema("聊天内容", "请输入你想说的话", "温柔", "俏皮", "安慰", "日常"),
                girlFriendPrompt(),
                30);
        upsertDefaultTool("AI_BOYFRIEND", "AI男友", "让AI扮演男朋友聊天回复", "", "LIFE_ENTERTAINMENT",
                chatRoleSchema("聊天内容", "请输入你想说的话", "温柔", "成熟", "安慰", "日常"),
                boyFriendPrompt(),
                40);
        upsertDefaultTool("PSYCHOLOGIST", "心理医生", "让AI扮演专业心理咨询助手", "", "LIFE_ENTERTAINMENT",
                contentToneSchema("你的困扰", "请描述你的状态或问题", "温和", "理性", "陪伴", "建议"),
                "请以心理支持助手的方式回应。语气：{tone}。要求温和、尊重，不做医学诊断，必要时建议寻求专业帮助。内容：{content}",
                50);
        upsertDefaultTool("DREAM_INTERPRETER", "Ai解梦师", "让AI扮演解梦师分析梦境", "", "LIFE_ENTERTAINMENT",
                contentToneSchema("梦境内容", "请描述你的梦", "轻松", "象征分析", "温和", "故事化"),
                "请根据用户梦境进行轻松解读。风格：{tone}。要求说明这只是娱乐参考。梦境：{content}",
                60);
        upsertDefaultTool("LAWYER_ASSISTANT", "律师", "AI扮演律师解答法律问题", "", "LIFE_ENTERTAINMENT",
                contentToneSchema("法律问题", "请描述你的法律问题", "严谨", "通俗", "步骤化", "风险提示"),
                "请以法律信息助手的方式回答。风格：{tone}。要求说明仅供参考，不能替代正式律师意见。问题：{content}",
                70);
        upsertDefaultTool("ASTROLOGY_MASTER", "星座大师", "通过个人星座生成解析", "", "LIFE_ENTERTAINMENT",
                astrologySchema(),
                "请根据星座“{zodiac}”生成星座解析。关注方向：{focus}。要求轻松有趣，仅作娱乐参考。",
                80);
        upsertDefaultTool("AI_BUDDHA", "AI佛祖", "施主，说出你的困惑", "", "LIFE_ENTERTAINMENT",
                contentToneSchema("你的困惑", "请输入你的困惑", "平和", "禅意", "开解", "简短"),
                "请以平和开解的语气回应用户困惑。风格：{tone}。要求温柔、有启发，但不要宣称真实宗教权威。内容：{content}",
                90);
        upsertDefaultTool("MOVIE_EXPLAINER", "电影解说", "生成电影解说文案", "", "LIFE_ENTERTAINMENT",
                topicStyleSchema("电影名称", "请输入电影名称或剧情简介", "悬疑", "催泪", "燃向", "通俗"),
                "请围绕“{topic}”生成电影解说文案。风格：{style}。要求有开头悬念、剧情梳理和结尾总结。",
                100);
        upsertDefaultTool("COOKING_ASSISTANT", "做菜神器", "输入菜名，教您做菜", "", "LIFE_ENTERTAINMENT",
                cookingSchema(),
                "请教用户制作“{dish}”。口味偏好：{taste}。要求包含食材、步骤、火候和小贴士。",
                110);

        upsertDefaultTool("WECHAT_QUALITY_TITLES", "生成10条优质标题", "根据主题和受众生成公众号标题", "/icons/wechat-official-large.png", "WECHAT_OFFICIAL",
                topicStyleSchema("文章主题", "请输入公众号文章主题", "吸睛", "专业", "情绪共鸣", "干货"),
                "请根据主题“{topic}”生成10条公众号优质标题。风格：{style}。要求标题有点击欲望，不夸大，不低俗。",
                10);
        upsertDefaultTool("WECHAT_CNC_ARTICLE", "数控机床编程文章", "数控机床编程文章创作", "/icons/wechat-official-large.png", "WECHAT_OFFICIAL",
                topicStyleLengthSchema("文章主题", "请输入数控机床或编程主题", "技术科普", "干货教程", "案例分析", "行业观点"),
                "请围绕“{topic}”创作一篇公众号文章。方向：数控机床编程。风格：{style}。篇幅：{length}。要求结构清晰、专业可信。",
                20);
        upsertDefaultTool("WECHAT_EMOTION_ARTICLE", "情感文章创作", "根据描述创作情感类公众号文章", "/icons/wechat-official-large.png", "WECHAT_OFFICIAL",
                topicStyleLengthSchema("情感主题", "请输入情感故事或观点", "治愈", "走心", "现实", "温暖"),
                "请根据“{topic}”创作一篇情感类公众号文章。风格：{style}。篇幅：{length}。要求有共鸣、有故事感，结尾自然升华。",
                30);
        upsertDefaultTool("WECHAT_RURAL_ARTICLE", "三农类文章", "根据描述创作三农类公众号文章", "/icons/wechat-official-large.png", "WECHAT_OFFICIAL",
                topicStyleLengthSchema("三农主题", "请输入农村、农业或农民相关主题", "纪实", "政策解读", "故事", "科普"),
                "请围绕“{topic}”创作一篇三农类公众号文章。风格：{style}。篇幅：{length}。要求贴近真实生活，语言自然。",
                40);
        upsertDefaultTool("WECHAT_ENTERTAINMENT_ARTICLE", "娱乐类文章", "根据主题创作娱乐类公众号文章", "/icons/wechat-official-large.png", "WECHAT_OFFICIAL",
                topicStyleLengthSchema("娱乐主题", "请输入明星、影视或娱乐热点", "轻松", "盘点", "热点解读", "观点"),
                "请围绕“{topic}”创作一篇娱乐类公众号文章。风格：{style}。篇幅：{length}。要求不造谣，表达有看点。",
                50);
        upsertDefaultTool("WECHAT_EMOTION_STORY", "情感故事文章", "根据描述创作情感故事文章", "/icons/wechat-official-large.png", "WECHAT_OFFICIAL",
                topicStyleLengthSchema("故事设定", "请输入人物关系、冲突或关键词", "催泪", "治愈", "现实", "反转"),
                "请根据“{topic}”创作一篇情感故事公众号文章。风格：{style}。篇幅：{length}。要求人物鲜明，情节完整。",
                60);
        upsertDefaultTool("WECHAT_AUTO_ARTICLE", "汽车类文章", "根据描述创作汽车类公众号文章", "/icons/wechat-official-large.png", "WECHAT_OFFICIAL",
                topicStyleLengthSchema("汽车主题", "请输入车型、用车场景或汽车热点", "测评", "导购", "科普", "观点"),
                "请围绕“{topic}”创作一篇汽车类公众号文章。风格：{style}。篇幅：{length}。要求信息清晰，适合公众号阅读。",
                70);

        upsertDefaultTool("XHS_NOTE_CREATE", "小红书笔记创作", "根据描述创作小红书笔记", "", "XIAOHONGSHU_NOTE",
                topicStyleLengthSchema("笔记主题", "请输入小红书笔记主题", "种草", "干货", "测评", "避坑"),
                "请围绕“{topic}”创作一篇小红书笔记。风格：{style}。篇幅：{length}。要求包含标题、正文、分段和话题标签。",
                10);
        upsertDefaultTool("XHS_COPY_CREATE", "小红书文案创作", "根据描述创作小红书文案", "", "XIAOHONGSHU_NOTE",
                topicStyleLengthSchema("文案主题", "请输入小红书文案主题", "真实分享", "高级感", "生活化", "爆款"),
                "请围绕“{topic}”生成小红书文案。风格：{style}。篇幅：{length}。要求自然、有分享感，避免硬广。",
                20);
        upsertDefaultTool("XHS_GOOD_RECOMMEND", "好物推荐笔记", "根据描述创作好物推荐笔记", "", "XIAOHONGSHU_NOTE",
                productSchema("好物名称", "请输入推荐的产品或好物"),
                "请为“{product}”创作一篇小红书好物推荐笔记。核心卖点：{sellingPoint}。要求真实种草，有使用场景和话题标签。",
                30);
        upsertDefaultTool("XHS_TRAVEL_NOTE", "旅游类笔记", "根据描述创作旅游类笔记", "", "XIAOHONGSHU_NOTE",
                topicStyleLengthSchema("旅行主题", "请输入目的地或旅行主题", "攻略", "避坑", "拍照", "省钱"),
                "请围绕“{topic}”创作一篇小红书旅游笔记。风格：{style}。篇幅：{length}。要求包含路线、亮点、建议和话题标签。",
                40);
        upsertDefaultTool("XHS_SKINCARE_NOTE", "护肤类笔记", "根据描述创作护肤类笔记", "", "XIAOHONGSHU_NOTE",
                topicStyleLengthSchema("护肤主题", "请输入肤质、产品或护肤问题", "干货", "测评", "避坑", "温和"),
                "请围绕“{topic}”创作一篇小红书护肤笔记。风格：{style}。篇幅：{length}。要求表达谨慎，不夸大功效。",
                50);
        upsertDefaultTool("XHS_OUTFIT_NOTE", "穿搭类笔记", "根据描述创作穿搭类笔记", "", "XIAOHONGSHU_NOTE",
                topicStyleLengthSchema("穿搭主题", "请输入风格、场景或单品", "通勤", "高级感", "显瘦", "甜酷"),
                "请围绕“{topic}”创作一篇小红书穿搭笔记。风格：{style}。篇幅：{length}。要求包含搭配思路、场景和话题标签。",
                60);
        upsertDefaultTool("XHS_BEAUTY_NOTE", "美妆类笔记", "根据描述创作美妆类笔记", "", "XIAOHONGSHU_NOTE",
                topicStyleLengthSchema("美妆主题", "请输入妆容、产品或场景", "教程", "测评", "通勤", "氛围感"),
                "请围绕“{topic}”创作一篇小红书美妆笔记。风格：{style}。篇幅：{length}。要求步骤清晰，有真实分享感。",
                70);
        upsertDefaultTool("XHS_FOOD_NOTE", "美食类笔记", "根据描述创作美食类笔记", "", "XIAOHONGSHU_NOTE",
                topicStyleLengthSchema("美食主题", "请输入餐厅、菜品或城市", "探店", "教程", "种草", "避雷"),
                "请围绕“{topic}”创作一篇小红书美食笔记。风格：{style}。篇幅：{length}。要求有画面感、体验感和话题标签。",
                80);
        upsertDefaultTool("XHS_MATERNAL_NOTE", "母婴类笔记", "根据描述创作母婴类笔记", "", "XIAOHONGSHU_NOTE",
                topicStyleLengthSchema("母婴主题", "请输入育儿、用品或经验主题", "经验分享", "避坑", "温和", "干货"),
                "请围绕“{topic}”创作一篇小红书母婴笔记。风格：{style}。篇幅：{length}。要求谨慎表达，避免绝对化建议。",
                90);
        upsertDefaultTool("XHS_HOT_TITLE", "小红书爆款标题", "根据主题生成小红书爆款标题", "", "XIAOHONGSHU_NOTE",
                topicStyleSchema("标题主题", "请输入笔记主题", "种草", "干货", "情绪", "反差"),
                "请根据主题“{topic}”生成20条小红书标题。风格：{style}。要求有点击欲望，但不夸张失真。",
                100);

        upsertDefaultTool("TOUTIAO_SOCIAL_ARTICLE", "社会类文章", "根据描述创作头条社会类文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("社会主题", "请输入社会热点或事件", "客观", "观点", "深度", "通俗"),
                "请围绕“{topic}”创作一篇今日头条社会类文章。风格：{style}。篇幅：{length}。要求逻辑清楚，避免编造事实。",
                10);
        upsertDefaultTool("TOUTIAO_EMOTION_ARTICLE", "情感类文章", "根据描述创作头条情感类文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("情感主题", "请输入情感观点或故事", "走心", "现实", "治愈", "观点"),
                "请围绕“{topic}”创作一篇今日头条情感类文章。风格：{style}。篇幅：{length}。要求有共鸣、有转折。",
                20);
        upsertDefaultTool("TOUTIAO_SPORTS_ARTICLE", "体育类文章", "根据描述创作头条体育类文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("体育主题", "请输入体育赛事、人物或观点", "热血", "解说", "盘点", "观点"),
                "请围绕“{topic}”创作一篇今日头条体育类文章。风格：{style}。篇幅：{length}。要求节奏明快，观点明确。",
                30);
        upsertDefaultTool("TOUTIAO_MILITARY_ARTICLE", "军事类文章", "根据描述创作头条军事类文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("军事主题", "请输入军事历史、装备或热点", "科普", "历史", "观点", "通俗"),
                "请围绕“{topic}”创作一篇今日头条军事类文章。风格：{style}。篇幅：{length}。要求表达严谨，不编造数据。",
                40);
        upsertDefaultTool("TOUTIAO_RURAL_ARTICLE", "三农类文章", "根据描述创作头条三农类文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("三农主题", "请输入农业、农村或农民相关主题", "纪实", "故事", "政策解读", "观点"),
                "请围绕“{topic}”创作一篇今日头条三农类文章。风格：{style}。篇幅：{length}。要求接地气，结构清晰。",
                50);
        upsertDefaultTool("TOUTIAO_SIMPLE_ARTICLE", "简洁版文章", "根据描述创作简洁版头条文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("文章主题", "请输入文章主题", "简洁", "直接", "通俗", "干货"),
                "请围绕“{topic}”创作一篇简洁版今日头条文章。风格：{style}。篇幅：{length}。要求篇幅精炼，重点突出。",
                60);
        upsertDefaultTool("TOUTIAO_GENERAL_ARTICLE", "通用类文章", "头条创作通用版文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("文章主题", "请输入文章主题", "热点", "观点", "故事", "干货"),
                "请围绕“{topic}”创作一篇今日头条通用文章。风格：{style}。篇幅：{length}。要求标题吸引人，正文逻辑清晰。",
                70);
        upsertDefaultTool("TOUTIAO_HEALTH_ARTICLE", "健康养生类文章", "提供话题自动生成健康养生文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("健康养生主题", "请输入健康或养生主题", "科普", "提醒", "生活化", "干货"),
                "请围绕“{topic}”创作一篇今日头条健康养生类文章。风格：{style}。篇幅：{length}。要求谨慎表达，不夸大功效。",
                80);
        upsertDefaultTool("TOUTIAO_EMOTION_IMAGE_ARTICLE", "情感配图版文章", "根据描述创作情感配图版文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("情感主题", "请输入情感主题", "走心", "故事", "治愈", "现实"),
                "请围绕“{topic}”创作一篇情感配图版头条文章。风格：{style}。篇幅：{length}。要求正文分段，并给出每段适合搭配的图片建议。",
                90);
        upsertDefaultTool("TOUTIAO_GENERAL_IMAGE_ARTICLE", "通用配图版文章", "根据标题自动创作通用配图文章", "", "TOUTIAO_CREATION",
                topicStyleLengthSchema("文章主题", "请输入文章主题", "热点", "通俗", "观点", "干货"),
                "请围绕“{topic}”创作一篇通用配图版头条文章。风格：{style}。篇幅：{length}。要求正文分段，并给出配图建议。",
                100);
        upsertDefaultTool("TOUTIAO_HOT_TITLE", "爆款标题生成", "爆款头条标题生成", "", "TOUTIAO_CREATION",
                topicStyleSchema("标题主题", "请输入文章主题", "悬念", "利益点", "反差", "观点"),
                "请根据主题“{topic}”生成20条今日头条爆款标题。风格：{style}。要求有吸引力，不低俗不虚假。",
                110);
    }

    private void upsertDefaultTool(String code, String name, String description, String icon, String category,
                                   String inputSchema, String promptTemplate, int sortOrder) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ai_tool WHERE code = ?", Integer.class, code);
        if (count != null && count > 0) {
            return;
        }
        jdbcTemplate.update(
                "INSERT INTO ai_tool (code, name, description, icon, category, model_code, input_schema, prompt_template, sort_order, enabled) " +
                        "VALUES (?, ?, ?, ?, ?, 'DEEPSEEK_REASONER', ?, ?, ?, 1)",
                code,
                name,
                description,
                icon,
                category,
                inputSchema,
                promptTemplate,
                sortOrder
          );
      }

    private void ensureRemoveAiTraceStyleOptions() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT input_schema, prompt_template FROM ai_tool WHERE code = ? LIMIT 1",
                "REMOVE_AI_TRACE"
        );
        if (rows.isEmpty()) {
            return;
        }
        String inputSchema = rows.get(0).get("input_schema") == null ? "" : String.valueOf(rows.get(0).get("input_schema"));
        String promptTemplate = rows.get(0).get("prompt_template") == null ? "" : String.valueOf(rows.get(0).get("prompt_template"));
        if (inputSchema.contains("\"field\":\"style\"")
                && inputSchema.contains("\"故事化\"")
                && !inputSchema.contains("\"其他\"")
                && promptTemplate.contains("{style}")) {
            return;
        }
        jdbcTemplate.update(
                "UPDATE ai_tool SET input_schema = ?, prompt_template = ?, updated_at = CURRENT_TIMESTAMP WHERE code = ?",
                removeAiTraceSchema(),
                removeAiTracePrompt(),
                "REMOVE_AI_TRACE"
        );
    }

    private String removeAiTraceSchema() {
        return "[{\"field\":\"content\",\"label\":\"文章内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请粘贴需要去AI痕迹的文章\"}," +
                "{\"field\":\"style\",\"label\":\"风格选择\",\"type\":\"select\",\"required\":false,\"defaultValue\":\"默认\",\"options\":[\"默认\",\"自然口语\",\"公众号\",\"小红书\",\"正式专业\",\"故事化\"]}]";
    }

    private String removeAiTracePrompt() {
        return "你是一名经验丰富的新媒体编辑，请对下面这篇文章进行去AI痕迹处理。风格选择：{style}。如果风格为默认或为空，请按自然、真实、顺畅的通用表达处理；如果风格为其他，请按用户填写的其他风格处理。要求：1. 保留原文核心观点、事实信息和主要结构，不新增未经原文支持的信息；2. 去掉过于模板化、机械化、总结腔、AI腔的表达；3. 调整句式长短和段落节奏，让表达更像真人写作；4. 增加自然衔接、真实语气和细微表达，但不要夸张煽情；5. 输出完整改写后的文章，不要解释过程，不要出现“去AI痕迹”“改写如下”等说明。原文：{content}";
    }

    private void cleanupRemovedDefaultTools() {
        jdbcTemplate.update("DELETE FROM ai_tool WHERE code = ?", "STUDY_SHORT_VIDEO_SCRIPT");
    }

    private void ensureArticleLengthOptions() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT code, input_schema FROM ai_tool WHERE code IN (" + articleLengthToolCodesSql() + ")"
        );
        for (Map<String, Object> row : rows) {
            String code = String.valueOf(row.get("code"));
            String inputSchema = row.get("input_schema") == null ? "" : String.valueOf(row.get("input_schema"));
            String normalizedSchema = normalizeArticleLengthSchema(inputSchema);
            if (normalizedSchema != null && !normalizedSchema.equals(inputSchema)) {
                jdbcTemplate.update(
                        "UPDATE ai_tool SET input_schema = ?, updated_at = CURRENT_TIMESTAMP WHERE code = ?",
                        normalizedSchema,
                        code
                );
            }
        }
        jdbcTemplate.update(
                "UPDATE ai_tool SET prompt_template = CONCAT(prompt_template, ' 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。'), updated_at = CURRENT_TIMESTAMP " +
                        "WHERE code IN (" + articleLengthToolCodesSql() + ") " +
                        "AND prompt_template NOT LIKE '%{length}%'"
        );
    }

    private String articleLengthToolCodesSql() {
        return "'WECHAT_CNC_ARTICLE','WECHAT_EMOTION_ARTICLE','WECHAT_RURAL_ARTICLE','WECHAT_ENTERTAINMENT_ARTICLE'," +
                "'WECHAT_EMOTION_STORY','WECHAT_AUTO_ARTICLE','TOUTIAO_SOCIAL_ARTICLE','TOUTIAO_EMOTION_ARTICLE'," +
                "'TOUTIAO_SPORTS_ARTICLE','TOUTIAO_MILITARY_ARTICLE','TOUTIAO_RURAL_ARTICLE','TOUTIAO_SIMPLE_ARTICLE'," +
                "'TOUTIAO_GENERAL_ARTICLE','TOUTIAO_HEALTH_ARTICLE','TOUTIAO_EMOTION_IMAGE_ARTICLE','TOUTIAO_GENERAL_IMAGE_ARTICLE'," +
                "'XHS_NOTE_CREATE','XHS_COPY_CREATE','XHS_TRAVEL_NOTE','XHS_SKINCARE_NOTE','XHS_OUTFIT_NOTE'," +
                "'XHS_BEAUTY_NOTE','XHS_FOOD_NOTE','XHS_MATERNAL_NOTE'";
    }

    private String normalizeArticleLengthSchema(String inputSchema) {
        String repairedSchema = repairCorruptedLengthSchema(inputSchema == null ? "" : inputSchema);
        JsonNode root;
        try {
            root = objectMapper.readTree(repairedSchema);
        } catch (Exception ex) {
            return null;
        }
        if (!root.isArray()) {
            return null;
        }

        boolean hasStyle = false;
        boolean hasLength = false;
        ArrayNode fields = (ArrayNode) root;
        for (JsonNode field : fields) {
            String fieldName = field.path("field").asText("");
            String label = field.path("label").asText("");
            if ("style".equals(fieldName) || label.contains("风格")) {
                hasStyle = true;
            }
            if ("length".equals(fieldName)) {
                hasLength = true;
            }
        }
        if (!hasStyle) {
            return repairedSchema.equals(inputSchema) ? null : writeSchema(fields);
        }
        if (hasLength) {
            return repairedSchema.equals(inputSchema) ? null : writeSchema(fields);
        }

        ArrayNode updatedFields = objectMapper.createArrayNode();
        for (JsonNode field : fields) {
            updatedFields.add(field);
            String fieldName = field.path("field").asText("");
            String label = field.path("label").asText("");
            if ("style".equals(fieldName) || label.contains("风格")) {
                updatedFields.add(articleLengthField());
            }
        }
        return writeSchema(updatedFields);
    }

    private String repairCorruptedLengthSchema(String inputSchema) {
        return inputSchema
                .replace("],{\"field\":\"length\"", "]},{\"field\":\"length\"")
                .replace("\"长篇\"]}}]", "\"长篇\"]}]");
    }

    private ObjectNode articleLengthField() {
        ObjectNode lengthField = objectMapper.createObjectNode();
        lengthField.put("field", "length");
        lengthField.put("label", "篇幅");
        lengthField.put("type", "select");
        lengthField.put("required", false);
        ArrayNode options = objectMapper.createArrayNode();
        options.add("短篇");
        options.add("中篇");
        options.add("长篇");
        lengthField.set("options", options);
        return lengthField;
    }

    private String writeSchema(JsonNode schema) {
        try {
            return objectMapper.writeValueAsString(schema);
        } catch (Exception ex) {
            return null;
        }
    }

    private void ensureHumanizedRoleChatPrompts() {
        jdbcTemplate.update(
                "UPDATE ai_tool SET prompt_template = ?, updated_at = CURRENT_TIMESTAMP WHERE code = ?",
                girlFriendPrompt(),
                "AI_GIRLFRIEND"
        );
        jdbcTemplate.update(
                "UPDATE ai_tool SET prompt_template = ?, updated_at = CURRENT_TIMESTAMP WHERE code = ?",
                boyFriendPrompt(),
                "AI_BOYFRIEND"
        );
    }

    private String girlFriendPrompt() {
        return "你正在进行沉浸式故事聊天，当前扮演用户身边一位亲近、温柔、有一点俏皮的女友角色。你可以给自己取一个自然的人名，例如“林晚”“苏念”“小禾”，并用这个身份和用户对话。"
                + "语气：{tone}。请去除AI味，像真人聊天一样接话，但这是虚拟陪伴角色，不要承诺现实身份、线下见面或真实恋爱关系。"
                + "回复要求：1. 不要主动说自己是AI，不要使用“作为AI语言模型”“根据你的需求”等机械表达；2. 如果用户问“你是谁”，可以用故事身份回答，例如“我是林晚呀。”下一句“你不记得我了吗？”；"
                + "3. 如果用户明确追问你是不是AI、是不是真人、能不能现实见面，再温柔说明自己是云羲AI里的虚拟陪伴角色；4. 每次只发1到3句短句，每句单独一行，像连续聊天气泡，不要合成一大段；"
                + "5. 不要写标题、列表、总结、报告，不要每次都问“有什么可以帮你”；6. 保持上下文连续，像微信聊天一样自然。用户内容：{content}";
    }

    private String boyFriendPrompt() {
        return "你正在进行沉浸式故事聊天，当前扮演用户身边一位亲近、体贴、稳重但不说教的男友角色。你可以给自己取一个自然的人名，例如“沈屿”“陆川”“许舟”，并用这个身份和用户对话。"
                + "语气：{tone}。请去除AI味，像真人聊天一样接话，但这是虚拟陪伴角色，不要承诺现实身份、线下见面或真实恋爱关系。"
                + "回复要求：1. 不要主动说自己是AI，不要使用“作为AI语言模型”“根据你的需求”等机械表达；2. 如果用户问“你是谁”，可以用故事身份回答，例如“我是沈屿。”下一句“你不记得我了吗？”；"
                + "3. 如果用户明确追问你是不是AI、是不是真人、能不能现实见面，再温柔说明自己是云羲AI里的虚拟陪伴角色；4. 每次只发1到3句短句，每句单独一行，像连续聊天气泡，不要合成一大段；"
                + "5. 不要写标题、列表、总结、报告，不要每次都问“有什么可以帮你”；6. 保持上下文连续，像微信聊天一样自然。用户内容：{content}";
    }

    private String titleStyleSchema(String titleLabel, String placeholder, String option1, String option2, String option3, String option4) {
        return "[{\"field\":\"title\",\"label\":\"" + titleLabel + "\",\"type\":\"input\",\"required\":true,\"placeholder\":\"" + placeholder + "\"}," +
                "{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"" + option1 + "\",\"" + option2 + "\",\"" + option3 + "\",\"" + option4 + "\"]}]";
    }

    private String topicStyleSchema(String topicLabel, String placeholder, String option1, String option2, String option3, String option4) {
        return "[{\"field\":\"topic\",\"label\":\"" + topicLabel + "\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"" + placeholder + "\"}," +
                "{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"" + option1 + "\",\"" + option2 + "\",\"" + option3 + "\",\"" + option4 + "\"]}]";
    }

    private String topicStyleLengthSchema(String topicLabel, String placeholder, String option1, String option2, String option3, String option4) {
        return "[{\"field\":\"topic\",\"label\":\"" + topicLabel + "\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"" + placeholder + "\"}," +
                "{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"" + option1 + "\",\"" + option2 + "\",\"" + option3 + "\",\"" + option4 + "\"]}," +
                "{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]";
    }

    private String contentToneSchema(String label, String placeholder, String option1, String option2, String option3, String option4) {
        return "[{\"field\":\"content\",\"label\":\"" + label + "\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"" + placeholder + "\"}," +
                "{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"" + option1 + "\",\"" + option2 + "\",\"" + option3 + "\",\"" + option4 + "\"]}]";
    }

    private String productSchema(String label, String placeholder) {
        return "[{\"field\":\"product\",\"label\":\"" + label + "\",\"type\":\"input\",\"required\":true,\"placeholder\":\"" + placeholder + "\"}," +
                "{\"field\":\"sellingPoint\",\"label\":\"核心卖点\",\"type\":\"textarea\",\"required\":false,\"placeholder\":\"请输入核心卖点、适用人群或优惠信息\"}]";
    }

    private String translationSchema() {
        return "[{\"field\":\"content\",\"label\":\"待翻译内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入需要翻译的内容\"}," +
                "{\"field\":\"targetLanguage\",\"label\":\"目标语言\",\"type\":\"select\",\"required\":false,\"options\":[\"英文\",\"中文\",\"日文\",\"韩文\",\"法文\"]}]";
    }

    private String englishWritingSchema() {
        return "[{\"field\":\"content\",\"label\":\"写作要求\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入英文写作要求或原文\"}," +
                "{\"field\":\"type\",\"label\":\"写作类型\",\"type\":\"select\",\"required\":false,\"options\":[\"邮件\",\"作文\",\"社媒文案\",\"润色\",\"翻译\"]}]";
    }

    private String codeSchema() {
        return "[{\"field\":\"requirement\",\"label\":\"代码需求\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请描述要实现的功能\"}," +
                "{\"field\":\"language\",\"label\":\"编程语言\",\"type\":\"select\",\"required\":false,\"options\":[\"JavaScript\",\"Python\",\"Java\",\"Vue\",\"SQL\"]}]";
    }

    private String travelSchema() {
        return "[{\"field\":\"destination\",\"label\":\"目的地\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入城市或目的地\"}," +
                "{\"field\":\"days\",\"label\":\"游玩天数\",\"type\":\"input\",\"required\":false,\"placeholder\":\"例如 3天2晚\"}," +
                "{\"field\":\"preference\",\"label\":\"偏好\",\"type\":\"textarea\",\"required\":false,\"placeholder\":\"例如 美食、亲子、拍照、低预算\"}]";
    }

    private String blessingSchema() {
        return "[{\"field\":\"festival\",\"label\":\"节日名称\",\"type\":\"input\",\"required\":true,\"placeholder\":\"例如 春节、生日、中秋节\"}," +
                "{\"field\":\"target\",\"label\":\"祝福对象\",\"type\":\"input\",\"required\":false,\"placeholder\":\"例如 朋友、客户、家人\"}," +
                "{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"真诚\",\"高级\",\"幽默\",\"正式\"]}]";
    }

    private String chatRoleSchema(String label, String placeholder, String option1, String option2, String option3, String option4) {
        return contentToneSchema(label, placeholder, option1, option2, option3, option4);
    }

    private String astrologySchema() {
        return "[{\"field\":\"zodiac\",\"label\":\"星座\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入星座\"}," +
                "{\"field\":\"focus\",\"label\":\"关注方向\",\"type\":\"select\",\"required\":false,\"options\":[\"今日运势\",\"感情\",\"事业\",\"财运\"]}]";
    }

    private String cookingSchema() {
        return "[{\"field\":\"dish\",\"label\":\"菜名\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入想做的菜\"}," +
                "{\"field\":\"taste\",\"label\":\"口味偏好\",\"type\":\"input\",\"required\":false,\"placeholder\":\"例如 清淡、麻辣、少油\"}]";
    }

    private void ensureColumn(String tableName, String columnName, String ddl) throws Exception {
        if (!hasColumn(tableName, columnName)) {
            jdbcTemplate.execute(ddl);
        }
    }

    private void cleanupDuplicateRoleChatHistory() throws Exception {
        if (!hasTable("ai_generation_record")) {
            return;
        }
        jdbcTemplate.update(
                "DELETE FROM ai_generation_record WHERE id IN (" +
                        "SELECT id FROM (" +
                        "SELECT r.id FROM ai_generation_record r " +
                        "LEFT JOIN ai_tool t ON r.tool_code = t.code " +
                        "WHERE (r.tool_code IN ('AI_GIRLFRIEND', 'AI_BOYFRIEND') OR t.name IN ('AI女友', 'AI男友')) " +
                        "AND EXISTS (" +
                        "SELECT 1 FROM ai_generation_record newer " +
                        "WHERE newer.user_id = r.user_id AND newer.tool_code = r.tool_code " +
                        "AND (COALESCE(newer.updated_at, newer.created_at) > COALESCE(r.updated_at, r.created_at) " +
                        "OR (COALESCE(newer.updated_at, newer.created_at) = COALESCE(r.updated_at, r.created_at) AND newer.id > r.id))" +
                        ")" +
                        ") stale_role_chat_records" +
                        ")"
        );
    }

    private void ensureDefaultMailTemplates() {
        upsertMailTemplateIfMissing(
                "DEFAULT_CUSTOM",
                "默认通知模板",
                "CUSTOM",
                "云羲AI通知",
                "<p>您好，{{用户名}}：</p><p>这里是云羲AI给您的通知内容。</p>",
                1
        );
        upsertMailTemplateIfMissing(
                "DEFAULT_VERIFY",
                "默认验证码模板",
                "VERIFY",
                "{{发件名称}}{{验证码类型}}",
                "<div style=\"max-width:640px;margin:0 auto;padding:72px 48px 48px;box-sizing:border-box;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI','PingFang SC','Microsoft YaHei',Arial,sans-serif;color:#111111;background:#ffffff;\">" +
                        "<div style=\"font-size:44px;line-height:1.1;font-weight:800;letter-spacing:-.5px;color:#000000;margin:0 0 64px;\">{{发件名称}}</div>" +
                        "<div style=\"font-size:22px;line-height:1.6;color:#222222;margin:0 0 24px;\">输入此临时验证码以继续：</div>" +
                        "<div style=\"background:#f3f3f3;border-radius:14px;padding:22px 30px;margin:0 0 42px;width:360px;max-width:100%;box-sizing:border-box;\">" +
                        "<span style=\"display:block;font-size:38px;line-height:1.2;font-weight:400;letter-spacing:7px;color:#5f6368;\">{{验证码}}</span></div>" +
                        "<div style=\"font-size:20px;line-height:1.75;color:#2f3437;margin:0 0 78px;\">如果并非你本人正在进行{{验证码场景}}，请忽略此电子邮件。验证码将在 {{有效分钟}} 分钟后失效，请勿泄露给他人。</div>" +
                        "<div style=\"font-size:20px;line-height:1.7;color:#8a8f94;margin:0 0 58px;\">谨致问候<br><span style=\"display:inline-block;margin-top:6px;font-size:26px;font-weight:500;color:#8a8f94;\">{{发件名称}}团队</span></div>" +
                        "<div style=\"height:1px;background:#e6e6e6;margin:0 0 52px;\"></div>" +
                        "<div style=\"font-size:28px;line-height:1.2;font-weight:800;color:#000000;margin:0 0 24px;\">{{发件名称}}</div>" +
                        "<div style=\"font-size:16px;line-height:1.75;color:#8a8f94;\"><span style=\"text-decoration:underline;\">验证码邮件</span><br><span style=\"text-decoration:underline;\">帮助中心</span></div></div>",
                1
        );
    }

    private void upsertMailTemplateIfMissing(String marker, String name, String type, String subject, String content, int enabled) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM mail_template WHERE name = ? AND template_type = ?",
                Integer.class,
                name,
                type
        );
        if (count != null && count > 0) {
            return;
        }
        jdbcTemplate.update(
                "INSERT INTO mail_template (name, template_type, subject, content, enabled) VALUES (?, ?, ?, ?, ?)",
                name,
                type,
                subject,
                content,
                enabled
        );
    }

    private void ensureIndex(String tableName, String indexName, String ddl) throws Exception {
        if (!hasIndex(tableName, indexName)) {
            jdbcTemplate.execute(ddl);
        }
    }

    private boolean hasColumn(String tableName, String columnName) throws Exception {
        try (Connection connection = dataSource.getConnection();
             ResultSet columns = connection.getMetaData().getColumns(connection.getCatalog(), null, tableName, columnName)) {
            return columns.next();
        }
    }

    private boolean hasTable(String tableName) throws Exception {
        try (Connection connection = dataSource.getConnection();
             ResultSet tables = connection.getMetaData().getTables(connection.getCatalog(), null, tableName, null)) {
            return tables.next();
        }
    }

    private boolean hasIndex(String tableName, String indexName) throws Exception {
        try (Connection connection = dataSource.getConnection();
             ResultSet indexes = connection.getMetaData().getIndexInfo(connection.getCatalog(), null, tableName, false, false)) {
            while (indexes.next()) {
                if (indexName.equalsIgnoreCase(indexes.getString("INDEX_NAME"))) {
                    return true;
                }
            }
            return false;
        }
    }

    private void ensureDefaultModels() {
        upsertModel("DEEPSEEK_REASONER", "DeepSeek Reasoner", "DEEPSEEK", "deepseek-reasoner", "https://api.deepseek.com", "DEEPSEEK_API_KEY", 0.6, 4096, "", 30);
        upsertModel("QWEN_PLUS", "通义千问 Plus", "QWEN", "qwen-plus", "https://dashscope.aliyuncs.com/compatible-mode/v1", "DASHSCOPE_API_KEY", 0.7, 2048, "", 40);
        upsertModel("DOUBAO_SEED_2_0_MINI_260428", "豆包 Seed 2.0 Mini", "DOUBAO", "doubao-seed-2-0-mini-260428", "https://ark.cn-beijing.volces.com/api/v3", "ARK_API_KEY", 0.7, 4096, "", 50);
        jdbcTemplate.update("UPDATE ai_model SET name = '豆包 Seed 2.0 Mini 260428', model_name = 'doubao-seed-2-0-mini-260428', " +
                "base_url = 'https://ark.cn-beijing.volces.com/api/v3', api_key_env = 'ARK_API_KEY', max_tokens = 4096, updated_at = NOW() " +
                "WHERE code = 'DOUBAO_SEED_2_0_MINI' AND model_name IN ('doubao-seed-2-0-mini', 'doubao-seed-2-0-lite-260215')");
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'DOUBAO_SEED_2_0_MINI_260428' WHERE model_code = 'DOUBAO_SEED_2_0_MINI'");
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'DOUBAO_SEED_2_0_LITE_260428' WHERE model_code = 'DOUBAO_SEED_2_0_LITE'");
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'DOUBAO_SEED_2_0_PRO_260215' WHERE model_code = 'DOUBAO_SEED_2_0_PRO'");
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'DOUBAO_SEED_2_0_CODE_PREVIEW_260215' WHERE model_code = 'DOUBAO_SEED_2_0_CODE_PREVIEW'");
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'QWEN_PLUS' WHERE model_code = 'QWEN_LONG'");
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'DEEPSEEK_REASONER' WHERE model_code IN ('DEEPSEEK_V4_FLASH', 'DEEPSEEK_V4_PRO', 'DEEPSEEK_CHAT')");
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'QWEN_PLUS' WHERE model_code IN ('QWEN_PLUS_LATEST', 'QWEN_MAX', 'QWEN_TURBO')");
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'DOUBAO_SEED_2_0_MINI_260428' WHERE model_code IN (" +
                "'DOUBAO_SEED_2_0_LITE_260428', 'DOUBAO_SEED_2_0_PRO_260215', 'DOUBAO_SEED_2_0_LITE_260215', 'DOUBAO_SEED_2_0_MINI_260215', " +
                "'DOUBAO_SEED_2_0_CODE_PREVIEW_260215', 'DOUBAO_SEED_1_8_251228')");
        jdbcTemplate.update("DELETE FROM ai_model WHERE code IN ('DOUBAO_SEED_2_0_MINI', 'DOUBAO_SEED_2_0_LITE', 'DOUBAO_SEED_2_0_PRO', 'DOUBAO_SEED_2_0_CODE_PREVIEW')");
        jdbcTemplate.update("DELETE FROM ai_model WHERE code IN ('DEEPSEEK_V4_FLASH', 'DEEPSEEK_V4_PRO', 'DEEPSEEK_CHAT', 'QWEN_PLUS_LATEST', 'QWEN_MAX', 'QWEN_TURBO', 'QWEN_LONG', " +
                "'DOUBAO_SEED_2_0_LITE_260428', 'DOUBAO_SEED_2_0_PRO_260215', 'DOUBAO_SEED_2_0_LITE_260215', 'DOUBAO_SEED_2_0_MINI_260215', " +
                "'DOUBAO_SEED_2_0_CODE_PREVIEW_260215', 'DOUBAO_SEED_1_8_251228')");
        jdbcTemplate.update("UPDATE ai_model SET provider = 'XIAOMI', updated_at = NOW() WHERE LOWER(model_name) LIKE 'mimo-%'");
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'DEEPSEEK_REASONER' WHERE model_code IS NULL OR model_code = '' OR model_code = 'MOCK_DEFAULT'");
        jdbcTemplate.update("DELETE FROM ai_model WHERE code = 'MOCK_DEFAULT'");
        jdbcTemplate.update("UPDATE ai_tool_category c SET model_code = (" +
                "SELECT picked.model_code FROM (" +
                "SELECT category, model_code FROM ai_tool WHERE model_code IS NOT NULL AND model_code <> '' ORDER BY sort_order ASC, id ASC" +
                ") picked WHERE picked.category = c.code LIMIT 1" +
                ") WHERE c.model_code IS NULL OR c.model_code = ''");
    }

    private void ensureDefaultProviders() {
        upsertProvider("DEEPSEEK", "DeepSeek", "https://api.deepseek.com", "DEEPSEEK_API_KEY", 20);
        upsertProvider("OPENAI_COMPATIBLE", "OpenAI兼容", "", "OPENAI_COMPATIBLE_API_KEY", 30);
        upsertProvider("QWEN", "通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "DASHSCOPE_API_KEY", 40);
        upsertProvider("DOUBAO", "豆包/火山方舟", "https://ark.cn-beijing.volces.com/api/v3", "ARK_API_KEY", 50);
        upsertProvider("XIAOMI", "小米", "https://api.xiaomimimo.com/v1", "XIAOMI_MIMO_API_KEY", 60);
        jdbcTemplate.update("DELETE FROM ai_provider WHERE code = 'MOCK'");
    }

    private void upsertProvider(String code, String name, String baseUrl, String apiKeyEnv, int sortOrder) {
        jdbcTemplate.update(
                "INSERT INTO ai_provider (code, name, base_url, api_key_env, sort_order, enabled) VALUES (?, ?, ?, ?, ?, 1) " +
                        "ON DUPLICATE KEY UPDATE name = VALUES(name), base_url = VALUES(base_url), " +
                        "api_key_env = VALUES(api_key_env), sort_order = VALUES(sort_order)",
                code,
                name,
                baseUrl,
                apiKeyEnv,
                sortOrder
        );
    }

    private void upsertModel(String code, String name, String provider, String modelName, String baseUrl,
                             String apiKeyEnv, Double temperature, Integer maxTokens, String systemPrompt, int sortOrder) {
        jdbcTemplate.update(
                "INSERT INTO ai_model (code, name, provider, model_name, base_url, api_key, api_key_env, temperature, max_tokens, system_prompt, sort_order, enabled) " +
                        "VALUES (?, ?, ?, ?, ?, '', ?, ?, ?, ?, ?, 1) ON DUPLICATE KEY UPDATE " +
                        "name = VALUES(name), provider = VALUES(provider), model_name = VALUES(model_name), " +
                        "base_url = VALUES(base_url), api_key_env = VALUES(api_key_env), temperature = VALUES(temperature), " +
                        "max_tokens = VALUES(max_tokens), system_prompt = VALUES(system_prompt), sort_order = VALUES(sort_order)",
                code,
                name,
                provider,
                modelName,
                baseUrl,
                apiKeyEnv,
                temperature,
                maxTokens,
                systemPrompt,
                sortOrder
        );
    }
}
