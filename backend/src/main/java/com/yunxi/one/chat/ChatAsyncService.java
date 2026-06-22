package com.yunxi.one.chat;

import com.yunxi.one.model.ActiveModelService;
import com.yunxi.one.model.ModelConfig;
import com.yunxi.one.model.ModelRole;
import com.yunxi.one.model.OpenAiCompatibleModelClient;
import com.yunxi.one.model.dto.ChatModelRequest;
import com.yunxi.one.model.dto.ChatModelResponse;
import com.yunxi.one.model.dto.ModelMessage;
import com.yunxi.one.quota.QuotaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

import static com.yunxi.one.common.util.StringUtils.truncate;

@Service
public class ChatAsyncService {

    private static final Logger log = LoggerFactory.getLogger(ChatAsyncService.class);

    private final JdbcTemplate jdbcTemplate;
    private final QuotaService quotaService;
    private final OpenAiCompatibleModelClient modelClient;
    private final MemoryRepository memoryRepository;
    private final ActiveModelService activeModelService;

    public ChatAsyncService(JdbcTemplate jdbcTemplate, QuotaService quotaService,
                            OpenAiCompatibleModelClient modelClient, MemoryRepository memoryRepository,
                            ActiveModelService activeModelService) {
        this.jdbcTemplate = jdbcTemplate;
        this.quotaService = quotaService;
        this.modelClient = modelClient;
        this.memoryRepository = memoryRepository;
        this.activeModelService = activeModelService;
    }

    @Async("chatAsyncExecutor")
    public void afterConversation(ChatAsyncPayload payload) {
        try {
            saveConversationLog(payload);
            saveTokenBill(payload);
            quotaService.deductConversationQuota(payload.messageId(), payload.userId(), payload.openid(),
                    payload.roleId(), Math.max(1, payload.totalTokens()));
            summarizeAndStoreMemory(payload);
        } catch (Exception exception) {
            log.warn("Chat async task failed: messageId={}", payload.messageId(), exception);
        }
    }

    private void saveConversationLog(ChatAsyncPayload payload) {
        try {
            jdbcTemplate.update("""
                    INSERT INTO chat_conversation_log(message_id, user_id, role_id, openid, user_message,
                        assistant_message, model_name, prompt_tokens, completion_tokens, total_tokens, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, payload.messageId(), payload.userId(), payload.roleId(), payload.openid(),
                    payload.userMessage(), payload.assistantMessage(), payload.modelName(), payload.promptTokens(),
                    payload.completionTokens(), payload.totalTokens(), OffsetDateTime.now());
        } catch (Exception exception) {
            log.warn("Failed to save conversation log for messageId={}", payload.messageId(), exception);
        }
    }

    private void saveTokenBill(ChatAsyncPayload payload) {
        try {
            jdbcTemplate.update("""
                    INSERT INTO chat_token_bill(message_id, user_id, role_id, model_name, prompt_tokens,
                        completion_tokens, total_tokens, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """, payload.messageId(), payload.userId(), payload.roleId(), payload.modelName(),
                    payload.promptTokens(), payload.completionTokens(), payload.totalTokens(), OffsetDateTime.now());
        } catch (Exception exception) {
            log.warn("Failed to save token bill for messageId={}", payload.messageId(), exception);
        }
    }

    private void summarizeAndStoreMemory(ChatAsyncPayload payload) {
        String source = "用户：" + payload.userMessage() + "\n角色：" + payload.assistantMessage();
        ModelConfig config = activeModelService.currentModel();
        String baseUrl = config != null ? config.baseUrl() : null;
        String apiKey = config != null ? config.apiKey() : null;
        String summary;
        try {
            ChatModelRequest request = new ChatModelRequest();
            request.setModel(config != null ? config.modelKey() : payload.modelName());
            request.setMessages(List.of(
                    new ModelMessage(ModelRole.SYSTEM.getValue(),
                            "请将本轮微信陪伴对话压缩成一条长期记忆。只保留用户偏好、事实、关系进展和重要情绪线索，120字以内。不要记录无意义寒暄。"),
                    new ModelMessage(ModelRole.USER.getValue(), source)
            ));
            request.setMaxTokens(240);
            ChatModelResponse response = modelClient.chat(request, baseUrl, apiKey);
            summary = response == null ? null : response.firstContent();
        } catch (Exception exception) {
            log.debug("Memory summarization failed, using deterministic fallback: {}", exception.getMessage());
            summary = null;
        }
        if (summary == null || summary.isBlank()) {
            summary = "用户说：" + truncate(payload.userMessage(), 100);
        }
        summary = truncate(summary.trim(), 160);
        List<Double> embedding;
        try {
            embedding = modelClient.embed(summary, baseUrl, apiKey);
        } catch (Exception exception) {
            embedding = List.of();
        }
        memoryRepository.saveMemory(payload.userId(), payload.roleId(), payload.messageId(), summary, embedding);
    }

    public record ChatAsyncPayload(String messageId, Long userId, Long roleId, String openid, String userMessage,
                                   String assistantMessage, String modelName, int promptTokens, int completionTokens,
                                   int totalTokens) {
    }
}
