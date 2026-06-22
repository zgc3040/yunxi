package com.yunxi.one.admin.audit;

import com.yunxi.one.common.security.RequireAdmin;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdminAuditControllerSecurityTest {

    @Test
    void requiresAdministratorForEveryAuditEndpoint() {
        assertThat(AdminAuditController.class).hasAnnotation(RequireAdmin.class);
    }
}
