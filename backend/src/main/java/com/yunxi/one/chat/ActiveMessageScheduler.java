package com.yunxi.one.chat;

import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.auth.AuthStore;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.dto.QuotaView;
import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.admin.audit.ContentAuditService;
import com.yunxi.one.bind.BindStore;
import com.yunxi.one.chat.ChatAsyncService.ChatAsyncPayload;
import com.yunxi.one.chat.dto.ConversationTurn;
import com.yunxi.one.model.ActiveModelService;
import com.yunxi.one.model.ModelConfig;
import com.yunxi.one.model.ModelRole;
import com.yunxi.one.model.OpenAiCompatibleModelClient;
import com.yunxi.one.model.dto.ChatModelRequest;
import com.yunxi.one.model.dto.ChatModelResponse;
import com.yunxi.one.model.dto.ModelMessage;
import com.yunxi.one.quota.QuotaService;
import com.yunxi.one.role.RoleStore;
import com.yunxi.one.role.RoleService;
import com.yunxi.one.role.domain.AiRole;
import com.yunxi.one.wechat.ilink.WechatILinkClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static com.yunxi.one.common.util.StringUtils.*;

@Service
public class ActiveMessageScheduler {

    private static final Logger log = LoggerFactory.getLogger(ActiveMessageScheduler.class);
    private static final String CONFIG_GROUP = "activeMessage";
    private static final String SCAN_LOCK_KEY = "active-message:scan:lock";

    private final AuthProperties.ActiveMessage activeMessageProperties;
    private final AuthProperties.AiModel aiModelProperties;
    private final BindStore bindStore;
    private final RoleService roleService;
    private final RoleStore roleStore;
    private final AuthStore authStore;
    private final QuotaService quotaService;
    private final ConversationContextService contextService;
    private final PromptTemplateRenderer promptRenderer;
    private final EnvironmentContextService environmentContextService;
    private final AdminPlatformConfigService platformConfigService;
    private final OpenAiCompatibleModelClient modelClient;
    private final WechatILinkClient wechatILinkClient;
    private final ChatAsyncService chatAsyncService;
    private final StringRedisTemplate redisTemplate;
    private final ActiveModelService activeModelService;
    private final ContentAuditService contentAuditService;
    private final ReplyFormatter replyFormatter;
    private final StickerService stickerService;

    public ActiveMessageScheduler(AuthProperties authProperties, BindStore bindStore, RoleService roleService,
                                  RoleStore roleStore, AuthStore authStore, QuotaService quotaService,
                                  ConversationContextService contextService, PromptTemplateRenderer promptRenderer,
                                  EnvironmentContextService environmentContextService,
                                  AdminPlatformConfigService platformConfigService,
                                  OpenAiCompatibleModelClient modelClient, WechatILinkClient wechatILinkClient,
                                  ChatAsyncService chatAsyncService, StringRedisTemplate redisTemplate,
                                  ActiveModelService activeModelService, ContentAuditService contentAuditService,
                                  ReplyFormatter replyFormatter, StickerService stickerService) {
        this.activeMessageProperties = authProperties.getActiveMessage();
        this.aiModelProperties = authProperties.getAiModel();
        this.bindStore = bindStore;
        this.roleService = roleService;
        this.roleStore = roleStore;
        this.authStore = authStore;
        this.quotaService = quotaService;
        this.contextService = contextService;
        this.promptRenderer = promptRenderer;
        this.environmentContextService = environmentContextService;
        this.platformConfigService = platformConfigService;
        this.modelClient = modelClient;
        this.wechatILinkClient = wechatILinkClient;
        this.chatAsyncService = chatAsyncService;
        this.redisTemplate = redisTemplate;
        this.activeModelService = activeModelService;
        this.contentAuditService = contentAuditService;
        this.replyFormatter = replyFormatter;
        this.stickerService = stickerService;
    }

    @Scheduled(fixedDelayString = "${app.active-message.scan-interval-seconds:60}000")
    public void scanAndSendActiveMessages() {
        if (!isSchedulerEnabled() || !acquireScanLock()) {
            return;
        }
        List<BindStore.WechatILinkAccount> accounts = bindStore.listActiveWechatILinkAccounts();
        for (BindStore.WechatILinkAccount account : accounts) {
            trySendActiveMessage(account);
        }
    }

