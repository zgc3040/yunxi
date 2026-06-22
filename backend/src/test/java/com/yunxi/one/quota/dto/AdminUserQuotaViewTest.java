package com.yunxi.one.quota.dto;

import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.domain.UserQuota;
import com.yunxi.one.common.security.UserRole;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AdminUserQuotaViewTest {

    @Test
    void masksPhoneForListRepresentation() {
        UserAccount user = new UserAccount(1L, "13812345678", null, null, "昵称",
                UserRole.USER, "PHONE", 1, OffsetDateTime.now());
        UserQuota quota = new UserQuota(1L, 100, 0, 100);

        AdminUserQuotaView view = new AdminUserQuotaView(user, quota, "会员", null, true);

        assertThat(view.getPhone()).isEqualTo("138****5678");
    }
}
