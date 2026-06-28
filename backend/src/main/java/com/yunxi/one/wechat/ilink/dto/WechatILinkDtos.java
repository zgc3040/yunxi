package com.yunxi.one.wechat.ilink.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

public final class WechatILinkDtos {

    private WechatILinkDtos() {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BaseInfo {
        @JsonProperty("channel_version")
        private String channelVersion;
        @JsonProperty("bot_agent")
        private String botAgent;

        public BaseInfo() {
        }

        public BaseInfo(String channelVersion, String botAgent) {
            this.channelVersion = channelVersion;
            this.botAgent = botAgent;
        }

        public String getChannelVersion() {
            return channelVersion;
        }

        public void setChannelVersion(String channelVersion) {
            this.channelVersion = channelVersion;
        }

        public String getBotAgent() {
            return botAgent;
        }

        public void setBotAgent(String botAgent) {
            this.botAgent = botAgent;
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class GenerateBindQrcodeRequest {
        @JsonProperty("local_token_list")
        private List<String> localTokenList = new ArrayList<>();

        public List<String> getLocalTokenList() {
            return localTokenList;
        }

        public void setLocalTokenList(List<String> localTokenList) {
            this.localTokenList = localTokenList;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GenerateBindQrcodeResponse {
        private String qrcode;
        @JsonProperty("qrcode_img_content")
        private String qrcodeImgContent;

        public String getQrcode() {
            return qrcode;
        }

        public void setQrcode(String qrcode) {
            this.qrcode = qrcode;
        }

        public String getQrcodeImgContent() {
            return qrcodeImgContent;
        }

        public void setQrcodeImgContent(String qrcodeImgContent) {
            this.qrcodeImgContent = qrcodeImgContent;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class QrcodeStatusResponse {
        private String status;
        @JsonProperty("bot_token")
        private String botToken;
        @JsonProperty("ilink_bot_id")
        private String ilinkBotId;
        @JsonProperty("ilink_user_id")
        private String ilinkUserId;
        private String baseurl;
        @JsonProperty("redirect_host")
        private String redirectHost;

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getBotToken() {
            return botToken;
        }

        public void setBotToken(String botToken) {
            this.botToken = botToken;
        }

        public String getIlinkBotId() {
            return ilinkBotId;
        }

        public void setIlinkBotId(String ilinkBotId) {
            this.ilinkBotId = ilinkBotId;
        }

        public String getIlinkUserId() {
            return ilinkUserId;
        }

        public void setIlinkUserId(String ilinkUserId) {
            this.ilinkUserId = ilinkUserId;
        }

        public String getBaseurl() {
            return baseurl;
        }

        public void setBaseurl(String baseurl) {
            this.baseurl = baseurl;
        }

        public String getRedirectHost() {
            return redirectHost;
        }

        public void setRedirectHost(String redirectHost) {
            this.redirectHost = redirectHost;
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class GetUpdatesRequest {
        @JsonProperty("get_updates_buf")
        private String getUpdatesBuf;
        @JsonProperty("base_info")
        private BaseInfo baseInfo;

        public String getGetUpdatesBuf() {
            return getUpdatesBuf;
        }

        public void setGetUpdatesBuf(String getUpdatesBuf) {
            this.getUpdatesBuf = getUpdatesBuf;
        }

        public BaseInfo getBaseInfo() {
            return baseInfo;
        }

        public void setBaseInfo(BaseInfo baseInfo) {
            this.baseInfo = baseInfo;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GetUpdatesResponse {
        private Integer ret;
        private List<WechatMessage> msgs = new ArrayList<>();
        @JsonProperty("get_updates_buf")
        private String getUpdatesBuf;

        public Integer getRet() {
            return ret;
        }

        public void setRet(Integer ret) {
            this.ret = ret;
        }

        public List<WechatMessage> getMsgs() {
            return msgs;
        }

        public void setMsgs(List<WechatMessage> msgs) {
            this.msgs = msgs;
        }

        public String getGetUpdatesBuf() {
            return getUpdatesBuf;
        }

        public void setGetUpdatesBuf(String getUpdatesBuf) {
            this.getUpdatesBuf = getUpdatesBuf;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WechatMessage {
        @JsonProperty("msg_id")
        private String msgId;
        @JsonProperty("from_user_id")
        private String fromUserId;
        @JsonProperty("to_user_id")
        private String toUserId;
        @JsonProperty("context_token")
        private String contextToken;
        @JsonProperty("create_time_ms")
        private Long createTimeMs;
        @JsonProperty("item_list")
        private List<MessageItem> itemList = new ArrayList<>();

        public String getMsgId() {
            return msgId;
        }

        public void setMsgId(String msgId) {
            this.msgId = msgId;
        }

        public String getFromUserId() {
            return fromUserId;
        }

        public void setFromUserId(String fromUserId) {
            this.fromUserId = fromUserId;
        }

        public String getToUserId() {
            return toUserId;
        }

        public void setToUserId(String toUserId) {
            this.toUserId = toUserId;
        }

        public String getContextToken() {
            return contextToken;
        }

        public void setContextToken(String contextToken) {
            this.contextToken = contextToken;
        }

        public Long getCreateTimeMs() {
            return createTimeMs;
        }

        public void setCreateTimeMs(Long createTimeMs) {
            this.createTimeMs = createTimeMs;
        }

        public List<MessageItem> getItemList() {
            return itemList;
        }

        public void setItemList(List<MessageItem> itemList) {
            this.itemList = itemList;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RefMessage {
        @JsonProperty("title")
        private String title;
        @JsonProperty("message_item")
        private MessageItem messageItem;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public MessageItem getMessageItem() { return messageItem; }
        public void setMessageItem(MessageItem messageItem) { this.messageItem = messageItem; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MessageItem {
        private Integer type;
        @JsonProperty("text_item")
        private TextItem textItem;
        @JsonProperty("image_item")
        private ImageItem imageItem;
        @JsonProperty("voice_item")
        private VoiceItem voiceItem;
        @JsonProperty("video_item")
        private VideoItem videoItem;
        @JsonProperty("ref_msg")
        private RefMessage refMessage;

        public Integer getType() {
            return type;
        }

        public void setType(Integer type) {
            this.type = type;
        }

        public TextItem getTextItem() {
            return textItem;
        }

        public void setTextItem(TextItem textItem) {
            this.textItem = textItem;
        }

        public ImageItem getImageItem() {
            return imageItem;
        }

        public void setImageItem(ImageItem imageItem) {
            this.imageItem = imageItem;
        }

        public VoiceItem getVoiceItem() {
            return voiceItem;
        }

        public void setVoiceItem(VoiceItem voiceItem) {
            this.voiceItem = voiceItem;
        }

        public VideoItem getVideoItem() {
            return videoItem;
        }

        public void setVideoItem(VideoItem videoItem) {
            this.videoItem = videoItem;
        }

        public RefMessage getRefMessage() {
            return refMessage;
        }

        public void setRefMessage(RefMessage refMessage) {
            this.refMessage = refMessage;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ImageItem {
        private String url;
        private String aeskey;
        @JsonProperty("file_size")
        private Long fileSize;
        @JsonProperty("mid_size")
        private Long midSize;
        @JsonProperty("hd_size")
        private Long hdSize;
        private CDNMedia media;
        @JsonProperty("thumb_media")
        private CDNMedia thumbMedia;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getAeskey() {
            return aeskey;
        }

        public void setAeskey(String aeskey) {
            this.aeskey = aeskey;
        }

        public Long getFileSize() {
            return fileSize;
        }

        public void setFileSize(Long fileSize) {
            this.fileSize = fileSize;
        }

        public Long getMidSize() {
            return midSize;
        }

        public void setMidSize(Long midSize) {
            this.midSize = midSize;
        }

        public Long getHdSize() {
            return hdSize;
        }

        public void setHdSize(Long hdSize) {
            this.hdSize = hdSize;
        }

        public CDNMedia getMedia() {
            return media;
        }

        public void setMedia(CDNMedia media) {
            this.media = media;
        }

        public CDNMedia getThumbMedia() {
            return thumbMedia;
        }

        public void setThumbMedia(CDNMedia thumbMedia) {
            this.thumbMedia = thumbMedia;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CDNMedia {
        @JsonProperty("encrypt_query_param")
        private String encryptQueryParam;
        @JsonProperty("aes_key")
        private String aesKey;
        @JsonProperty("encrypt_type")
        private Integer encryptType;

        public String getEncryptQueryParam() {
            return encryptQueryParam;
        }

        public void setEncryptQueryParam(String encryptQueryParam) {
            this.encryptQueryParam = encryptQueryParam;
        }

        public String getAesKey() {
            return aesKey;
        }

        public void setAesKey(String aesKey) {
            this.aesKey = aesKey;
        }

        public Integer getEncryptType() {
            return encryptType;
        }

        public void setEncryptType(Integer encryptType) {
            this.encryptType = encryptType;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TextItem {
        private String text;

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class VoiceItem {
        private String text;
        private String aeskey;
        @JsonProperty("file_size")
        private Long fileSize;
        @JsonProperty("voice_duration")
        private Integer voiceDuration;
        private CDNMedia media;

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }

        public String getAeskey() {
            return aeskey;
        }

        public void setAeskey(String aeskey) {
            this.aeskey = aeskey;
        }

        public Long getFileSize() {
            return fileSize;
        }

        public void setFileSize(Long fileSize) {
            this.fileSize = fileSize;
        }

        public Integer getVoiceDuration() {
            return voiceDuration;
        }

        public void setVoiceDuration(Integer voiceDuration) {
            this.voiceDuration = voiceDuration;
        }

        public CDNMedia getMedia() {
            return media;
        }

        public void setMedia(CDNMedia media) {
            this.media = media;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class VideoItem {
        private String aeskey;
        @JsonProperty("file_size")
        private Long fileSize;
        @JsonProperty("video_duration")
        private Integer videoDuration;
        private CDNMedia media;
        @JsonProperty("thumb_media")
        private CDNMedia thumbMedia;

        public String getAeskey() {
            return aeskey;
        }

        public void setAeskey(String aeskey) {
            this.aeskey = aeskey;
        }

        public Long getFileSize() {
            return fileSize;
        }

        public void setFileSize(Long fileSize) {
            this.fileSize = fileSize;
        }

        public Integer getVideoDuration() {
            return videoDuration;
        }

        public void setVideoDuration(Integer videoDuration) {
            this.videoDuration = videoDuration;
        }

        public CDNMedia getMedia() {
            return media;
        }

        public void setMedia(CDNMedia media) {
            this.media = media;
        }

        public CDNMedia getThumbMedia() {
            return thumbMedia;
        }

        public void setThumbMedia(CDNMedia thumbMedia) {
            this.thumbMedia = thumbMedia;
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SendMessageRequest {
        private OutboundMessage msg;
        @JsonProperty("base_info")
        private BaseInfo baseInfo;

        public OutboundMessage getMsg() {
            return msg;
        }

        public void setMsg(OutboundMessage msg) {
            this.msg = msg;
        }

        public BaseInfo getBaseInfo() {
            return baseInfo;
        }

        public void setBaseInfo(BaseInfo baseInfo) {
            this.baseInfo = baseInfo;
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class OutboundMessage {
        @JsonProperty("from_user_id")
        private String fromUserId = "";
        @JsonProperty("to_user_id")
        private String toUserId;
        @JsonProperty("client_id")
        private String clientId;
        @JsonProperty("message_type")
        private Integer messageType = 2;
        @JsonProperty("message_state")
        private Integer messageState = 2;
        @JsonProperty("context_token")
        private String contextToken;
        @JsonProperty("item_list")
        private List<MessageItem> itemList = new ArrayList<>();

        public String getFromUserId() {
            return fromUserId;
        }

        public void setFromUserId(String fromUserId) {
            this.fromUserId = fromUserId;
        }

        public String getToUserId() {
            return toUserId;
        }

        public void setToUserId(String toUserId) {
            this.toUserId = toUserId;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public Integer getMessageType() {
            return messageType;
        }

        public void setMessageType(Integer messageType) {
            this.messageType = messageType;
        }

        public Integer getMessageState() {
            return messageState;
        }

        public void setMessageState(Integer messageState) {
            this.messageState = messageState;
        }

        public String getContextToken() {
            return contextToken;
        }

        public void setContextToken(String contextToken) {
            this.contextToken = contextToken;
        }

        public List<MessageItem> getItemList() {
            return itemList;
        }

        public void setItemList(List<MessageItem> itemList) {
            this.itemList = itemList;
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class GetConfigRequest {
        @JsonProperty("ilink_user_id")
        private String ilinkUserId;
        @JsonProperty("context_token")
        private String contextToken;
        @JsonProperty("base_info")
        private BaseInfo baseInfo;

        public String getIlinkUserId() {
            return ilinkUserId;
        }

        public void setIlinkUserId(String ilinkUserId) {
            this.ilinkUserId = ilinkUserId;
        }

        public String getContextToken() {
            return contextToken;
        }

        public void setContextToken(String contextToken) {
            this.contextToken = contextToken;
        }

        public BaseInfo getBaseInfo() {
            return baseInfo;
        }

        public void setBaseInfo(BaseInfo baseInfo) {
            this.baseInfo = baseInfo;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GetConfigResponse {
        private Integer ret;
        @JsonProperty("typing_ticket")
        private String typingTicket;

        public Integer getRet() {
            return ret;
        }

        public void setRet(Integer ret) {
            this.ret = ret;
        }

        public String getTypingTicket() {
            return typingTicket;
        }

        public void setTypingTicket(String typingTicket) {
            this.typingTicket = typingTicket;
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SendTypingRequest {
        @JsonProperty("ilink_user_id")
        private String ilinkUserId;
        @JsonProperty("typing_ticket")
        private String typingTicket;
        private Integer status;
        @JsonProperty("base_info")
        private BaseInfo baseInfo;

        public String getIlinkUserId() {
            return ilinkUserId;
        }

        public void setIlinkUserId(String ilinkUserId) {
            this.ilinkUserId = ilinkUserId;
        }

        public String getTypingTicket() {
            return typingTicket;
        }

        public void setTypingTicket(String typingTicket) {
            this.typingTicket = typingTicket;
        }

        public Integer getStatus() {
            return status;
        }

        public void setStatus(Integer status) {
            this.status = status;
        }

        public BaseInfo getBaseInfo() {
            return baseInfo;
        }

        public void setBaseInfo(BaseInfo baseInfo) {
            this.baseInfo = baseInfo;
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class GetUploadUrlRequest {
        private String filekey;
        @JsonProperty("media_type")
        private Integer mediaType;
        @JsonProperty("to_user_id")
        private String toUserId;
        private Long rawsize;
        private String rawfilemd5;
        private Long filesize;
        @JsonProperty("no_need_thumb")
        private Boolean noNeedThumb = true;
        private String aeskey;
        @JsonProperty("base_info")
        private BaseInfo baseInfo;

        public String getFilekey() {
            return filekey;
        }

        public void setFilekey(String filekey) {
            this.filekey = filekey;
        }

        public Integer getMediaType() {
            return mediaType;
        }

        public void setMediaType(Integer mediaType) {
            this.mediaType = mediaType;
        }

        public String getToUserId() {
            return toUserId;
        }

        public void setToUserId(String toUserId) {
            this.toUserId = toUserId;
        }

        public Long getRawsize() {
            return rawsize;
        }

        public void setRawsize(Long rawsize) {
            this.rawsize = rawsize;
        }

        public String getRawfilemd5() {
            return rawfilemd5;
        }

        public void setRawfilemd5(String rawfilemd5) {
            this.rawfilemd5 = rawfilemd5;
        }

        public Long getFilesize() {
            return filesize;
        }

        public void setFilesize(Long filesize) {
            this.filesize = filesize;
        }

        public Boolean getNoNeedThumb() {
            return noNeedThumb;
        }

        public void setNoNeedThumb(Boolean noNeedThumb) {
            this.noNeedThumb = noNeedThumb;
        }

        public String getAeskey() {
            return aeskey;
        }

        public void setAeskey(String aeskey) {
            this.aeskey = aeskey;
        }

        public BaseInfo getBaseInfo() {
            return baseInfo;
        }

        public void setBaseInfo(BaseInfo baseInfo) {
            this.baseInfo = baseInfo;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class UploadMediaResponse {
        @JsonProperty("upload_full_url")
        private String uploadFullUrl;
        @JsonProperty("upload_param")
        private String uploadParam;
        private String filekey;
        @JsonProperty("media_id")
        private String mediaId;

        public String getUploadFullUrl() {
            return uploadFullUrl;
        }

        public void setUploadFullUrl(String uploadFullUrl) {
            this.uploadFullUrl = uploadFullUrl;
        }

        public String getUploadParam() {
            return uploadParam;
        }

        public void setUploadParam(String uploadParam) {
            this.uploadParam = uploadParam;
        }

        public String getFilekey() {
            return filekey;
        }

        public void setFilekey(String filekey) {
            this.filekey = filekey;
        }

        public String getMediaId() {
            return mediaId;
        }

        public void setMediaId(String mediaId) {
            this.mediaId = mediaId;
        }
    }

    public static class UploadResult {
        private final String filekey;
        private final String aeskeyHex;
        private final long fileSize;
        private final long fileSizeCiphertext;
        private final String downloadEncryptedQueryParam;

        public UploadResult(String filekey, String aeskeyHex, long fileSize, long fileSizeCiphertext, String downloadEncryptedQueryParam) {
            this.filekey = filekey;
            this.aeskeyHex = aeskeyHex;
            this.fileSize = fileSize;
            this.fileSizeCiphertext = fileSizeCiphertext;
            this.downloadEncryptedQueryParam = downloadEncryptedQueryParam;
        }

        public String getFilekey() {
            return filekey;
        }

        public String getAeskeyHex() {
            return aeskeyHex;
        }

        public long getFileSize() {
            return fileSize;
        }

        public long getFileSizeCiphertext() {
            return fileSizeCiphertext;
        }

        public String getDownloadEncryptedQueryParam() {
            return downloadEncryptedQueryParam;
        }
    }

    @FunctionalInterface
    public interface MessageHandler {
        void handle(WechatMessage message);
    }
}