    private void trySendActiveMessage(BindStore.WechatILinkAccount account) {
        if (account == null || cleanOrNull(account.botToken()) == null || cleanOrNull(account.ilinkUserId()) == null) {
            return;
        }
        if (!roleService.isActiveMessageEnabled(account.roleId(), account.userId())) {
            return;
        }
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime lastUserMessageAt = contextService.findLastUserMessageAt(account.userId(), account.roleId())
                .orElse(account.boundAt());
        if (lastUserMessageAt == null || !isInactiveLongEnough(lastUserMessageAt, now)) {
            return;
        }
        OffsetDateTime lastProactiveMessageAt = contextService
                .findLastProactiveMessageAt(account.userId(), account.roleId()).orElse(null);
        if (lastProactiveMessageAt != null && !isCooldownPassed(lastProactiveMessageAt, now, account.userId(), account.roleId())) {
            return;
        }
        QuotaView quota = quotaService.getUserQuota(account.userId());
        if (quota.getRemainingQuota() <= 0) {
            return;
        }
        AiRole role = roleStore.findById(account.roleId()).orElse(null);
        if (role == null || !role.isEnabled()) {
            return;
        }
        UserAccount user = authStore.findUserById(account.userId()).orElse(null);
        List<ConversationTurn> recentTurns = contextService.listRecentTurns(account.userId(), account.roleId());
        String instruction = activeMessageInstruction(lastUserMessageAt);
        ChatModelRequest request = buildActiveMessageRequest(role, user, recentTurns, instruction);
        ChatModelResponse response;
        try {
            ModelConfig config = activeModelService.currentModel();
            if (config != null) {
                request.setModel(config.modelKey());
                response = modelClient.chat(request, config.baseUrl(), config.apiKey());
            } else {
                response = modelClient.chat(request);
            }
        } catch (Exception exception) {
            log.warn("Active message model failed userId={}, roleId={}: {}", account.userId(), account.roleId(),
                    exception.getMessage());
            return;
        }
        String reply = replyFormatter.cleanReply(response == null ? null : response.firstContent());
        if (contentAuditService.auditAiResponse(reply, account.userId(), account.ilinkUserId()).isBlock()) {
            log.warn("Active message blocked by content audit userId={}, roleId={}", account.userId(), account.roleId());
            return;
        }
        sendActiveMessageBubbles(account.botToken(), account.ilinkUserId(), reply, account.userId());
        contextService.appendTurn(account.userId(), account.roleId(), "（用户长时间未发送消息，角色主动关心）", reply);
        contextService.recordProactiveMessage(account.userId(), account.roleId(), now);
        ChatModelResponse.Usage usage = response.getUsage();
        String messageId = "active_" + UUID.randomUUID().toString().replace("-", "");
        chatAsyncService.afterConversation(new ChatAsyncPayload(messageId, account.userId(), account.roleId(),
                account.ilinkUserId(), instruction, reply, request.getModel(),
                usageValue(usage == null ? null : usage.getPromptTokens(), estimateTokens(instruction)),
                usageValue(usage == null ? null : usage.getCompletionTokens(), estimateTokens(reply)),
                usageValue(usage == null ? null : usage.getTotalTokens(),
                        estimateTokens(instruction) + estimateTokens(reply))));
        log.info("Sent active WeChat message userId={}, roleId={}", account.userId(), account.roleId());
    }

    private boolean isInactiveLongEnough(OffsetDateTime lastUserMessageAt, OffsetDateTime now) {
        long minutes = Duration.between(lastUserMessageAt, now).toMinutes();
        return minutes >= Math.max(1, inactivityMinutes());
    }

    private boolean isCooldownPassed(OffsetDateTime lastProactiveMessageAt, OffsetDateTime now, long userId, long roleId) {
        long minutes = Duration.between(lastProactiveMessageAt, now).toMinutes();
        int randomCooldown = randomCooldownMinutes(userId, roleId, lastProactiveMessageAt);
        return minutes >= Math.max(1, randomCooldown);
    }

    private int randomCooldownMinutes(long userId, long roleId, OffsetDateTime seedTime) {
        int min = cooldownMinutesMin();
        int max = cooldownMinutesMax();
        if (min >= max) return min;
        long seed = userId * 31 + roleId * 17 + (seedTime == null ? 0 : seedTime.toEpochSecond());
        return min + (int) ((Math.abs(seed) % (long) (max - min + 1)));
    }

    private int cooldownMinutesMin() {
        return platformConfigService.getIntConfig(CONFIG_GROUP, "cooldownMinutesMin",
                activeMessageProperties.getCooldownMinutesMin());
    }

