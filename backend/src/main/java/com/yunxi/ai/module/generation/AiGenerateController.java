package com.yunxi.ai.module.generation;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.generation.dto.GenerateRequest;
import com.yunxi.ai.module.generation.dto.GenerateResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/ai")
public class AiGenerateController {

    private final AiGenerateService aiGenerateService;

    public AiGenerateController(AiGenerateService aiGenerateService) {
        this.aiGenerateService = aiGenerateService;
    }

    @PostMapping("/generate")
    public ApiResult<GenerateResponse> generate(@Valid @RequestBody GenerateRequest request) {
        return ApiResult.ok(aiGenerateService.generate(request));
    }

    @PostMapping(value = "/generate/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> generateStream(@Valid @RequestBody GenerateRequest request) {
        return ResponseEntity.ok()
                .header("Cache-Control", "no-cache")
                .header("Connection", "keep-alive")
                .header("X-Accel-Buffering", "no")
                .body(aiGenerateService.generateStream(request));
    }
}
