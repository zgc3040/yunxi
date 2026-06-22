package com.yunxi.one.subscription;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.subscription.dto.MonthlyRefreshInfoView;
import com.yunxi.one.subscription.dto.SubscriptionOrderView;
import com.yunxi.one.subscription.dto.SubscriptionPlanView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/user/subscriptions")
public class UserSubscriptionController {

    private final SubscriptionService subscriptionService;

    public UserSubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/plans")
    public ApiResponse<List<SubscriptionPlanView>> listPlans() {
        return ApiResponse.ok(subscriptionService.listPlans().stream().map(SubscriptionPlanView::new).toList());
    }

    @GetMapping("/orders")
    public ApiResponse<List<SubscriptionOrderView>> listOrders() {
        return ApiResponse.ok(subscriptionService.listUserOrders(currentUserId()));
    }

    @GetMapping("/monthly-refresh-info")
    public ApiResponse<MonthlyRefreshInfoView> getMonthlyRefreshInfo() {
        return ApiResponse.ok(subscriptionService.getMonthlyRefreshInfo());
    }

    @GetMapping("/purchase-notice")
    public ApiResponse<String> getPurchaseNotice() {
        return ApiResponse.ok(subscriptionService.getPurchaseNotice());
    }

    private Long currentUserId() {
        return UserContextHolder.get()
                .map(user -> user.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "Not logged in"));
    }
}