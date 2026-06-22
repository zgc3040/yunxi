package com.yunxi.one.quota;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.AuthStore;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.domain.UserQuota;
import com.yunxi.one.common.security.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class MonthlyQuotaRefreshScheduler {

    private static final Logger log = LoggerFactory.getLogger(MonthlyQuotaRefreshScheduler.class);

    private final AdminPlatformConfigService platformConfigService;
    private final AuthStore authStore;
    private final JdbcTemplate jdbcTemplate;

    public MonthlyQuotaRefreshScheduler(AdminPlatformConfigService platformConfigService,
                                        AuthStore authStore, JdbcTemplate jdbcTemplate) {
        this.platformConfigService = platformConfigService;
        this.authStore = authStore;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 每月1号凌晨2点执行刷新
     * cron表达式: 秒 分 时 日 月 星期
     */
    @Scheduled(cron = "0 0 2 1 * ?")
    public void monthlyQuotaRefresh() {
        if (!platformConfigService.getBooleanConfig("membership", "monthlyQuotaRefreshEnabled", false)) {
            log.debug("Monthly quota refresh is disabled, skipping");
            return;
        }

        int refreshAmount = platformConfigService.getIntConfig("membership", "monthlyQuotaRefreshAmount", 50000);
        if (refreshAmount <= 0) {
            log.warn("Monthly quota refresh amount is invalid: {}", refreshAmount);
            return;
        }

        log.info("Starting monthly quota refresh with amount: {}", refreshAmount);
        OffsetDateTime now = OffsetDateTime.now();

        List<UserAccount> users = authStore.listUsers().stream()
                .filter(user -> user.getRole() == UserRole.USER)
                .toList();

        int successCount = 0;
        for (UserAccount user : users) {
            try {
                refreshUserQuota(user.getId(), refreshAmount, now);
                successCount++;
            } catch (Exception e) {
                log.error("Failed to refresh quota for user: {}", user.getId(), e);
            }
        }

        log.info("Monthly quota refresh completed. Total users: {}, Success: {}", users.size(), successCount);
    }

    private void refreshUserQuota(Long userId, int refreshAmount, OffsetDateTime now) {
        UserQuota quota;
        try {
            quota = authStore.requireQuota(userId);
        } catch (IllegalStateException e) {
            log.debug("User {} has no quota record, skipping refresh", userId);
            return;
        }

        // 计算新的总额度 = 当前总额度 + 刷新额度
        int newTotal = quota.getTotalQuota() + refreshAmount;
        int newRemaining = quota.getRemainingQuota() + refreshAmount;

        UserQuota updatedQuota = new UserQuota(userId, newTotal, quota.getUsedQuota(), newRemaining);
        authStore.replaceQuota(userId, updatedQuota);

        log.debug("Refreshed quota for user {}: +{} tokens, total={}, remaining={}",
                userId, refreshAmount, newTotal, newRemaining);
    }
}
