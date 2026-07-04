package com.yunxi.ai.module.member;

import com.yunxi.ai.common.api.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/member")
public class MemberPackageController {

    private final MemberPackageRepository memberPackageRepository;

    public MemberPackageController(MemberPackageRepository memberPackageRepository) {
        this.memberPackageRepository = memberPackageRepository;
    }

    @GetMapping("/packages")
    public ApiResult<List<MemberPackageResponse>> packages() {
        return ApiResult.ok(memberPackageRepository.findEnabledPackages("MEMBER"));
    }

    @GetMapping("/agent-packages")
    public ApiResult<List<MemberPackageResponse>> agentPackages() {
        return ApiResult.ok(memberPackageRepository.findEnabledPackages("AGENT"));
    }
}
