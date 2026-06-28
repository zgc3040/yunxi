package com.yunxi.one.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.chat.dto.WechatChatMessage;
import com.yunxi.one.wechat.ilink.dto.WechatILinkDtos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class WechatILinkMessageRouter {

    private static final Logger log = LoggerFactory.getLogger(WechatILinkMessageRouter.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final int ITEM_TEXT = 1;
    private static final int ITEM_IMAGE = 2;
    private static final int ITEM_VOICE = 3;
    private static final int ITEM_FILE = 4;
    private static final int ITEM_VIDEO = 5;

    private final ChatService chatService;

    public WechatILinkMessageRouter(ChatService chatService) {
        this.chatService = chatService;
    }

    public void route(String accountId, String botToken, WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage == null) {
            return;
        }
        WechatChatMessage message = new WechatChatMessage();
        message.setAccountId(accountId);
        message.setBotToken(botToken);
        message.setOpenid(rawMessage.getFromUserId());
        message.setMessageId(resolveMessageId(accountId, rawMessage));
        message.setContextToken(rawMessage.getContextToken());
        message.setType(resolveType(rawMessage));
        message.setContent(extractText(rawMessage));
        message.setImageUrl(extractImageUrl(rawMessage));
        message.setImageAeskey(extractImageAeskey(rawMessage));
        message.setImageEncryptQueryParam(extractImageEncryptQueryParam(rawMessage));
        message.setVoiceAeskey(extractVoiceAeskey(rawMessage));
        message.setVoiceEncryptQueryParam(extractVoiceEncryptQueryParam(rawMessage));
        message.setVideoAeskey(extractVideoAeskey(rawMessage));
        message.setVideoEncryptQueryParam(extractVideoEncryptQueryParam(rawMessage));
        message.setQuotedContent(extractQuotedContent(rawMessage));
        message.setQuotedImageEncryptQueryParam(extractQuotedImageEncryptQueryParam(rawMessage));
        message.setQuotedImageAeskey(extractQuotedImageAeskey(rawMessage));
        log.info("Route WeChat iLink message account={}, msgId={}, from={}, type={}, textLength={}, hasQuote={}, hasQuoteImage={}",
                accountId, rawMessage.getMsgId(), rawMessage.getFromUserId(), message.getType(),
                message.getContent() == null ? 0 : message.getContent().length(),
                message.getQuotedContent() != null,
                message.getQuotedImageAeskey() != null);
        if (message.getType() == ChatMessageType.IMAGE) {
            try {
                log.info("Image message itemList JSON: {}", objectMapper.writeValueAsString(rawMessage.getItemList()));
                log.info("Image message full JSON: {}", objectMapper.writeValueAsString(rawMessage));
            } catch (Exception ignored) {
            }
        }
        try {
            chatService.handleWechatTextMessage(message);
        } catch (Exception exception) {
            log.error("Unhandled exception in WeChat message processing account={}, from={}",
                    accountId, rawMessage.getFromUserId(), exception);
        }
    }

    private ChatMessageType resolveType(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null || rawMessage.getItemList().isEmpty()) {
            return ChatMessageType.UNKNOWN;
        }
        Integer type = rawMessage.getItemList().get(0).getType();
        if (type == null) {
            return ChatMessageType.UNKNOWN;
        }
        return switch (type) {
            case ITEM_TEXT -> ChatMessageType.TEXT;
            case ITEM_IMAGE -> ChatMessageType.IMAGE;
            case ITEM_VOICE -> ChatMessageType.VOICE;
            case ITEM_FILE -> ChatMessageType.FILE;
            case ITEM_VIDEO -> ChatMessageType.VIDEO;
            default -> ChatMessageType.UNKNOWN;
        };
    }

    private String extractText(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) {
            return "";
        }
        return rawMessage.getItemList().stream()
                .filter(item -> item.getType() != null && item.getType() == ITEM_TEXT)
                .filter(item -> item.getTextItem() != null)
                .map(item -> item.getTextItem().getText())
                .filter(text -> text != null && !text.isBlank())
                .findFirst()
                .orElse("");
    }

    private String extractImageUrl(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) {
            return null;
        }
        return rawMessage.getItemList().stream()
                .filter(item -> item.getType() != null && item.getType() == ITEM_IMAGE)
                .peek(item -> log.info("Image item raw: type={}, imageItem={}, textItem={}",
                        item.getType(),
                        item.getImageItem() != null,
                        item.getTextItem() != null))
                .filter(item -> item.getImageItem() != null)
                .map(item -> item.getImageItem().getUrl())
                .filter(url -> url != null && !url.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String extractImageAeskey(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) {
            return null;
        }
        return rawMessage.getItemList().stream()
                .filter(item -> item.getType() != null && item.getType() == ITEM_IMAGE)
                .filter(item -> item.getImageItem() != null)
                .map(item -> item.getImageItem().getAeskey())
                .filter(aeskey -> aeskey != null && !aeskey.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String extractImageEncryptQueryParam(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) {
            return null;
        }
        return rawMessage.getItemList().stream()
                .filter(item -> item.getType() != null && item.getType() == ITEM_IMAGE)
                .filter(item -> item.getImageItem() != null && item.getImageItem().getMedia() != null)
                .map(item -> item.getImageItem().getMedia().getEncryptQueryParam())
                .filter(param -> param != null && !param.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String extractVoiceAeskey(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) {
            return null;
        }
        return rawMessage.getItemList().stream()
                .filter(item -> item.getType() != null && item.getType() == ITEM_VOICE)
                .filter(item -> item.getVoiceItem() != null)
                .map(item -> {
                    WechatILinkDtos.VoiceItem vi = item.getVoiceItem();
                    if (vi.getAeskey() != null && !vi.getAeskey().isBlank()) return vi.getAeskey();
                    if (vi.getMedia() != null) return vi.getMedia().getAesKey();
                    return null;
                })
                .filter(k -> k != null && !k.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String extractVoiceEncryptQueryParam(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) {
            return null;
        }
        return rawMessage.getItemList().stream()
                .filter(item -> item.getType() != null && item.getType() == ITEM_VOICE)
                .filter(item -> item.getVoiceItem() != null && item.getVoiceItem().getMedia() != null)
                .map(item -> item.getVoiceItem().getMedia().getEncryptQueryParam())
                .filter(param -> param != null && !param.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String extractVideoAeskey(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) {
            return null;
        }
        return rawMessage.getItemList().stream()
                .filter(item -> item.getType() != null && item.getType() == ITEM_VIDEO)
                .filter(item -> item.getVideoItem() != null)
                .map(item -> {
                    WechatILinkDtos.VideoItem vi = item.getVideoItem();
                    if (vi.getAeskey() != null && !vi.getAeskey().isBlank()) return vi.getAeskey();
                    if (vi.getMedia() != null) return vi.getMedia().getAesKey();
                    return null;
                })
                .filter(k -> k != null && !k.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String extractVideoEncryptQueryParam(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) {
            return null;
        }
        return rawMessage.getItemList().stream()
                .filter(item -> item.getType() != null && item.getType() == ITEM_VIDEO)
                .filter(item -> item.getVideoItem() != null && item.getVideoItem().getMedia() != null)
                .map(item -> item.getVideoItem().getMedia().getEncryptQueryParam())
                .filter(param -> param != null && !param.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String extractQuotedContent(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) {
            return null;
        }
        for (WechatILinkDtos.MessageItem item : rawMessage.getItemList()) {
            WechatILinkDtos.RefMessage ref = item.getRefMessage();
            if (ref == null) continue;
            // Try title first (summary), then message_item text
            if (ref.getTitle() != null && !ref.getTitle().isBlank()) {
                return ref.getTitle();
            }
            if (ref.getMessageItem() != null && ref.getMessageItem().getTextItem() != null) {
                String text = ref.getMessageItem().getTextItem().getText();
                if (text != null && !text.isBlank()) return text;
            }
        }
        return null;
    }

    private String extractQuotedImageEncryptQueryParam(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) return null;
        for (WechatILinkDtos.MessageItem item : rawMessage.getItemList()) {
            WechatILinkDtos.RefMessage ref = item.getRefMessage();
            if (ref == null || ref.getMessageItem() == null) continue;
            WechatILinkDtos.ImageItem img = ref.getMessageItem().getImageItem();
            if (img != null && img.getMedia() != null && img.getMedia().getEncryptQueryParam() != null
                    && !img.getMedia().getEncryptQueryParam().isBlank()) {
                return img.getMedia().getEncryptQueryParam();
            }
        }
        return null;
    }

    private String extractQuotedImageAeskey(WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getItemList() == null) return null;
        for (WechatILinkDtos.MessageItem item : rawMessage.getItemList()) {
            WechatILinkDtos.RefMessage ref = item.getRefMessage();
            if (ref == null || ref.getMessageItem() == null) continue;
            WechatILinkDtos.ImageItem img = ref.getMessageItem().getImageItem();
            if (img == null) continue;
            if (img.getAeskey() != null && !img.getAeskey().isBlank()) return img.getAeskey();
            if (img.getMedia() != null && img.getMedia().getAesKey() != null
                    && !img.getMedia().getAesKey().isBlank()) return img.getMedia().getAesKey();
        }
        return null;
    }

    private String resolveMessageId(String accountId, WechatILinkDtos.WechatMessage rawMessage) {
        if (rawMessage.getMsgId() != null && !rawMessage.getMsgId().isBlank()) {
            return rawMessage.getMsgId();
        }
        String source = String.join("|",
                safe(accountId),
                safe(rawMessage.getFromUserId()),
                safe(rawMessage.getToUserId()),
                safe(rawMessage.getContextToken()),
                String.valueOf(rawMessage.getCreateTimeMs()),
                safe(extractText(rawMessage)));
        return "ilink_" + sha256Hex(source).substring(0, 32);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            return Integer.toHexString(value.hashCode());
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
