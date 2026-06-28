package com.yunxi.one.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.chat.dto.ConversationTurn;
import com.yunxi.one.chat.dto.MemoryHit;
import com.yunxi.one.model.ModelRole;
import com.yunxi.one.model.dto.ChatModelRequest;
import com.yunxi.one.model.dto.ModelMessage;
import com.yunxi.one.role.domain.AiRole;
import com.yunxi.one.role.domain.UserRoleConfig;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.yunxi.one.common.util.StringUtils.cleanOrNull;
import static com.yunxi.one.common.util.StringUtils.safe;

@Component
public class PromptBuilder {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final PromptTemplateRenderer promptRenderer;
    private final EnvironmentContextService environmentContextService;
    private final AdminPlatformConfigService platformConfigService;
    private final StickerService stickerService;
    private final AuthProperties authProperties;
    private final int maxPromptCharsDefault;

    public PromptBuilder(PromptTemplateRenderer promptRenderer,
                         EnvironmentContextService environmentContextService,
                         AdminPlatformConfigService platformConfigService,
                         StickerService stickerService,
                         AuthProperties authProperties) {
        this.promptRenderer = promptRenderer;
        this.environmentContextService = environmentContextService;
        this.platformConfigService = platformConfigService;
        this.stickerService = stickerService;
        this.authProperties = authProperties;
        this.maxPromptCharsDefault = authProperties.getAiModel().getMaxPromptChars();
    }

    public PromptBundle build(AiRole role, UserAccount user, List<MemoryHit> memories,
                               List<ConversationTurn> recentTurns, String userContent,
                               String imageUrl, String audioDataUrl, String videoDataUrl,
                               String quotedImageUrl) {
        return build(role, user, memories, recentTurns, userContent,
                imageUrl, audioDataUrl, videoDataUrl, quotedImageUrl, null);
    }

    public PromptBundle build(AiRole role, UserAccount user, List<MemoryHit> memories,
                               List<ConversationTurn> recentTurns, String userContent,
                               String imageUrl, String audioDataUrl, String videoDataUrl,
                               String quotedImageUrl, UserRoleConfig userCustomConfig) {
        // Apply user custom config if present; restore after build
        String originalPrompt = role.getSystemPrompt();
        String originalConfig = role.getCharacterConfig();
        if (userCustomConfig != null) {
            if (userCustomConfig.getCustomSystemPrompt() != null
                    && !userCustomConfig.getCustomSystemPrompt().isBlank()) {
                role.setSystemPrompt(userCustomConfig.getCustomSystemPrompt());
            }
            if (userCustomConfig.getCustomCharacterConfig() != null
                    && !userCustomConfig.getCustomCharacterConfig().isBlank()) {
                role.setCharacterConfig(userCustomConfig.getCustomCharacterConfig());
            }
        }
        try {
            return buildInternal(role, user, memories, recentTurns, userContent,
                    imageUrl, audioDataUrl, videoDataUrl, quotedImageUrl);
        } finally {
            role.setSystemPrompt(originalPrompt);
            role.setCharacterConfig(originalConfig);
        }
    }

    private PromptBundle buildInternal(AiRole role, UserAccount user, List<MemoryHit> memories,
                               List<ConversationTurn> recentTurns, String userContent,
                               String imageUrl, String audioDataUrl, String videoDataUrl,
                               String quotedImageUrl) {
        String environmentContext = environmentContextService.currentContext();
        List<MemoryHit> trimmedMemories = new ArrayList<>(memories);
        List<ConversationTurn> trimmedTurns = new ArrayList<>(recentTurns);
        int maxPromptChars = platformConfigService.getIntConfig("chat", "maxPromptChars", maxPromptCharsDefault);
        String systemPrompt = buildSystemPrompt(role, user, trimmedMemories, environmentContext, userContent, trimmedTurns);

        while (roughChars(systemPrompt, userContent, trimmedTurns) > maxPromptChars
                && (!trimmedTurns.isEmpty() || !trimmedMemories.isEmpty())) {
            if (!trimmedTurns.isEmpty()) {
                trimmedTurns.remove(0);
            } else {
                trimmedMemories.sort(Comparator.comparingDouble(MemoryHit::getScore));
                trimmedMemories.remove(0);
            }
            systemPrompt = buildSystemPrompt(role, user, trimmedMemories, environmentContext, userContent, trimmedTurns);
        }

        List<ModelMessage> messages = new ArrayList<>();
        messages.add(new ModelMessage(ModelRole.SYSTEM.getValue(), systemPrompt));

        List<String[]> conversationMessages = promptRenderer.renderConversationMessages(trimmedTurns);
        for (String[] conv : conversationMessages) {
            messages.add(new ModelMessage(conv[0], conv[1]));
        }

        messages.add(buildUserMessage(userContent, imageUrl, audioDataUrl, videoDataUrl, quotedImageUrl));

        ChatModelRequest request = new ChatModelRequest();
        request.setModel(resolveModelName(role.getModelName()));
        request.setTemperature(clampTemperature(role.getTemperature()));
        request.setTopP(clampTopP(role.getTopP()));
        request.setMaxTokens(null);
        request.setMaxCompletionTokens(Math.min(role.getMaxTokens() == null ? 100 : role.getMaxTokens(), 300));
        request.setMessages(messages);
        request.setStream(false);
        request.setThinking(Map.of("type", "disabled"));
        return new PromptBundle(systemPrompt, request);
    }

