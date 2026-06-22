package com.yunxi.one.admin.audit;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContentAuditServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private AdminPlatformConfigService platformConfigService;

    @InjectMocks
    private ContentAuditService contentAuditService;

    private void enableAudit() {
        lenient().when(platformConfigService.getBooleanConfig("contentAudit", "enabled", true))
                .thenReturn(true);
        lenient().when(platformConfigService.getBooleanConfig("contentAudit", "textAuditEnabled", true))
                .thenReturn(true);
    }

    private void setSensitiveWords(Set<String> words) throws Exception {
        Field wordsField = ContentAuditService.class.getDeclaredField("sensitiveWords");
        wordsField.setAccessible(true);
        wordsField.set(contentAuditService, words);
    }

    private void setWordCategories(Map<String, String> categories) throws Exception {
        Field categoriesField = ContentAuditService.class.getDeclaredField("wordCategories");
        categoriesField.setAccessible(true);
        categoriesField.set(contentAuditService, categories);
    }

    private void preventRefresh() throws Exception {
        Field lastRefreshField = ContentAuditService.class.getDeclaredField("lastRefresh");
        lastRefreshField.setAccessible(true);
        java.util.concurrent.atomic.AtomicLong lastRefresh =
                (java.util.concurrent.atomic.AtomicLong) lastRefreshField.get(contentAuditService);
        lastRefresh.set(System.currentTimeMillis());
    }

    // 1. 测试审核关闭时返回 pass
    @Test
    @DisplayName("auditText - 审核关闭时返回 pass")
    void auditText_returnsPass_whenAuditDisabled() {
        when(platformConfigService.getBooleanConfig("contentAudit", "enabled", true))
                .thenReturn(false);

        ContentAuditService.AuditResult result =
                contentAuditService.auditText("包含敏感词的文本", 1L, "openid", "text");

        assertTrue(result.isPass());
        verify(jdbcTemplate, never()).queryForList(anyString(), any(Object[].class));
    }

    // 2. 测试文本包含敏感词时返回 block
    @Test
    @DisplayName("auditText - 包含敏感词时返回 block")
    void auditText_returnsBlock_whenTextContainsSensitiveWord() throws Exception {
        enableAudit();
        preventRefresh();
        setSensitiveWords(Set.of("赌博", "色情"));
        setWordCategories(Map.of("赌博", "illegal", "色情", "nsfw"));
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(1);

        ContentAuditService.AuditResult result =
                contentAuditService.auditText("这个网站涉及赌博活动", 1L, "openid", "text");

        assertTrue(result.isBlock());
        assertEquals("sensitive_word", result.violationType());
        assertNotNull(result.detail());
        assertTrue(result.detail().contains("赌博"));
    }

    // 3. 测试 warn 级别词（当前实现中 textAudit 不返回 warn，该行为仅存在于 imageAudit）
    @Test
    @Disabled("当前 ContentAuditService.auditText 仅返回 pass 或 block，warn 仅在 auditImage 中产生")
    @DisplayName("auditText - 匹配 warn 级别词时返回 warn（待实现）")
    void auditText_returnsWarn_whenTextMatchesWarnLevelWord() {
        // 预期行为：当敏感词表支持 warn 级别分类时，匹配 warn 级别词应返回 AuditResult.warn
        // 当前实现中 auditText 对所有敏感词统一返回 block，此测试等待 warn 级别功能实现
    }

    // 4. 测试干净文本返回 pass
    @Test
    @DisplayName("auditText - 干净文本返回 pass")
    void auditText_returnsPass_forCleanText() throws Exception {
        enableAudit();
        preventRefresh();
        setSensitiveWords(Set.of("赌博", "色情", "暴力"));

        ContentAuditService.AuditResult result =
                contentAuditService.auditText("今天天气真好，适合出去散步", 1L, "openid", "text");

        assertTrue(result.isPass());
        assertNull(result.violationType());
        assertNull(result.detail());
    }

    // 5. 测试 null 和空文本
    @Test
    @DisplayName("auditText - null 文本返回 pass")
    void auditText_returnsPass_whenTextIsNull() {
        enableAudit();

        ContentAuditService.AuditResult result =
                contentAuditService.auditText(null, 1L, "openid", "text");

        assertTrue(result.isPass());
    }

    @Test
    @DisplayName("auditText - 空字符串返回 pass")
    void auditText_returnsPass_whenTextIsEmpty() {
        enableAudit();

        ContentAuditService.AuditResult result =
                contentAuditService.auditText("", 1L, "openid", "text");

        assertTrue(result.isPass());
    }

    @Test
    @DisplayName("auditText - 纯空白字符串返回 pass")
    void auditText_returnsPass_whenTextIsBlank() {
        enableAudit();

        ContentAuditService.AuditResult result =
                contentAuditService.auditText("   ", 1L, "openid", "text");

        assertTrue(result.isPass());
    }

    // 6. 测试 textAuditEnabled 关闭时返回 pass
    @Test
    @DisplayName("auditText - 文本审核关闭时返回 pass")
    void auditText_returnsPass_whenTextAuditDisabled() {
        when(platformConfigService.getBooleanConfig("contentAudit", "enabled", true))
                .thenReturn(true);
        when(platformConfigService.getBooleanConfig("contentAudit", "textAuditEnabled", true))
                .thenReturn(false);

        ContentAuditService.AuditResult result =
                contentAuditService.auditText("包含赌博内容", 1L, "openid", "text");

        assertTrue(result.isPass());
    }

    // 7. 测试大小写不敏感匹配
    @Test
    @DisplayName("auditText - 大小写不敏感匹配敏感词")
    void auditText_matchesCaseInsensitive() throws Exception {
        enableAudit();
        preventRefresh();
        setSensitiveWords(Set.of("abc"));
        setWordCategories(Map.of("abc", "test"));
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(1);

        ContentAuditService.AuditResult result =
                contentAuditService.auditText("This contains ABC text", 1L, "openid", "text");

        assertTrue(result.isBlock());
    }

    // 8. 测试 AuditResult 记录类型的基本行为
    @Test
    @DisplayName("AuditResult - pass/warn/block 工厂方法正确")
    void auditResult_factoryMethods() {
        ContentAuditService.AuditResult pass = ContentAuditService.AuditResult.pass();
        assertTrue(pass.isPass());
        assertFalse(pass.isViolation());
        assertNull(pass.violationType());
        assertNull(pass.detail());

        ContentAuditService.AuditResult warn = ContentAuditService.AuditResult.warn("type", "detail");
        assertTrue(warn.isWarn());
        assertTrue(warn.isViolation());
        assertEquals("type", warn.violationType());
        assertEquals("detail", warn.detail());

        ContentAuditService.AuditResult block = ContentAuditService.AuditResult.block("type", "detail");
        assertTrue(block.isBlock());
        assertTrue(block.isViolation());
        assertEquals("type", block.violationType());
        assertEquals("detail", block.detail());
    }
}
