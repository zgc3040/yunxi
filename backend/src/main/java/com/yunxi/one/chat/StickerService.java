package com.yunxi.one.chat;

import com.yunxi.one.admin.sticker.AdminStickerService;
import com.yunxi.one.chat.dto.ConversationTurn;
import com.yunxi.one.sticker.UserStickerService;
import com.yunxi.one.wechat.ilink.WechatILinkClient;
import com.yunxi.one.wechat.ilink.dto.WechatILinkDtos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class StickerService {

    private static final Logger log = LoggerFactory.getLogger(StickerService.class);
    private static final Pattern STICKER_PATTERN = Pattern.compile("\\[sticker:([^\\]]+)]");
    private static final int MAX_STICKER_NAMES_IN_PROMPT = 10;

    private final WechatILinkClient wechatILinkClient;
    private final AdminStickerService adminStickerService;
    private final UserStickerService userStickerService;

    public StickerService(WechatILinkClient wechatILinkClient, AdminStickerService adminStickerService,
                          UserStickerService userStickerService) {
        this.wechatILinkClient = wechatILinkClient;
        this.adminStickerService = adminStickerService;
        this.userStickerService = userStickerService;
    }

    public String extractAndSendStickers(String botToken, String openid, String reply, String contextToken) {
        return extractAndSendStickers(botToken, openid, reply, contextToken, null);
    }

    /**
     * Extract sticker markers from reply text, send them as images, and return cleaned text.
     * If userId is provided and has an active custom pack, lookup from that pack first.
     */
    public String extractAndSendStickers(String botToken, String openid, String reply, String contextToken, Long userId) {
        if (reply == null || reply.isBlank()) {
            return reply;
        }
        Matcher matcher = STICKER_PATTERN.matcher(reply);
        boolean hasStickers = false;
        while (matcher.find()) {
            hasStickers = true;
            String stickerName = matcher.group(1);
            sendStickerQuietly(botToken, openid, stickerName, contextToken, userId);
        }
        if (!hasStickers) {
            return reply;
        }
        return STICKER_PATTERN.matcher(reply).replaceAll("").trim();
    }

    /**
     * Parse reply into ordered segments (text or sticker), preserving the original order
     * the AI intended. Callers should send each segment in sequence.
     */
    public List<ReplySegment> parseSegments(String reply) {
        List<ReplySegment> segments = new ArrayList<>();
        if (reply == null || reply.isBlank()) return segments;
        Matcher matcher = STICKER_PATTERN.matcher(reply);
        int lastEnd = 0;
        while (matcher.find()) {
            String textBefore = reply.substring(lastEnd, matcher.start()).trim();
            if (!textBefore.isEmpty()) {
                segments.add(new ReplySegment(ReplySegment.Type.TEXT, textBefore, null));
            }
            segments.add(new ReplySegment(ReplySegment.Type.STICKER, null, matcher.group(1)));
            lastEnd = matcher.end();
        }
        String textAfter = reply.substring(lastEnd).trim();
        if (!textAfter.isEmpty()) {
            segments.add(new ReplySegment(ReplySegment.Type.TEXT, textAfter, null));
        }
        return segments;
    }

    public boolean hasStickers(String reply) {
        return reply != null && STICKER_PATTERN.matcher(reply).find();
    }

    /**
     * Get sticker instructions for a user. If user has an active custom pack, use that.
     * Otherwise, use global enabled stickers.
     */
    public String getStickerInstructions() {
        return getStickerInstructions(null);
    }

    /**
     * Get sticker instructions with frequency hint injected into the prompt (soft constraint).
     */
    public String getStickerInstructions(Long userId, List<ConversationTurn> recentTurns) {
        int recentStickerCount = 0;
        if (recentTurns != null) {
            for (ConversationTurn turn : recentTurns) {
                if (turn.getAssistant() != null && STICKER_PATTERN.matcher(turn.getAssistant()).find()) {
                    recentStickerCount++;
                }
            }
        }
        return getStickerInstructions(userId, recentStickerCount);
    }

    public String getStickerInstructions(Long userId) {
        return getStickerInstructions(userId, 0);
    }

    private String getStickerInstructions(Long userId, int recentStickerCount) {
        Map<String, String> stickers = null;

        // Try user's active pack (system or custom)
        if (userId != null) {
            try {
                stickers = userStickerService.getActivePackStickerNames(userId);
            } catch (Exception e) {
                log.warn("Failed to get user active pack stickers, userId={}: {}", userId, e.getMessage());
            }
        }

        // Fallback to global enabled stickers
        if (stickers == null || stickers.isEmpty()) {
            stickers = adminStickerService.getEnabledStickerNames();
        }

        if (stickers == null || stickers.isEmpty()) {
            return "";
        }
        String names = stickers.values().stream()
                .limit(MAX_STICKER_NAMES_IN_PROMPT)
                .collect(Collectors.joining(", "));

        String frequencyHint = recentStickerCount >= 2
                ? "5. 你最近已经连续发表情包了，本轮回复不要使用表情包，用文字表达情感。\n"
                : "";

        return "\n\n【表情包能力】\n"
                + "你可以在回复中使用表情包来表达情绪，方法是在回复文本中插入 [sticker:名称] 标记。\n"
                + "可用的表情包名称：" + names + "\n"
                + "使用规则：\n"
                + "1. 每条回复最多插入1个表情包标记\n"
                + "2. 将标记放在回复的开头或结尾，不要放在句子中间\n"
                + "3. 只在需要表达情感时使用，不要每条消息都用\n"
                + "4. 示例：\"[sticker:开心] 好呀，我也是这么想的！\" 或 \"今天过得怎么样？[sticker:拥抱]\"\n"
                + frequencyHint;
    }

    public void sendStickerQuietly(String botToken, String openid, String stickerName, String contextToken, Long userId) {
        try {
            AdminStickerService.StickerImageData data = null;

            // Try user's active custom pack first
            if (userId != null) {
                Long activePackId = userStickerService.getActivePackId(userId);
                if (activePackId != null) {
                    data = userStickerService.getStickerImageByNameInPack(activePackId, stickerName);
                }
            }

            // Fallback to global stickers
            if (data == null) {
                data = adminStickerService.getImageDataByName(stickerName);
            }

            if (data == null || data.imageData() == null || data.imageData().length == 0) {
                log.warn("Sticker '{}' not found or has no image data", stickerName);
                return;
            }
            WechatILinkDtos.UploadResult uploadResult = wechatILinkClient.uploadImage(botToken, openid, data.imageData());
            wechatILinkClient.sendImageMessage(botToken, openid, uploadResult, contextToken);
            log.info("Sent sticker '{}' ({} bytes) to={}", stickerName, data.imageData().length, openid);
        } catch (Exception e) {
            log.warn("Failed to send sticker '{}' to={}: {}", stickerName, openid, e.getMessage());
        }
    }

    public record ReplySegment(ReplySegment.Type type, String text, String stickerName) {
        public enum Type { TEXT, STICKER }
    }
}