    private int cooldownMinutesMax() {
        return platformConfigService.getIntConfig(CONFIG_GROUP, "cooldownMinutesMax",
                activeMessageProperties.getCooldownMinutesMax());
    }

    private ChatModelRequest buildActiveMessageRequest(AiRole role, UserAccount user,
                                                       List<ConversationTurn> recentTurns, String instruction) {
        String systemPrompt = promptRenderer.renderSystemPrompt(role, user, List.of(), recentTurns,
                environmentContextService.currentContext());
        if (user != null && user.isStickerEnabled()) {
            String stickerInstructions = stickerService.getStickerInstructions(user.getId());
            if (!stickerInstructions.isEmpty()) {
                systemPrompt += stickerInstructions;
            }
        }
        ChatModelRequest request = new ChatModelRequest();
        request.setModel(resolveModelName(role.getModelName()));
        request.setTemperature(role.getTemperature());
        request.setTopP(role.getTopP());
        request.setMaxTokens(null);
        request.setMaxCompletionTokens(Math.min(role.getMaxTokens() == null ? 500 : role.getMaxTokens(), 500));
        request.setMessages(List.of(
                new ModelMessage(ModelRole.SYSTEM.getValue(), systemPrompt),
                new ModelMessage(ModelRole.USER.getValue(), instruction)
        ));
        request.setStream(false);
        request.setThinking(java.util.Map.of("type", "disabled"));
        return request;
    }

    private String activeMessageInstruction(OffsetDateTime lastUserMessageAt) {
        long inactiveMinutes = Math.max(1, Duration.between(lastUserMessageAt, OffsetDateTime.now()).toMinutes());
        return """
                用户已经有一段时间没有主动发消息了，请你作为当前角色主动发一条自然的微信消息。
                要求：
                1. 不要说"系统检测到""触发主动消息"等后台措辞。
                2. 结合当前时间、近期上下文，像真人一样自然关心或开启轻松话题。不要提及天气。
                3. 如果近期没有上下文，就发一条温和、不打扰、能让用户容易回复的话。
                4. 只输出要发送给用户的内容，1到3句话，不要列表。

                用户已未主动发消息约 %d 分钟。
                """.formatted(inactiveMinutes);
    }

    private void sendActiveMessageBubbles(String botToken, String openid, String reply, Long userId) {
        List<StickerService.ReplySegment> segments = stickerService.parseSegments(reply);
        if (segments.isEmpty()) return;
        for (int i = 0; i < segments.size(); i++) {
            StickerService.ReplySegment seg = segments.get(i);
            if (seg.type() == StickerService.ReplySegment.Type.STICKER) {
                stickerService.sendStickerQuietly(botToken, openid, seg.stickerName(), null, userId);
            } else {
                List<String> bubbles = replyFormatter.splitBubbles(seg.text());
                for (int j = 0; j < bubbles.size(); j++) {
                    wechatILinkClient.sendTextMessage(botToken, openid, bubbles.get(j));
                    if (j < bubbles.size() - 1) sleepBetween();
                }
            }
            if (i < segments.size() - 1) sleepBetween();
        }
    }

    private void sleepBetween() {
        try {
            Thread.sleep(1500L + (long) (Math.random() * 2000L));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private int usageValue(Integer actual, int fallback) {
        return actual == null ? fallback : actual;
    }

    private String resolveModelName(String roleModelName) {
        String modelName = cleanOrNull(roleModelName);
        return modelName == null ? aiModelProperties.getDefaultModel() : modelName;
    }

    private boolean isSchedulerEnabled() {
        return platformConfigService.getBooleanConfig(CONFIG_GROUP, "enabled", activeMessageProperties.isEnabled());
    }

    private int inactivityMinutes() {
        return platformConfigService.getIntConfig(CONFIG_GROUP, "inactivityMinutes",
                activeMessageProperties.getInactivityMinutes());
    }

    private boolean acquireScanLock() {
        try {
            Boolean locked = redisTemplate.opsForValue()
                    .setIfAbsent(SCAN_LOCK_KEY, "1", Duration.ofSeconds(scanLockSeconds()));
            return Boolean.TRUE.equals(locked);
        } catch (RuntimeException exception) {
            log.debug("Active message Redis lock unavailable, fallback to local scan: {}", exception.getMessage());
            return true;
        }
    }

    private long scanLockSeconds() {
        return Math.max(5, activeMessageProperties.getScanIntervalSeconds() - 1L);
    }
}
