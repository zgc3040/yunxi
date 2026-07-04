package com.yunxi.ai.module.payment;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.admin.dto.BatchIdsRequest;
import com.yunxi.ai.module.generation.dto.PageResponse;
import com.yunxi.ai.module.payment.dto.AdminPaymentConfigResponse;
import com.yunxi.ai.module.payment.dto.AdminPaymentOrderResponse;
import com.yunxi.ai.module.payment.dto.AdminPaymentReportResponse;
import com.yunxi.ai.module.payment.dto.AdminWithdrawalResponse;
import com.yunxi.ai.module.payment.dto.BatchWithdrawalStatusRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/payment")
public class AdminPaymentController {
    private final AdminPaymentService service;

    public AdminPaymentController(AdminPaymentService service) {
        this.service = service;
    }

    @GetMapping("/config")
    public ApiResult<AdminPaymentConfigResponse> config() {
        return ApiResult.ok(service.config());
    }

    @PutMapping("/config")
    public ApiResult<AdminPaymentConfigResponse> saveConfig(@RequestBody AdminPaymentConfigResponse request) {
        return ApiResult.ok(service.saveConfig(request));
    }

    @GetMapping("/orders")
    public ApiResult<PageResponse<AdminPaymentOrderResponse>> orders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String payMethod) {
        return ApiResult.ok(service.orders(page, pageSize, keyword, status, payMethod));
    }

    @DeleteMapping("/orders/{id}")
    public ApiResult<Void> deleteOrder(@PathVariable Long id) {
        service.deleteOrder(id);
        return ApiResult.ok(null);
    }

    @PostMapping("/orders/batch-delete")
    public ApiResult<Void> deleteOrders(@RequestBody BatchIdsRequest request) {
        service.deleteOrders(request.getIds());
        return ApiResult.ok(null);
    }

    @GetMapping("/refunds")
    public ApiResult<PageResponse<AdminPaymentOrderResponse>> refunds(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String payMethod) {
        return ApiResult.ok(service.refunds(page, pageSize, keyword, status, payMethod));
    }

    @GetMapping("/withdrawals")
    public ApiResult<PageResponse<AdminWithdrawalResponse>> withdrawals(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResult.ok(service.withdrawals(page, pageSize, keyword, status));
    }

    @PutMapping("/withdrawals/{id}/status")
    public ApiResult<Void> updateWithdrawalStatus(@PathVariable Long id, @RequestBody Map<String, String> request) {
        service.updateWithdrawalStatus(id, request == null ? null : request.get("status"));
        return ApiResult.ok(null);
    }

    @PostMapping("/withdrawals/batch-status")
    public ApiResult<Void> updateWithdrawalStatuses(@RequestBody BatchWithdrawalStatusRequest request) {
        service.updateWithdrawalStatuses(request.getIds(), request.getStatus());
        return ApiResult.ok(null);
    }

    @DeleteMapping("/withdrawals/{id}")
    public ApiResult<Void> deleteWithdrawal(@PathVariable Long id) {
        service.deleteWithdrawal(id);
        return ApiResult.ok(null);
    }

    @PostMapping("/withdrawals/batch-delete")
    public ApiResult<Void> deleteWithdrawals(@RequestBody BatchIdsRequest request) {
        service.deleteWithdrawals(request.getIds());
        return ApiResult.ok(null);
    }

    @GetMapping("/withdrawals/export")
    public ResponseEntity<byte[]> exportWithdrawals() {
        byte[] body = service.exportPendingPaymentWithdrawals();
        String filename = "withdrawals-" + LocalDate.now() + ".xls";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.ms-excel;charset=UTF-8"))
                .body(body);
    }

    @GetMapping("/report")
    public ApiResult<AdminPaymentReportResponse> report() {
        return ApiResult.ok(service.report());
    }
}
