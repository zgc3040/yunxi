package com.yunxi.ai.module.health;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@Profile("dev")
@Validated
@RestController
@RequestMapping("/api/dev")
public class DevExceptionController {

    @GetMapping("/business-error")
    public ApiResult<Void> businessError() {
        throw new BusinessException(ErrorCode.AI_TOOL_NOT_FOUND);
    }

    @PostMapping("/validation-error")
    public ApiResult<String> validationError(@Valid @RequestBody HealthCheckRequest request) {
        return ApiResult.ok(request.getName());
    }
}
