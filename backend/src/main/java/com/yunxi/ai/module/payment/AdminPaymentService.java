package com.yunxi.ai.module.payment;

import com.yunxi.ai.module.generation.dto.PageResponse;
import com.yunxi.ai.module.payment.dto.AdminPaymentConfigResponse;
import com.yunxi.ai.module.payment.dto.AdminPaymentOrderResponse;
import com.yunxi.ai.module.payment.dto.AdminPaymentReportResponse;
import com.yunxi.ai.module.payment.dto.AdminWithdrawalResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class AdminPaymentService {
    private final AdminPaymentRepository repository;

    public AdminPaymentService(AdminPaymentRepository repository) {
        this.repository = repository;
    }

    public AdminPaymentConfigResponse config() {
        return repository.paymentConfig();
    }

    public AdminPaymentConfigResponse saveConfig(AdminPaymentConfigResponse request) {
        repository.savePaymentConfig(request);
        return repository.paymentConfig();
    }

    public PageResponse<AdminPaymentOrderResponse> orders(int page, int pageSize, String keyword, String status, String payMethod) {
        return repository.orderPage(page, pageSize, keyword, status, payMethod, false);
    }

    public PageResponse<AdminPaymentOrderResponse> refunds(int page, int pageSize, String keyword, String status, String payMethod) {
        return repository.orderPage(page, pageSize, keyword, status, payMethod, true);
    }

    public void deleteOrder(Long id) {
        repository.deleteOrder(id);
    }

    public void deleteOrders(List<Long> ids) {
        repository.deleteOrders(ids);
    }

    public AdminPaymentReportResponse report() {
        return repository.report();
    }

    public PageResponse<AdminWithdrawalResponse> withdrawals(int page, int pageSize, String keyword, String status) {
        return repository.withdrawalPage(page, pageSize, keyword, normalizeWithdrawalStatus(status, true));
    }

    public void updateWithdrawalStatus(Long id, String status) {
        repository.updateWithdrawalStatus(id, normalizeWithdrawalStatus(status, false));
    }

    public void updateWithdrawalStatuses(List<Long> ids, String status) {
        repository.updateWithdrawalStatuses(ids, normalizeWithdrawalStatus(status, false));
    }

    public void deleteWithdrawal(Long id) {
        repository.deleteWithdrawal(id);
    }

    public void deleteWithdrawals(List<Long> ids) {
        repository.deleteWithdrawals(ids);
    }

    public byte[] exportPendingPaymentWithdrawals() {
        List<AdminWithdrawalResponse> records = repository.exportPendingPaymentWithdrawals();
        StringBuilder html = new StringBuilder();
        html.append("<html><head><meta charset=\"UTF-8\"></head><body><table border=\"1\">");
        html.append("<tr><th>姓名</th><th>收款账号</th><th>实付金额</th></tr>");
        for (AdminWithdrawalResponse record : records) {
            html.append("<tr><td>").append(escape(record.getRealName())).append("</td><td>")
                    .append(escape(record.getAccount())).append("</td><td>")
                    .append(record.getActualAmount() == null ? "0.00" : record.getActualAmount().setScale(2, java.math.BigDecimal.ROUND_HALF_UP).toPlainString())
                    .append("</td></tr>");
        }
        html.append("</table></body></html>");
        return html.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String normalizeWithdrawalStatus(String status, boolean allowEmpty) {
        if (!StringUtils.hasText(status)) {
            return allowEmpty ? "" : "PENDING_REVIEW";
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if ("PENDING_REVIEW".equals(normalized) || "PENDING_PAYMENT".equals(normalized) || "SUCCESS".equals(normalized)) {
            return normalized;
        }
        return allowEmpty ? "" : "PENDING_REVIEW";
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
