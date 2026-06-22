package com.yunxi.one.captcha;

import com.yunxi.one.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/public/captcha")
public class CaptchaController {

    private final CaptchaService captchaService;

    public CaptchaController(CaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> generate() throws IOException {
        CaptchaService.SliderCaptchaResult result = captchaService.generate();
        return ApiResponse.ok(Map.of(
                "captchaId", result.captchaId(),
                "bgImage", result.bgImage(),
                "pieceImage", result.pieceImage(),
                "y", result.y()
        ));
    }
}
