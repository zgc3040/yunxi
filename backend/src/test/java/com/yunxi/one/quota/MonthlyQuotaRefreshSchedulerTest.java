package com.yunxi.one.quota;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.AuthStore;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.domain.UserQuota;
import com.yunxi.one.common.security.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonthlyQuotaRefreshSchedulerTest {

    @Mock private AdminPlatformConfigService configService;
    @Mock private AuthStore authStore;
    @Mock private JdbcTemplate jdbcTemplate;

    @Test
    void refreshesEveryRegularUserAndExcludesAdministrators() {
        UserAccount user = account(7L, UserRole.USER);
        UserAccount admin = account(1L, UserRole.ADMIN);
        when(configService.getBooleanConfig("membership", "monthlyQuotaRefreshEnabled", false)).thenReturn(true);
        when(configService.getIntConfig("membership", "monthlyQuotaRefreshAmount", 50000)).thenReturn(100);
        when(authStore.listUsers()).thenReturn(List.of(user, admin));
        when(authStore.requireQuota(7L)).thenReturn(new UserQuota(7L, 1000, 250, 750));

        new MonthlyQuotaRefreshScheduler(configService, authStore, jdbcTemplate).monthlyQuotaRefresh();

        verify(authStore).replaceQuota(eq(7L), any(UserQuota.class));
        verify(authStore, never()).requireQuota(1L);
        verify(authStore, never()).replaceQuota(eq(1L), any(UserQuota.class));
    }

    private static UserAccount account(Long id, UserRole role) {
        return new UserAccount(id, role == UserRole.USER ? "19900000000" : null,
                role == UserRole.ADMIN ? "admin" : null, null, "test", role,
                role == UserRole.ADMIN ? "ADMIN_CREATE" : "PHONE_SMS", 1, OffsetDateTime.now());
    }
}
