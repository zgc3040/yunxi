package com.yunxi.one.chat;

import com.yunxi.one.admin.audit.ContentAuditService;
import com.yunxi.one.admin.log.SystemErrorLogService;
import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.bind.BindStore;
import com.yunxi.one.chat.dto.WechatChatMessage;
import com.yunxi.one.model.ActiveModelService;
import com.yunxi.one.model.ModelConfig;
import com.yunxi.one.model.OpenAiCompatibleModelClient;
import com.yunxi.one.wechat.ilink.WechatILinkClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Base64;

@Component
public class MediaDownloader {

    private static final Logger log = LoggerFactory.getLogger(MediaDownloader.class);

    private final WechatILinkClient wechatILinkClient;
    private final AdminPlatformConfigService platformConfigService;
    private final MessageHelper messageHelper;
    private final SystemErrorLogService errorLogService;
    private final OpenAiCompatibleModelClient modelClient;
    private final ActiveModelService activeModelService;
    private final AuthProperties.AiModel aiModelProperties;

    public MediaDownloader(WechatILinkClient wechatILinkClient,
                           AdminPlatformConfigService platformConfigService,
                           MessageHelper messageHelper,
                           SystemErrorLogService errorLogService,
                           @Lazy OpenAiCompatibleModelClient modelClient,
                           ActiveModelService activeModelService,
                           AuthProperties authProperties) {
        this.wechatILinkClient = wechatILinkClient;
        this.platformConfigService = platformConfigService;
        this.messageHelper = messageHelper;
        this.errorLogService = errorLogService;
        this.modelClient = modelClient;
        this.activeModelService = activeModelService;
        this.aiModelProperties = authProperties.getAiModel();
    }

    // ─── Public API ─────────────────────────────────────────────────────

    public record MediaData(String imageDataUrl, String videoDataUrl, boolean hasVideo) {}

    public MediaData downloadMedia(BindStore.WechatILinkAccount account,
                                   WechatChatMessage message, Long userId,
                                   ContentAuditService contentAuditService) {
        String imageDataUrl = null;
        String videoDataUrl = null;
        boolean hasVideo = false;

        if (message.getType() == ChatMessageType.IMAGE
                && message.getImageEncryptQueryParam() != null
                && message.getImageAeskey() != null) {
            byte[] imageBytes = wechatILinkClient.downloadAndDecryptImage(
                    account.botToken(), message.getImageEncryptQueryParam(),
                    message.getImageAeskey());
            if (imageBytes == null || imageBytes.length == 0) {
                log.warn("Image download/decrypt returned null");
                errorLogService.logError("ai", "ImageDownloadFailed",
                        "图片下载/解密失败, msgId=" + message.getMessageId(), null, null);
                messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                        "imageErrorMessage", "图片识别出错了，平台正在加急抢修中~");
                return null;
            }
            ContentAuditService.AuditResult imgAudit = contentAuditService.auditImage(
                    imageBytes, userId, message.getOpenid());
            if (imgAudit.isBlock()) {
                boolean autoBlocked = contentAuditService.checkAndAutoBlock(userId);
                String blockMsg = autoBlocked
                        ? "您发送的图片包含违规内容，账号已被封禁。"
                        : "⚠️ 您发送的图片包含违规内容，已被系统拦截。\n\n请注意：多次违规可能导致账号被封禁。";
                wechatILinkClient.sendTextMessage(account.botToken(), message.getOpenid(),
                        blockMsg, message.getContextToken());
                return null;
            }
            if (imgAudit.isWarn()) {
                wechatILinkClient.sendTextMessage(account.botToken(), message.getOpenid(),
                        "⚠️ 您发送的图片可能包含不当内容，请注意发送内容。",
                        message.getContextToken());
            }
            if (isVideoBytes(imageBytes)) {
                videoDataUrl = "data:video/mp4;base64," + Base64.getEncoder().encodeToString(imageBytes);
                hasVideo = true;
            } else {
                imageDataUrl = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(imageBytes);
            }
        }

        // Voice is handled separately in processVoiceTranscription

