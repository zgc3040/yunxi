package com.yunxi.one.admin.model;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import com.yunxi.one.common.security.UrlSafetyValidator;
import com.yunxi.one.model.ModelConfig;
import com.yunxi.one.model.ModelRole;
import com.yunxi.one.model.OpenAiCompatibleModelClient;
import com.yunxi.one.model.dto.ChatModelRequest;
import com.yunxi.one.model.dto.ChatModelResponse;
import com.yunxi.one.model.dto.ModelMessage;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/models")
@RequireAdmin
public class AdminChatModelController {
    private final AdminChatModelService modelService;
    private final OpenAiCompatibleModelClient modelClient;

    public AdminChatModelController(AdminChatModelService modelService, OpenAiCompatibleModelClient modelClient) {
        this.modelService = modelService;
        this.modelClient = modelClient;
    }

    @GetMapping
    public ApiResponse<List<ChatModelView>> listModels(@RequestParam(required = false) Boolean enabledOnly) {
        return ApiResponse.ok(modelService.listModels(enabledOnly));
    }

    @PostMapping
    public ApiResponse<ChatModelView> createModel(@Valid @RequestBody SaveChatModelRequest request) {
        return ApiResponse.ok(modelService.createModel(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ChatModelView> updateModel(@PathVariable Long id,
                                                  @Valid @RequestBody SaveChatModelRequest request) {
        return ApiResponse.ok(modelService.updateModel(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteModel(@PathVariable Long id) {
        modelService.deleteModel(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/test")
    public ApiResponse<String> testModel(@PathVariable Long id) {
        ModelConfig config = modelService.findConfigById(id);
        UrlSafetyValidator.requireSafePublicUrl(config.baseUrl());
        ChatModelRequest request = new ChatModelRequest();
        request.setModel(config.modelKey());
        request.setMessages(List.of(
                new ModelMessage(ModelRole.USER.getValue(), "Hi")
        ));
        request.setStream(false);
        
        ChatModelResponse response = modelClient.chat(request, config.baseUrl(), config.apiKey());
        String content = response.firstContent();
        return ApiResponse.ok(content != null ? content : "(No content)");
    }
}
