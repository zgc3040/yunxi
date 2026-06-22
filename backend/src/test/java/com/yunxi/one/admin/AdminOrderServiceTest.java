package com.yunxi.one.admin;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AdminOrderServiceTest {

    @Test
    void deletingOrderAlsoInvalidatesMembership() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.update(argThat(sql -> sql.contains("is_deleted = 1")), eq(11L), eq(12L)))
                .thenReturn(2);

        int deleted = new AdminOrderService(jdbcTemplate).deleteOrders(List.of(11L, 12L));

        assertEquals(2, deleted);
        verify(jdbcTemplate).update(argThat(sql -> sql.contains("admin_hidden = 1")
                && sql.contains("is_deleted = 1")), eq(11L), eq(12L));
    }
}
