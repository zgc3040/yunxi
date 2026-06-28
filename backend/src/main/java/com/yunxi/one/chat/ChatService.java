package com.yunxi.one.chat;

import com.yunxi.one.auth.AuthStore;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.dto.QuotaView;
import com.yunxi.one.bind.BindStore;
import com.yunxi.one.chat.ChatAsyncService.ChatAsyncPayload;
import com.yunxi.one.chat.PromptBuilder.PromptBundle;
import com.yunxi.one.chat.dto.ConversationTurn;
import com.yunxi.one.chat.dto.MemoryHit;
import com.yunxi.one.chat.dto.WechatChatMessage;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.model.ActiveModelService;
import com.yunxi.one.model.ModelConfig;
import com.yunxi.one.model.OpenAiCompatibleModelClient;
import com.yunxi.one.model.dto.ChatModelResponse;
import com.yunxi.one.admin.log.SystemErrorLogService;
import com.yunxi.one.admin.audit.ContentAuditService;
import com.yunxi.one.quota.QuotaService;
import com.yunxi.one.quota.MembershipService;
import com.yunxi.one.role.RoleStore;
import com.yunxi.one.role.UserRoleConfigRepository;
import com.yunxi.one.role.domain.AiRole;
import com.yunxi.one.role.domain.UserRoleConfig;
import com.yunxi.one.platform.MailService;
import com.yunxi.one.wechat.ilink.WechatILinkClient;
import com.yunxi.one.wechat.ilink.WechatILinkTypingHandle;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static com.yunxi.one.common.util.StringUtils.*;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final int IMAGE_MERGE_DELAY_SECONDS = 4;

    private final Map<Long, PendingImageTask> pendingImages = new ConcurrentHashMap<>();
    private final ScheduledExecutorService imageMergeScheduler = Executors.newScheduledThreadPool(2);

    private final BindStore bindStore;
    private final RoleStore roleStore;
    private final AuthStore authStore;
    private final QuotaService quotaService;
    private final ConversationContextService contextService;
    private final MemoryRepository memoryRepository;
    private final PromptBuilder promptBuilder;
    private final ReplyFormatter replyFormatter;
    private final OpenAiCompatibleModelClient modelClient;
    private final WechatILinkClient wechatILinkClient;
    private final ChatAsyncService chatAsyncService;
    private final MediaDownloader mediaDownloader;
    private final ActiveModelService activeModelService;
    private final ChatModelRouter modelRouter;
    private final MessageHelper messageHelper;
    private final SystemErrorLogService errorLogService;
    private final ContentAuditService contentAuditService;
    private final StickerService stickerService;
    private final MembershipService membershipService;
    private final UserRoleConfigRepository userRoleConfigRepository;
    private final MailService mailService;

    public ChatService(BindStore bindStore, RoleStore roleStore, AuthStore authStore,
                       QuotaService quotaService, ConversationContextService contextService,
                       MemoryRepository memoryRepository, PromptBuilder promptBuilder,
                       ReplyFormatter replyFormatter,
                       OpenAiCompatibleModelClient modelClient, WechatILinkClient wechatILinkClient,
                       ChatAsyncService chatAsyncService, MediaDownloader mediaDownloader,
                       ActiveModelService activeModelService, ChatModelRouter modelRouter,
                       MessageHelper messageHelper,
                       SystemErrorLogService errorLogService, ContentAuditService contentAuditService,
                       StickerService stickerService,
                       MembershipService membershipService,
                       UserRoleConfigRepository userRoleConfigRepository,
                       MailService mailService) {
        this.bindStore = bindStore;
        this.roleStore = roleStore;
        this.authStore = authStore;
        this.quotaService = quotaService;
        this.contextService = contextService;
        this.memoryRepository = memoryRepository;
        this.promptBuilder = promptBuilder;
        this.replyFormatter = replyFormatter;
        this.modelClient = modelClient;
        this.wechatILinkClient = wechatILinkClient;
        this.chatAsyncService = chatAsyncService;
        this.mediaDownloader = mediaDownloader;
        this.activeModelService = activeModelService;
        this.modelRouter = modelRouter;
        this.messageHelper = messageHelper;
        this.errorLogService = errorLogService;
        this.contentAuditService = contentAuditService;
        this.stickerService = stickerService;
        this.membershipService = membershipService;
        this.userRoleConfigRepository = userRoleConfigRepository;
        this.mailService = mailService;
    }

    // ─── Public Entry Point ─────────────────────────────────────────────

    public void handleWechatTextMessage(WechatChatMessage message) {
        validateMessage(message);
        log.info("Handle WeChat text message account={}, msgId={}, openid={}",
                message.getAccountId(), message.getMessageId(), message.getOpenid());

        BindStore.WechatILinkAccount account = bindStore.findWechatILinkAccount(message.getAccountId())
                .orElseThrow(() -> new BusinessException(40420, "微信 iLink 账号未绑定"));
        Long userId = account.userId();
        Long roleId = account.roleId();

        // Merge: a text message arrived while a pure-image message is pending
        if (message.getType() == ChatMessageType.TEXT) {
            PendingImageTask pending = pendingImages.remove(userId);
            if (pending != null) {
                pending.cancel();
                handleMergedImageText(pending, message, account, userId, roleId);
                return;
            }
        }

        if (!preflightChecks(account, userId, message)) return;

        AiRole role = roleStore.findById(roleId)
                .orElseThrow(() -> new BusinessException(40401, "角色未找到"));
        UserAccount user = authStore.findUserById(userId).orElse(null);
        String userContent = buildUserContent(message);

        // Pure-image message: delay to wait for a follow-up text
        if (message.getType() == ChatMessageType.IMAGE
                && (message.getContent() == null || message.getContent().isBlank())) {
            contextService.recordUserMessage(userId, roleId, OffsetDateTime.now());
            scheduleImageProcessing(account, message, userId, roleId, role, user, userContent);
            return;
        }

        contextService.recordUserMessage(userId, roleId, OffsetDateTime.now());

        processAndReply(account, message, userId, roleId, role, user, userContent);
    }

    // ─── Preflight Checks ───────────────────────────────────────────────

    private boolean preflightChecks(BindStore.WechatILinkAccount account, Long userId,
                                     WechatChatMessage message) {
        if (isUserBanned(userId)) {
            messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                    "bannedMessage", "账号已封禁，请联系客服");
            return false;
        }
        if (!isSupportedType(message)) {
            messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                    "unsupportedMediaMessage", "暂时不支持这种消息类型哦~");
            return false;
        }
        if (hasMissingMediaParams(account, message)) return false;
        if (isQuotaExhausted(account, userId, message)) return false;
        if (!isFeatureAllowed(account, userId, message)) return false;
        if (!auditTextContent(account, userId, message)) return false;
        return true;
    }

    private boolean isSupportedType(WechatChatMessage message) {
        return message.getType() == ChatMessageType.TEXT
                || message.getType() == ChatMessageType.IMAGE
                || message.getType() == ChatMessageType.VOICE
                || message.getType() == ChatMessageType.VIDEO;
    }

    private boolean hasMissingMediaParams(BindStore.WechatILinkAccount account,
                                           WechatChatMessage message) {
        if (message.getType() == ChatMessageType.IMAGE
                && (message.getImageEncryptQueryParam() == null || message.getImageEncryptQueryParam().isBlank())) {
            errorLogService.logError("ai", "ImageParamMissing",
                    "ImageParamMissing, msgId=" + message.getMessageId(), null, null);
            messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                    "imageErrorMessage", "图片识别出错了，平台正在加急抢修中~");
            return true;
        }
        if (message.getType() == ChatMessageType.VOICE
                && (message.getVoiceEncryptQueryParam() == null || message.getVoiceEncryptQueryParam().isBlank())) {
            errorLogService.logError("ai", "VoiceParamMissing",
                    "VoiceParamMissing, msgId=" + message.getMessageId(), null, null);
            messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                    "voiceErrorMessage", "语音识别出错了，平台正在加急抢修中~");
            return true;
        }
        if (message.getType() == ChatMessageType.VIDEO
                && (message.getVideoEncryptQueryParam() == null || message.getVideoEncryptQueryParam().isBlank())) {
            errorLogService.logError("ai", "VideoParamMissing",
                    "VideoParamMissing, msgId=" + message.getMessageId(), null, null);
            messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                    "videoErrorMessage", "视频识别出错了，平台正在加急抢修中~");
            return true;
        }
        return false;
    }

    private boolean isQuotaExhausted(BindStore.WechatILinkAccount account, Long userId,
                                      WechatChatMessage message) {
        QuotaView quota = quotaService.getUserQuota(userId);
        if (quota.getRemainingQuota() <= 0) {
            messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                    "insufficientQuotaMessage",
                    "额度已耗尽，请前往平台充值或订阅后再继续聊天。");
            return true;
        }
        return false;
    }

    private boolean isFeatureAllowed(BindStore.WechatILinkAccount account, Long userId,
                                      WechatChatMessage message) {
        String feature = switch (message.getType()) {
            case IMAGE -> "image";
            case VOICE -> "voice";
            case VIDEO -> "video";
            default -> null;
        };
        if (feature != null && !quotaService.isFeatureAllowed(userId, feature)) {
            messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                    feature + "UpgradeMessage", feature + "功能需要升级会员套餐才能使用哦~");
            return false;
        }
        return true;
    }

    private boolean auditTextContent(BindStore.WechatILinkAccount account, Long userId,
                                      WechatChatMessage message) {
        if (message.getType() != ChatMessageType.TEXT || message.getContent() == null) return true;
        ContentAuditService.AuditResult auditResult = contentAuditService.auditText(
                message.getContent(), userId, message.getOpenid(), "text");
        String botToken = account != null ? account.botToken() : "";
        if (auditResult.isBlock()) {
            boolean autoBlocked = contentAuditService.checkAndAutoBlock(userId);
            String blockMsg = autoBlocked
                    ? "您的消息包含违规内容，账号已被封禁。"
                    : "⚠️ 您的消息包含违规内容，已被系统拦截。\n\n请注意：多次违规可能导致账号被封禁。";
            wechatILinkClient.sendTextMessage(botToken, message.getOpenid(),
                    blockMsg, message.getContextToken());
            return false;
        }
        if (auditResult.isWarn()) {
            wechatILinkClient.sendTextMessage(botToken, message.getOpenid(),
                    "⚠️ 您的消息可能包含不当内容，请注意言辞。\n\n多次违规可能导致消息被拦截或账号被封禁。",
                    message.getContextToken());
        }
        return true;
    }

    // ─── Core Processing ────────────────────────────────────────────────

    private void processAndReply(BindStore.WechatILinkAccount account, WechatChatMessage message,
                                  Long userId, Long roleId, AiRole role, UserAccount user,
                                  String userContent) {
        PromptBundle promptBundle = null;
        ChatModelResponse modelResponse = null;
        boolean modelSucceeded = false;
        String reply;
        boolean hasVideo = false;

        try (WechatILinkTypingHandle ignored = wechatILinkClient.startTypingSession(
                account.botToken(), message.getOpenid(), message.getContextToken())) {
            try {
                // Embed & memory recall
                List<Double> queryEmbedding = embedForRecall(userId, roleId, message.getMessageId(), userContent);
                int memoryLimit = membershipService.getMemoryRecallLimit(userId);
                List<MemoryHit> memories = memoryRepository.recall(userId, roleId, queryEmbedding, memoryLimit);
                List<ConversationTurn> recentTurns = contextService.listRecentTurns(userId, roleId);

                // Download media & process voice
                MediaDownloader.MediaData media = mediaDownloader.downloadMedia(account, message, userId, contentAuditService);
                if (media == null) return; // download failed, error already sent
                hasVideo = media.hasVideo();
                String imageDataUrl = media.imageDataUrl();
                String videoDataUrl = media.videoDataUrl();

                // Download quoted image if present
                String quotedImageUrl = mediaDownloader.downloadQuotedImage(account, message);

                if (message.getType() == ChatMessageType.VOICE) {
                    userContent = mediaDownloader.processVoiceTranscription(account, message, userId);
                    if (userContent == null) return;
                }

                // Build prompt & call model
                UserRoleConfig userCustomConfig = userRoleConfigRepository
                        .findByUserIdAndRoleId(userId, roleId).orElse(null);
                promptBundle = promptBuilder.build(role, user, memories, recentTurns,
                        userContent, imageDataUrl, null, videoDataUrl, quotedImageUrl, userCustomConfig);
                modelResponse = modelRouter.call(promptBundle.request(), videoDataUrl, userId,
                        message.getMessageId());
                String modelContent = modelResponse == null ? null : modelResponse.firstContent();
                modelSucceeded = ConversationBillingPolicy.shouldCharge(modelResponse);
                reply = replyFormatter.cleanReply(modelContent);

                // AI response audit
                ContentAuditService.AuditResult aiAudit = contentAuditService.auditAiResponse(
                        reply, userId, message.getOpenid());
                if (aiAudit.isBlock()) {
                    log.warn("AI response blocked by content audit userId={}, msgId={}",
                            userId, message.getMessageId());
                    reply = modelClient.friendlyFallback();
                }
            } catch (Exception exception) {
                log.warn("AI model failed userId={}, roleId={}, msgId={}: {}", userId, roleId,
                        message.getMessageId(), exception.getMessage());
                errorLogService.logError("ai", "ModelCallFailed",
                        "AI模型调用失败, userId=" + userId + ", msgId=" + message.getMessageId()
                                + ": " + exception.getMessage(), null, null);
                // 丰富告警内容
                var pool = activeModelService.pool();
                StringBuilder poolStatus = new StringBuilder();
                for (var m : pool) {
                    poolStatus.append("  - ").append(m.modelKey()).append(": ❌ 故障\n");
                }
                mailService.sendAiAlert(
                        String.valueOf(userId), String.valueOf(roleId), role.getName(),
                        user != null ? user.getPhone() : null, message.getMessageId(),
                        exception.getMessage(), poolStatus.toString(), 0, pool.size());
                reply = modelClient.friendlyFallback();
            }

            // AI 调用成功且之前有故障 → 发送恢复通知
            if (modelResponse != null) {
                var pool = activeModelService.pool();
                mailService.sendAiRecovery(
                        activeModelService.getActiveModelKey() != null ? activeModelService.getActiveModelKey() : "default",
                        pool.size());
            }

            sendReplyBubbles(account.botToken(), message.getOpenid(), reply, message.getContextToken(), userId);
        } catch (Throwable exception) {
            log.error("Chat processing failed userId={}, roleId={}, msgId={}", userId, roleId,
                    message.getMessageId(), exception);
            errorLogService.logError("ai", "ChatProcessingFailed",
                    "聊天处理异常, userId=" + userId + ", msgId=" + message.getMessageId()
                            + ": " + exception.getMessage(), null, null);
            try {
                sendReplyBubbles(account.botToken(), message.getOpenid(),
                        modelClient.friendlyFallback(), message.getContextToken(), userId);
            } catch (Exception sendEx) {
                log.error("Failed to send fallback reply userId={}, msgId={}", userId,
                        message.getMessageId(), sendEx);
            }
            return;
        }

        // Post-reply: save context & async processing
        saveContextAndNotify(message, userId, roleId, userContent, reply, hasVideo,
                promptBundle, modelResponse, modelSucceeded);
    }

    // ─── Reply Sending ──────────────────────────────────────────────────

    private void sendReplyBubbles(String botToken, String openid, String reply, String contextToken, Long userId) {
        List<StickerService.ReplySegment> segments = stickerService.parseSegments(reply);
        if (segments.isEmpty()) return;
        for (int i = 0; i < segments.size(); i++) {
            StickerService.ReplySegment seg = segments.get(i);
            if (seg.type() == StickerService.ReplySegment.Type.STICKER) {
                stickerService.sendStickerQuietly(botToken, openid, seg.stickerName(), contextToken, userId);
            } else {
                List<String> bubbles = replyFormatter.splitBubbles(seg.text());
                for (int j = 0; j < bubbles.size(); j++) {
                    wechatILinkClient.sendTextMessage(botToken, openid, bubbles.get(j), contextToken);
                    if (j < bubbles.size() - 1) pauseBetweenBubbles();
                }
            }
            if (i < segments.size() - 1) pauseBetweenBubbles();
        }
    }

    private void pauseBetweenBubbles() {
        try {
            long delay = 1500L + (long) (Math.random() * 2000L);
            Thread.sleep(delay);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    // ─── Post-Reply ─────────────────────────────────────────────────────

    private void saveContextAndNotify(WechatChatMessage message, Long userId, Long roleId,
                                       String userContent, String reply, boolean hasVideo,
                                       PromptBundle promptBundle, ChatModelResponse modelResponse,
                                       boolean modelSucceeded) {
        String storedContent = userContent;
        if (hasVideo && reply != null) {
            storedContent = userContent + "（视频内容：" + truncate(reply, 200) + "）";
        }
        if (message.getType() == ChatMessageType.IMAGE && reply != null) {
            storedContent = userContent + "（图片内容：" + truncate(reply, 200) + "）";
        }
        contextService.appendTurn(userId, roleId, storedContent, reply);

        if (!modelSucceeded || promptBundle == null) return;
        ChatModelResponse.Usage usage = modelResponse == null ? null : modelResponse.getUsage();
        chatAsyncService.afterConversation(new ChatAsyncPayload(message.getMessageId(), userId, roleId,
                message.getOpenid(), userContent, reply, promptBundle.request().getModel(),
                usageValue(usage == null ? null : usage.getPromptTokens(), estimateTokens(promptBundle.systemPrompt())),
                usageValue(usage == null ? null : usage.getCompletionTokens(), estimateTokens(reply)),
                usageValue(usage == null ? null : usage.getTotalTokens(),
                        estimateTokens(promptBundle.systemPrompt()) + estimateTokens(userContent) + estimateTokens(reply))));
    }

    // ─── Helpers ────────────────────────────────────────────────────────

    private String buildUserContent(WechatChatMessage message) {
        String content = truncate(message.getContent(), 4000);
        if (message.getType() == ChatMessageType.IMAGE) {
            String desc = message.getContent() != null && !message.getContent().isBlank()
                    ? "用户发来一张图片并说：" + message.getContent() : "用户发来一张图片";
            return truncate(desc, 4000);
        }
        if (message.getType() == ChatMessageType.VOICE) {
            return "用户发来一段语音消息，请根据语音内容回复。";
        }
        if (message.getType() == ChatMessageType.VIDEO) {
            String desc = message.getContent() != null && !message.getContent().isBlank()
                    ? "用户发来一个视频并说：" + message.getContent()
                    : "用户发来一个视频，请根据视频内容回复。";
            return truncate(desc, 4000);
        }
        String quoted = message.getQuotedContent();
        boolean isImageQuote = message.getQuotedImageAeskey() != null
                && !message.getQuotedImageAeskey().isBlank();
        if (isImageQuote) {
            return "用户引用了一张图片，并说：" + content;
        }
        if (quoted != null && !quoted.isBlank()) {
            return "[引用] " + truncate(quoted, 500) + "\n[消息] " + content;
        }
        return content;
    }

    private void validateMessage(WechatChatMessage message) {
        if (message == null) throw new BusinessException(40060, "微信消息不能为空");
        if (cleanOrNull(message.getAccountId()) == null) throw new BusinessException(40061, "微信账号ID不能为空");
        if (cleanOrNull(message.getOpenid()) == null) throw new BusinessException(40062, "微信openid不能为空");
        if (cleanOrNull(message.getMessageId()) == null) throw new BusinessException(40063, "微信消息ID不能为空");
        if (message.getType() == ChatMessageType.TEXT && cleanOrNull(message.getContent()) == null)
            throw new BusinessException(40064, "微信文本内容不能为空");
    }

    private boolean isUserBanned(Long userId) {
        return authStore.findUserById(userId).map(user -> user.getStatus() == 0).orElse(false);
    }

    private List<Double> embedForRecall(Long userId, Long roleId, String messageId, String userContent) {
        try {
            ModelConfig config = activeModelService.currentModel();
            if (config != null) return modelClient.embed(userContent, config.baseUrl(), config.apiKey());
            return modelClient.embed(userContent);
        } catch (Exception exception) {
            log.warn("Memory embedding failed userId={}, roleId={}, msgId={}: {}", userId, roleId,
                    messageId, exception.getMessage());
            return List.of();
        }
    }

    private int usageValue(Integer actual, int fallback) {
        return actual == null ? fallback : actual;
    }

    // ─── Image Merge Scheduler ──────────────────────────────────────────

    private void scheduleImageProcessing(BindStore.WechatILinkAccount account, WechatChatMessage message,
                                          Long userId, Long roleId, AiRole role, UserAccount user,
                                          String userContent) {
        ScheduledFuture<?> future = imageMergeScheduler.schedule(() -> {
            pendingImages.remove(userId);
            if (isUserBanned(userId)) {
                messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(),
                        message.getContextToken(), "bannedMessage", "账号已封禁，请联系客服");
                return;
            }
            processAndReply(account, message, userId, roleId, role, user, userContent);
        }, IMAGE_MERGE_DELAY_SECONDS, TimeUnit.SECONDS);
        pendingImages.put(userId, new PendingImageTask(message, account, userId, roleId, role, user, future));
    }

    private void handleMergedImageText(PendingImageTask pending, WechatChatMessage textMessage,
                                        BindStore.WechatILinkAccount account, Long userId, Long roleId) {
        // Use the pending image message as base, add the text from the follow-up message
        WechatChatMessage mergedMsg = pending.imageMessage;
        mergedMsg.setContent(textMessage.getContent());

        if (!preflightChecks(account, userId, mergedMsg)) return;

        AiRole role = pending.role;
        UserAccount user = pending.user;
        String userContent = buildUserContent(mergedMsg);

        contextService.recordUserMessage(userId, roleId, OffsetDateTime.now());
        processAndReply(account, mergedMsg, userId, roleId, role, user, userContent);
    }

    @PreDestroy
    public void shutdownImageMergeScheduler() {
        imageMergeScheduler.shutdown();
    }

    private static class PendingImageTask {
        final WechatChatMessage imageMessage;
        final BindStore.WechatILinkAccount account;
        final Long userId;
        final Long roleId;
        final AiRole role;
        final UserAccount user;
        final ScheduledFuture<?> future;

        PendingImageTask(WechatChatMessage imageMessage, BindStore.WechatILinkAccount account,
                         Long userId, Long roleId, AiRole role, UserAccount user,
                         ScheduledFuture<?> future) {
            this.imageMessage = imageMessage;
            this.account = account;
            this.userId = userId;
            this.roleId = roleId;
            this.role = role;
            this.user = user;
            this.future = future;
        }

        void cancel() {
            future.cancel(false);
        }
    }
}