    private String applyGlobalTemplate(String systemPrompt, AiRole role, String userContent) {
        String globalTemplate = platformConfigService.findConfigValue("chat", "globalPromptTemplate")
                .filter(v -> !v.isBlank()).orElse(null);
        if (globalTemplate == null) {
            return systemPrompt;
        }
        String characterConfig = role == null ? "未配置" : safe(role.getCharacterConfig(), "未填写");
        String tone = extractSpeakingStyle(characterConfig);
        String resolved = globalTemplate
                .replace("{role_name}", role == null ? "未配置" : safe(role.getName(), "未填写"))
                .replace("{tone}", tone != null ? tone : "自然、温柔、体贴")
                .replace("{content}", "请参考本轮 user 消息");
        return resolved + "\n\n" + systemPrompt;
    }

    private String buildSystemPrompt(AiRole role, UserAccount user, List<MemoryHit> memories,
                                     String environmentContext, String userContent,
                                     List<ConversationTurn> recentTurns) {
        String prompt = promptRenderer.renderSystemPromptWithoutContext(role, user, memories, environmentContext);
        prompt = applyGlobalTemplate(prompt, role, userContent);
        prompt = applyYouthMode(prompt, user);
        return applyStickerInstructions(prompt, user, recentTurns);
    }

    private String applyYouthMode(String systemPrompt, UserAccount user) {
        if (user == null || !user.isYouthMode()) {
            return systemPrompt;
        }
        return systemPrompt + "\n\n【青少年模式已开启】\n"
                + "请注意以下要求：\n"
                + "1. 回复内容必须健康、积极、适合青少年\n"
                + "2. 不涉及恋爱、暧昧、暴力、恐怖等话题\n"
                + "3. 如用户提到敏感话题，温和引导转移\n"
                + "4. 语言风格保持友善、鼓励、正面";
    }

    private String applyStickerInstructions(String systemPrompt, UserAccount user,
                                             List<ConversationTurn> recentTurns) {
        if (!user.isStickerEnabled()) {
            return systemPrompt;
        }
        String instructions = stickerService.getStickerInstructions(user.getId(), recentTurns);
        if (instructions.isEmpty()) {
            return systemPrompt;
        }
        return systemPrompt + instructions;
    }

    private ModelMessage buildUserMessage(String userContent, String imageUrl,
                                           String audioDataUrl, String videoDataUrl,
                                           String quotedImageUrl) {
        boolean hasMedia = (imageUrl != null && !imageUrl.isBlank())
                || (audioDataUrl != null && !audioDataUrl.isBlank())
                || (videoDataUrl != null && !videoDataUrl.isBlank())
                || (quotedImageUrl != null && !quotedImageUrl.isBlank());
        if (!hasMedia) {
            return new ModelMessage(ModelRole.USER.getValue(), userContent);
        }
        List<Map<String, Object>> content = new ArrayList<>();
        if (quotedImageUrl != null && !quotedImageUrl.isBlank()) {
            Map<String, Object> imagePart = new LinkedHashMap<>();
            imagePart.put("type", "image_url");
            imagePart.put("image_url", Map.of("url", quotedImageUrl));
            content.add(imagePart);
        }
        if (imageUrl != null && !imageUrl.isBlank()) {
            Map<String, Object> imagePart = new LinkedHashMap<>();
            imagePart.put("type", "image_url");
            imagePart.put("image_url", Map.of("url", imageUrl));
            content.add(imagePart);
        }
        if (audioDataUrl != null && !audioDataUrl.isBlank()) {
            Map<String, Object> audioPart = new LinkedHashMap<>();
            audioPart.put("type", "input_audio");
            audioPart.put("input_audio", Map.of("data", audioDataUrl));
            content.add(audioPart);
        }
        if (videoDataUrl != null && !videoDataUrl.isBlank()) {
            Map<String, Object> videoPart = new LinkedHashMap<>();
            videoPart.put("type", "video_url");
            videoPart.put("video_url", Map.of("url", videoDataUrl));
            content.add(videoPart);
        }
        Map<String, Object> textPart = new LinkedHashMap<>();
        textPart.put("type", "text");
        textPart.put("text", userContent);
        content.add(textPart);
        return new ModelMessage(ModelRole.USER.getValue(), content);
    }

    public String resolveModelName(String roleModelName) {
        String modelName = cleanOrNull(roleModelName);
        return modelName == null ? authProperties.getAiModel().getDefaultModel() : modelName;
    }

    private int roughChars(String systemPrompt, String userContent, List<ConversationTurn> turns) {
        int turnChars = 0;
        if (turns != null) {
            for (ConversationTurn turn : turns) {
                turnChars += safeLength(turn.getUser()) + safeLength(turn.getAssistant());
            }
        }
        return safeLength(systemPrompt) + safeLength(userContent) + turnChars;
    }

    private String extractSpeakingStyle(String characterConfig) {
        if (characterConfig == null || characterConfig.isBlank() || "未配置".equals(characterConfig)) {
            return null;
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> config = JSON.readValue(characterConfig, Map.class);
            Object style = config.containsKey("speakingStyle")
                    ? config.get("speakingStyle") : config.get("speaking_style");
            return style != null && !style.toString().isBlank() ? style.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private BigDecimal clampTemperature(BigDecimal temperature) {
        if (temperature == null) return new BigDecimal("0.85");
        if (temperature.compareTo(BigDecimal.ZERO) < 0) return BigDecimal.ZERO;
        if (temperature.compareTo(new BigDecimal("1.5")) > 0) return new BigDecimal("1.5");
        return temperature;
    }

    private BigDecimal clampTopP(BigDecimal topP) {
        if (topP == null) return new BigDecimal("0.90");
        if (topP.compareTo(BigDecimal.ZERO) < 0) return BigDecimal.ZERO;
        if (topP.compareTo(BigDecimal.ONE) > 0) return BigDecimal.ONE;
        return topP;
    }

    private int safeLength(String value) {
        return value == null ? 0 : value.length();
    }

    public record PromptBundle(String systemPrompt, ChatModelRequest request) {
    }
}