        if (message.getType() == ChatMessageType.VIDEO
                && message.getVideoEncryptQueryParam() != null
                && message.getVideoAeskey() != null) {
            byte[] videoBytes = wechatILinkClient.downloadAndDecryptMedia(
                    message.getVideoEncryptQueryParam(), message.getVideoAeskey(), "video");
            if (videoBytes == null || videoBytes.length == 0) {
                log.warn("Video download/decrypt returned null");
                errorLogService.logError("ai", "VideoDownloadFailed",
                        "视频下载/解密失败, msgId=" + message.getMessageId(), null, null);
                messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                        "videoErrorMessage", "视频识别出错了，平台正在加急抢修中~");
                return null;
            }
            videoDataUrl = "data:video/mp4;base64," + Base64.getEncoder().encodeToString(videoBytes);
            hasVideo = true;
        }

        return new MediaData(imageDataUrl, videoDataUrl, hasVideo);
    }

    public String downloadQuotedImage(BindStore.WechatILinkAccount account,
                                       WechatChatMessage message) {
        String encryptParam = message.getQuotedImageEncryptQueryParam();
        String aeskey = message.getQuotedImageAeskey();
        if (encryptParam == null || aeskey == null) return null;
        try {
            byte[] imageBytes = wechatILinkClient.downloadAndDecryptImage(
                    account.botToken(), encryptParam, aeskey);
            if (imageBytes == null || imageBytes.length == 0) return null;
            return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(imageBytes);
        } catch (Exception e) {
            log.warn("Quoted image download failed: {}", e.getMessage());
            return null;
        }
    }

    public String processVoiceTranscription(BindStore.WechatILinkAccount account,
                                             WechatChatMessage message, Long userId) {
        if (message.getVoiceEncryptQueryParam() == null || message.getVoiceAeskey() == null) {
            return "用户发来一段语音消息，请根据语音内容回复。";
        }
        byte[] voiceBytes = wechatILinkClient.downloadAndDecryptMedia(
                message.getVoiceEncryptQueryParam(), message.getVoiceAeskey(), "voice");
        if (voiceBytes == null || voiceBytes.length == 0) {
            log.warn("Voice download/decrypt returned null");
            errorLogService.logError("ai", "VoiceDownloadFailed",
                    "语音下载/解密失败, msgId=" + message.getMessageId(), null, null);
            messageHelper.sendConfigMessage(account.botToken(), message.getOpenid(), message.getContextToken(),
                    "voiceErrorMessage", "语音识别出错了，平台正在加急抢修中~");
            return null;
        }
        byte[] wavBytes = convertSilkToWav(voiceBytes);
        if (wavBytes == null) {
            log.warn("Silk to WAV conversion failed");
            errorLogService.logError("ai", "VoiceFormatConvertFailed",
                    "Silk转WAV失败, msgId=" + message.getMessageId(), null, null);
            return "用户发来一段语音消息，但语音格式转换失败。";
        }
        String audioDataUrl = "data:audio/wav;base64," + Base64.getEncoder().encodeToString(wavBytes);
        String voiceModelKey = platformConfigService.findConfigValue("chat", "voiceModelKey")
                .filter(v -> !v.isBlank()).orElse("mimo-v2.5-asr");
        ModelConfig voiceConfig = findModelConfig(voiceModelKey);
        String transcription;
        if (voiceConfig != null) {
            transcription = modelClient.transcribeAudio(audioDataUrl, voiceModelKey,
                    voiceConfig.baseUrl(), voiceConfig.apiKey());
        } else {
            transcription = modelClient.transcribeAudio(audioDataUrl, voiceModelKey,
                    aiModelProperties.getBaseUrl(), aiModelProperties.getApiKey());
        }
        if (transcription != null && !transcription.isBlank()) {
            log.info("Voice transcription: {}", transcription);
            return "用户发来一段语音消息，内容是：" + transcription;
        }
        log.warn("Voice transcription returned empty");
        errorLogService.logError("ai", "VoiceTranscriptionEmpty",
                "语音识别结果为空, msgId=" + message.getMessageId(), null, null);
        return "用户发来一段语音消息，但无法识别内容。";
    }

    // ─── Private Helpers ────────────────────────────────────────────────

    private boolean isVideoBytes(byte[] data) {
        if (data == null || data.length < 12) return false;
        if (data[4] == 'f' && data[5] == 't' && data[6] == 'y' && data[7] == 'p') return true;
        if (data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F') return true;
        if ((data[0] & 0xFF) == 0x1A && (data[1] & 0xFF) == 0x45
                && (data[2] & 0xFF) == 0xDF && (data[3] & 0xFF) == 0xA3) return true;
        return false;
    }

    private byte[] convertSilkToWav(byte[] silkBytes) {
        try {
            java.io.File tempSilk = java.io.File.createTempFile("voice_", ".silk");
            java.io.File tempPcm = new java.io.File(tempSilk.getAbsolutePath().replace(".silk", ".pcm"));
            java.io.File tempWav = new java.io.File(tempSilk.getAbsolutePath().replace(".silk", ".wav"));
            try {
                java.nio.file.Files.write(tempSilk.toPath(), silkBytes);
                ProcessBuilder pb1 = new ProcessBuilder(
                        "python", "-c",
                        "import pilk; pilk.decode(r'" + tempSilk.getAbsolutePath() + "', r'" + tempPcm.getAbsolutePath() + "')");
                pb1.redirectErrorStream(true);
                Process p1 = pb1.start();
                String out1 = new String(p1.getInputStream().readAllBytes());
                int exit1 = p1.waitFor();
                if (exit1 != 0 || !tempPcm.exists() || tempPcm.length() == 0) {
                    log.warn("pilk silk->pcm conversion failed, exitCode={}, output={}", exit1, out1);
                    return null;
                }
                ProcessBuilder pb2 = new ProcessBuilder(
                        "ffmpeg", "-y", "-f", "s16le", "-ar", "24000", "-ac", "1",
                        "-i", tempPcm.getAbsolutePath(),
                        "-ar", "16000", "-ac", "1", tempWav.getAbsolutePath());
                pb2.redirectErrorStream(true);
                Process p2 = pb2.start();
                String out2 = new String(p2.getInputStream().readAllBytes());
                int exit2 = p2.waitFor();
                if (exit2 != 0 || !tempWav.exists() || tempWav.length() == 0) {
                    log.warn("ffmpeg pcm->wav conversion failed, exitCode={}, output={}", exit2, out2);
                    return null;
                }
                byte[] wavBytes = java.nio.file.Files.readAllBytes(tempWav.toPath());
                log.info("Silk to WAV conversion successful, input={} bytes, output={} bytes",
                        silkBytes.length, wavBytes.length);
                return wavBytes;
            } finally {
                tempSilk.delete();
                tempPcm.delete();
                tempWav.delete();
            }
        } catch (Exception e) {
            log.warn("Silk to WAV conversion error: {}", e.getMessage());
            return null;
        }
    }

    private ModelConfig findModelConfig(String modelKey) {
        for (ModelConfig config : activeModelService.pool()) {
            if (config.modelKey().equals(modelKey)) return config;
        }
        return null;
    }
}
