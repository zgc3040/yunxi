package com.yunxi.one.invitation;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.invitation.dto.BindInvitationRequest;
import com.yunxi.one.invitation.dto.InvitationRecordView;
import com.yunxi.one.invitation.dto.InvitationSummaryView;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/user/invitations")
public class UserInvitationController {

    private final InvitationService invitationService;

    public UserInvitationController(InvitationService invitationService) {
        this.invitationService = invitationService;
    }

    @GetMapping("/summary")
    public ApiResponse<InvitationSummaryView> getSummary() {
        return ApiResponse.ok(invitationService.getSummary(currentUserId()));
    }

    @PostMapping("/bind")
    public ApiResponse<InvitationSummaryView> bindInviteCode(@Valid @RequestBody BindInvitationRequest request) {
        return ApiResponse.ok(invitationService.bindInviteCode(currentUserId(), request.getInviteCode()));
    }

    @GetMapping("/records")
    public ApiResponse<List<InvitationRecordView>> listRecords() {
        return ApiResponse.ok(invitationService.listRecords(currentUserId()));
    }

    private Long currentUserId() {
        return UserContextHolder.get()
                .map(user -> user.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
    }
}
