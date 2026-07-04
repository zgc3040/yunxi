package com.yunxi.ai.module.user;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.auth.dto.UserSummaryResponse;
import com.yunxi.ai.module.user.dto.BindMobileRequest;
import com.yunxi.ai.module.user.dto.BindEmailRequest;
import com.yunxi.ai.module.user.dto.ChangePasswordRequest;
import com.yunxi.ai.module.user.dto.SendBindMobileCodeRequest;
import com.yunxi.ai.module.user.dto.SendBindEmailCodeRequest;
import com.yunxi.ai.module.user.dto.SendUnbindEmailCodeRequest;
import com.yunxi.ai.module.user.dto.UnbindEmailRequest;
import com.yunxi.ai.module.user.dto.UpdateNicknameRequest;
import com.yunxi.ai.module.user.dto.UpdateUsernameRequest;
import com.yunxi.ai.module.user.dto.AgentInviteResponse;
import com.yunxi.ai.module.user.dto.AgentIncomeResponse;
import com.yunxi.ai.module.user.dto.AgentCustomersResponse;
import com.yunxi.ai.module.user.dto.AgentFansResponse;
import com.yunxi.ai.module.user.dto.AgentRewardOrdersResponse;
import com.yunxi.ai.module.user.dto.AlipayAccountRequest;
import com.yunxi.ai.module.user.dto.UserCenterResponse;
import com.yunxi.ai.module.user.dto.WithdrawalCreateRequest;
import com.yunxi.ai.module.user.dto.WithdrawalSummaryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public ApiResult<UserSummaryResponse> profile() {
        return ApiResult.ok(userService.profile());
    }

    @GetMapping("/center")
    public ApiResult<UserCenterResponse> center(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return ApiResult.ok(userService.center(authorization));
    }

    @GetMapping("/agent/invite")
    public ApiResult<AgentInviteResponse> agentInvite() {
        return ApiResult.ok(userService.agentInvite());
    }

    @GetMapping("/agent/income")
    public ApiResult<AgentIncomeResponse> agentIncome(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String timeRange) {
        return ApiResult.ok(userService.agentIncome(status, timeRange));
    }

    @GetMapping("/agent/fans")
    public ApiResult<AgentFansResponse> agentFans(@RequestParam(required = false) String status) {
        return ApiResult.ok(userService.agentFans(status));
    }

    @GetMapping("/agent/customers")
    public ApiResult<AgentCustomersResponse> agentCustomers() {
        return ApiResult.ok(userService.agentCustomers());
    }

    @GetMapping("/agent/reward-orders")
    public ApiResult<AgentRewardOrdersResponse> agentRewardOrders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String timeRange) {
        return ApiResult.ok(userService.agentRewardOrders(status, timeRange));
    }

    @PutMapping("/password")
    public ApiResult<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
        return ApiResult.ok(null);
    }

    @PutMapping("/nickname")
    public ApiResult<UserSummaryResponse> updateNickname(@Valid @RequestBody UpdateNicknameRequest request) {
        return ApiResult.ok(userService.updateNickname(request));
    }

    @PutMapping("/username")
    public ApiResult<UserSummaryResponse> updateUsername(@Valid @RequestBody UpdateUsernameRequest request) {
        return ApiResult.ok(userService.updateUsername(request));
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResult<UserSummaryResponse> updateAvatar(@RequestPart("file") MultipartFile file) throws IOException {
        return ApiResult.ok(userService.updateAvatar(file));
    }

    @PostMapping("/email-code")
    public ApiResult<Void> sendBindEmailCode(@Valid @RequestBody SendBindEmailCodeRequest request) {
        userService.sendBindEmailCode(request);
        return ApiResult.ok(null);
    }

    @PutMapping("/email")
    public ApiResult<UserSummaryResponse> bindEmail(@Valid @RequestBody BindEmailRequest request) {
        return ApiResult.ok(userService.bindEmail(request));
    }

    @PostMapping("/mobile-code")
    public ApiResult<Void> sendBindMobileCode(@Valid @RequestBody SendBindMobileCodeRequest request) {
        userService.sendBindMobileCode(request);
        return ApiResult.ok(null);
    }

    @PutMapping("/mobile")
    public ApiResult<UserSummaryResponse> bindMobile(@Valid @RequestBody BindMobileRequest request) {
        return ApiResult.ok(userService.bindMobile(request));
    }

    @PutMapping("/alipay-account")
    public ApiResult<UserSummaryResponse> updateAlipayAccount(@Valid @RequestBody AlipayAccountRequest request) {
        return ApiResult.ok(userService.updateAlipayAccount(request));
    }

    @GetMapping("/withdrawals")
    public ApiResult<WithdrawalSummaryResponse> withdrawals(@RequestParam(required = false, defaultValue = "false") boolean all) {
        return ApiResult.ok(userService.withdrawalSummary(all));
    }

    @PostMapping("/withdrawals")
    public ApiResult<WithdrawalSummaryResponse> createWithdrawal(@RequestBody WithdrawalCreateRequest request) {
        return ApiResult.ok(userService.createWithdrawal(request));
    }

    @PostMapping("/email/unbind-code")
    public ApiResult<Void> sendUnbindEmailCode(@Valid @RequestBody SendUnbindEmailCodeRequest request) {
        userService.sendUnbindEmailCode(request);
        return ApiResult.ok(null);
    }

    @DeleteMapping("/email")
    public ApiResult<UserSummaryResponse> unbindEmail(@Valid @RequestBody UnbindEmailRequest request) {
        return ApiResult.ok(userService.unbindEmail(request));
    }
}
