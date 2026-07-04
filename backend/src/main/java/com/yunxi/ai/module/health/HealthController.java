package com.yunxi.ai.module.health;

import com.yunxi.ai.common.api.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public ApiResult<Map<String, String>> health() {
        Map<String, String> data = new LinkedHashMap<String, String>();
        data.put("status", "ok");
        data.put("service", "yunxi-ai-backend");
        return ApiResult.ok(data);
    }
}
