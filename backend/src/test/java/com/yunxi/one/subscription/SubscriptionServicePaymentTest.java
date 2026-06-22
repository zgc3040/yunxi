package com.yunxi.one.subscription;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.payment.AlipayService;
import com.yunxi.one.payment.WxPayService;
import com.yunxi.one.quota.QuotaService;
import com.yunxi.one.subscription.domain.UserOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SubscriptionServicePaymentTest {

    private JdbcTemplate jdbcTemplate;
    private QuotaService quotaService;
    private SubscriptionService service;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        quotaService = mock(QuotaService.class);
        service = new SubscriptionService(jdbcTemplate, quotaService,
                mock(AdminPlatformConfigService.class), mock(AlipayService.class), mock(WxPayService.class));
    }

    @Test
    void settlesPendingOrderOnlyOnce() {
        stubOrder(order("PENDING", null));
        when(jdbcTemplate.update(anyString(), any(), any(), any(), any(), any())).thenReturn(1);

        service.handleAlipayNotify("ORDER-1", "TRADE-1", "TRADE_SUCCESS", "9.90");

        verify(quotaService).grantMembershipQuota(eq(7L), eq(1000), any(OffsetDateTime.class),
                eq("支付宝充值：月卡"));
    }

    @Test
    void rejectsAmountMismatchWithoutCreditingQuota() {
        stubOrder(order("PENDING", null));

        assertThrows(BusinessException.class,
                () -> service.handleAlipayNotify("ORDER-1", "TRADE-1", "TRADE_SUCCESS", "8.90"));

        verify(jdbcTemplate, never()).update(anyString(), any(), any(), any(), any(), any());
        verifyNoInteractions(quotaService);
    }

    @Test
    void duplicateCallbackWithSameTransactionIsIdempotent() {
        stubOrder(order("PAID", "TRADE-1"));

        service.handleAlipayNotify("ORDER-1", "TRADE-1", "TRADE_SUCCESS", "9.90");

        verify(jdbcTemplate, never()).update(anyString(), any(), any(), any(), any(), any());
        verifyNoInteractions(quotaService);
    }

    @Test
    void concurrentLoserDoesNotCreditQuota() {
        stubOrder(order("PENDING", null));
        when(jdbcTemplate.update(anyString(), any(), any(), any(), any(), any())).thenReturn(0);

        service.handleAlipayNotify("ORDER-1", "TRADE-1", "TRADE_SUCCESS", "9.90");

        verifyNoInteractions(quotaService);
    }

    private void stubOrder(UserOrder order) {
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq("ORDER-1")))
                .thenReturn(List.of(order));
    }

    private UserOrder order(String status, String transactionId) {
        return new UserOrder(1L, 7L, "月卡", new BigDecimal("9.90"), 1000,
                30, status, "ORDER-1", "ALIPAY", transactionId, null, OffsetDateTime.now());
    }
}
