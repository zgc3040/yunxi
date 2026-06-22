package com.yunxi.one.wechat.ilink;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.common.api.BusinessException;
import static com.yunxi.one.common.util.StringUtils.blankToNull;
import com.yunxi.one.wechat.ilink.dto.WechatILinkDtos;
import static com.yunxi.one.wechat.ilink.WechatILinkCrypto.decryptAes;
import static com.yunxi.one.wechat.ilink.WechatILinkCrypto.encryptAes;
import static com.yunxi.one.wechat.ilink.WechatILinkCrypto.generateAesKey;
import static com.yunxi.one.wechat.ilink.WechatILinkCrypto.md5Hex;
import static com.yunxi.one.wechat.ilink.WechatILinkCrypto.md5HexBytes;
import static com.yunxi.one.wechat.ilink.WechatILinkCrypto.sha256Hex;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class WechatILinkClient {

    private static final Logger log = LoggerFactory.getLogger(WechatILinkClient.class);
    private static final String QR_ENDPOINT = "/ilink/bot/get_bot_qrcode";
    private static final String QR_STATUS_ENDPOINT = "/ilink/bot/get_qrcode_status";
    private static final String GET_UPDATES_ENDPOINT = "/ilink/bot/getupdates";
    private static final String SEND_MESSAGE_ENDPOINT = "/ilink/bot/sendmessage";
    private static final String GET_CONFIG_ENDPOINT = "/ilink/bot/getconfig";
    private static final String SEND_TYPING_ENDPOINT = "/ilink/bot/sendtyping";
    private static final String GET_UPLOAD_URL_ENDPOINT = "/ilink/bot/getuploadurl";
    private static final int MAX_RETRIES = 3;
    private static final int MESSAGE_ITEM_TEXT = 1;
    private static final int TYPING_START = 1;
    private static final int TYPING_STOP = 2;
    private static final long TYPING_KEEPALIVE_MILLIS = 5000L;
    private static final long TYPING_TICKET_TTL_MILLIS = Duration.ofHours(23).toMillis();

    private final AuthProperties.WechatILink properties;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;
    private final RestTemplate restTemplate;
    private final ExecutorService pollingExecutor = Executors.newCachedThreadPool();
    private final Map<String, Long> localMessageDedup = new ConcurrentHashMap<>();
    private final Map<String, CachedTypingTicket> typingTicketCache = new ConcurrentHashMap<>();

    public WechatILinkClient(AuthProperties authProperties, ObjectMapper objectMapper,
                             StringRedisTemplate redisTemplate) {
        this.properties = authProperties.getWechatIlink();
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
        this.restTemplate = new RestTemplate(requestFactory(properties));
        this.restTemplate.getMessageConverters().stream()
                .filter(org.springframework.http.converter.StringHttpMessageConverter.class::isInstance)
                .map(org.springframework.http.converter.StringHttpMessageConverter.class::cast)
                .forEach(c -> c.setDefaultCharset(StandardCharsets.UTF_8));
    }

    public WechatILinkDtos.GenerateBindQrcodeResponse generateBindQrcode() {
        WechatILinkDtos.GenerateBindQrcodeRequest request = new WechatILinkDtos.GenerateBindQrcodeRequest();
        request.setLocalTokenList(List.of());
        String endpoint = QR_ENDPOINT + "?bot_type=" + urlEncode(properties.getBotType());
        return post(endpoint, request, null, WechatILinkDtos.GenerateBindQrcodeResponse.class,
                "generate iLink QR code", false);
    }

    public WechatILinkDtos.QrcodeStatusResponse getQrcodeStatus(String ticket) {
        String endpoint = QR_STATUS_ENDPOINT + "?qrcode=" + urlEncode(ticket);
        return get(endpoint, WechatILinkDtos.QrcodeStatusResponse.class, "query iLink QR status");
    }

    public WechatILinkLongPollingHandle startLongPolling(String botToken,
                                                         WechatILinkDtos.MessageHandler messageHandler) {
        AtomicBoolean running = new AtomicBoolean(true);
        Future<?> future = pollingExecutor.submit(() -> runPollingLoop(botToken, running, messageHandler));
        return new WechatILinkLongPollingHandle(running, future);
    }

    public void sendTextMessage(String botToken, String openid, String content) {
        sendTextMessage(botToken, openid, content, null);
    }

    public void sendTextMessage(String botToken, String openid, String content, String contextToken) {
        WechatILinkDtos.TextItem textItem = new WechatILinkDtos.TextItem();
        textItem.setText(content);
        WechatILinkDtos.MessageItem item = new WechatILinkDtos.MessageItem();
        item.setType(MESSAGE_ITEM_TEXT);
        item.setTextItem(textItem);

        WechatILinkDtos.OutboundMessage message = new WechatILinkDtos.OutboundMessage();
        message.setToUserId(openid);
        message.setClientId("yunxi-" + UUID.randomUUID());
        message.setContextToken(contextToken);
        message.setItemList(List.of(item));

        WechatILinkDtos.SendMessageRequest request = new WechatILinkDtos.SendMessageRequest();
        request.setMsg(message);
        request.setBaseInfo(baseInfo());
        post(SEND_MESSAGE_ENDPOINT, request, botToken, Void.class, "send iLink text message", true);
        log.info("Sent WeChat iLink text message to={}, contentLength={}",
                openid, content == null ? 0 : content.length());
    }

    private static final String CDN_BASE_URL = "https://novac2c.cdn.weixin.qq.com/c2c";

    /**
     * Upload image bytes to iLink CDN.
     * New flow: getUploadUrl returns upload_param, then POST encrypted data to CDN.
     */
    public WechatILinkDtos.UploadResult uploadImage(String botToken, String openid, byte[] imageBytes) {
        try {
            byte[] aesKey = generateAesKey();
            String aeskeyHex = HexFormat.of().formatHex(aesKey);
            byte[] encrypted = encryptAes(imageBytes, aesKey);
            String filekey = "yunxi-" + UUID.randomUUID();

            // Step 1: Get upload_param from iLink API
            WechatILinkDtos.GetUploadUrlRequest uploadReq = new WechatILinkDtos.GetUploadUrlRequest();
            uploadReq.setFilekey(filekey);
            uploadReq.setMediaType(1); // 1 = IMAGE (per OpenClaw source: UploadMediaType.IMAGE = 1)
            uploadReq.setToUserId(openid);
            uploadReq.setRawsize((long) imageBytes.length);
            uploadReq.setFilesize((long) encrypted.length);
            uploadReq.setRawfilemd5(md5HexBytes(imageBytes));
            uploadReq.setNoNeedThumb(true);
            uploadReq.setAeskey(aeskeyHex);
            uploadReq.setBaseInfo(baseInfo());

            WechatILinkDtos.UploadMediaResponse uploadResp = post(GET_UPLOAD_URL_ENDPOINT, uploadReq, botToken,
                    WechatILinkDtos.UploadMediaResponse.class, "get iLink upload URL", true);

            String uploadParam = uploadResp.getUploadParam();
            if (uploadParam == null || uploadParam.isBlank()) {
                log.warn("iLink getUploadUrl returned no upload_param");
                throw new BusinessException(50240, "iLink 上传参数为空");
            }
            log.info("iLink upload_param received, length={}", uploadParam.length());

            // Step 2: POST encrypted data to CDN
            String cdnUrl = CDN_BASE_URL + "/upload?encrypted_query_param=" +
                    java.net.URLEncoder.encode(uploadParam, java.nio.charset.StandardCharsets.UTF_8) +
                    "&filekey=" + java.net.URLEncoder.encode(filekey, java.nio.charset.StandardCharsets.UTF_8);

            org.springframework.http.HttpHeaders cdnHeaders = new org.springframework.http.HttpHeaders();
            cdnHeaders.setContentType(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM);
            org.springframework.http.HttpEntity<byte[]> cdnEntity = new org.springframework.http.HttpEntity<>(encrypted, cdnHeaders);
            org.springframework.http.ResponseEntity<String> cdnResponse = restTemplate.exchange(
                    URI.create(cdnUrl), org.springframework.http.HttpMethod.POST, cdnEntity, String.class);

            // Step 3: Extract download param from response header
            String downloadEncryptedQueryParam = cdnResponse.getHeaders().getFirst("x-encrypted-param");
            if (downloadEncryptedQueryParam == null || downloadEncryptedQueryParam.isBlank()) {
                log.warn("CDN upload response missing x-encrypted-param header, status={}", cdnResponse.getStatusCode());
                throw new BusinessException(50241, "CDN 上传返回缺少下载参数");
            }

            log.info("Uploaded iLink image: filekey={}, originalSize={}, encryptedSize={}, downloadParam={}",
                    filekey, imageBytes.length, encrypted.length,
                    downloadEncryptedQueryParam.length() > 50 ? downloadEncryptedQueryParam.substring(0, 50) + "..." : downloadEncryptedQueryParam);
            return new WechatILinkDtos.UploadResult(filekey, aeskeyHex, imageBytes.length, encrypted.length, downloadEncryptedQueryParam);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to upload iLink image: {}", e.getMessage(), e);
            throw new BusinessException(50241, "上传图片到 iLink 失败: " + e.getMessage());
        }
    }

    private static final int MESSAGE_ITEM_IMAGE = 2;

    /**
     * Send an image message via iLink. The image must be uploaded first via uploadImage.
     */
    public void sendImageMessage(String botToken, String openid, WechatILinkDtos.UploadResult uploadResult,
                                 String contextToken) {
        // Build CDNMedia with encrypt_query_param, aes_key (base64), encrypt_type
        WechatILinkDtos.CDNMedia media = new WechatILinkDtos.CDNMedia();
        media.setEncryptQueryParam(uploadResult.getDownloadEncryptedQueryParam());
        // AES key: OpenClaw does Buffer.from(hexString).toString("base64") = base64 of UTF-8 bytes of hex string
        media.setAesKey(java.util.Base64.getEncoder().encodeToString(
                uploadResult.getAeskeyHex().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        media.setEncryptType(1);

        WechatILinkDtos.ImageItem imageItem = new WechatILinkDtos.ImageItem();
        imageItem.setMedia(media);
        imageItem.setMidSize(uploadResult.getFileSizeCiphertext());
        imageItem.setHdSize(uploadResult.getFileSizeCiphertext());

        WechatILinkDtos.MessageItem item = new WechatILinkDtos.MessageItem();
        item.setType(MESSAGE_ITEM_IMAGE);
        item.setImageItem(imageItem);

        WechatILinkDtos.OutboundMessage message = new WechatILinkDtos.OutboundMessage();
        message.setToUserId(openid);
        message.setClientId("yunxi-" + UUID.randomUUID());
        message.setContextToken(contextToken);
        message.setItemList(List.of(item));

        WechatILinkDtos.SendMessageRequest request = new WechatILinkDtos.SendMessageRequest();
        request.setMsg(message);
        request.setBaseInfo(baseInfo());
        post(SEND_MESSAGE_ENDPOINT, request, botToken, Void.class, "send iLink image message", true);
        log.info("Sent WeChat iLink image message to={}, filekey={}, size={}",
                openid, uploadResult.getFilekey(), uploadResult.getFileSize());
    }

    public WechatILinkTypingHandle startTypingSession(String botToken, String ilinkUserId, String contextToken) {
        if (blankToNull(botToken) == null || blankToNull(ilinkUserId) == null) {
            return WechatILinkTypingHandle.NOOP;
        }
        boolean started = sendTypingQuietly(botToken, ilinkUserId, contextToken, TYPING_START);
        if (!started) {
            return WechatILinkTypingHandle.NOOP;
        }
        AtomicBoolean running = new AtomicBoolean(true);
        Future<?> future = pollingExecutor.submit(() -> {
            while (running.get() && !Thread.currentThread().isInterrupted()) {
                sleepQuietly(TYPING_KEEPALIVE_MILLIS);
                if (running.get()) {
                    sendTypingQuietly(botToken, ilinkUserId, contextToken, TYPING_START);
                }
            }
        });
        return new WechatILinkTypingHandle(running, future,
                () -> sendTypingQuietly(botToken, ilinkUserId, contextToken, TYPING_STOP));
    }

    public WechatILinkDtos.UploadMediaResponse uploadMedia(String botToken, String fileUrl) {
        String filekey = "yunxi-" + UUID.randomUUID();
        WechatILinkDtos.GetUploadUrlRequest request = new WechatILinkDtos.GetUploadUrlRequest();
        request.setFilekey(filekey);
        request.setMediaType(3);
        request.setRawsize(0L);
        request.setFilesize(0L);
        request.setRawfilemd5(md5Hex(fileUrl == null ? "" : fileUrl));
        request.setBaseInfo(baseInfo());
        WechatILinkDtos.UploadMediaResponse response = post(GET_UPLOAD_URL_ENDPOINT, request, botToken,
                WechatILinkDtos.UploadMediaResponse.class, "get iLink upload URL", true);
        if (response.getFilekey() == null) {
            response.setFilekey(filekey);
        }
        return response;
    }

    /**
     * Download and decrypt an image from the CDN.
     * Returns the decrypted image bytes, or null if the download fails.
     */
    public byte[] downloadAndDecryptImage(String botToken, String encryptQueryParam, String aeskeyHex) {
        return downloadAndDecryptMedia(encryptQueryParam, aeskeyHex, "image");
    }

    /**
     * Download and decrypt any media from the CDN (image, voice, video).
     * Returns the decrypted bytes, or null if the download fails.
     */
    public byte[] downloadAndDecryptMedia(String encryptQueryParam, String aeskeyHex, String label) {
        if (blankToNull(encryptQueryParam) == null || blankToNull(aeskeyHex) == null) {
            return null;
        }
        try {
            log.info("Downloading {}: encryptQueryParam={}...",
                    label,
                    encryptQueryParam.substring(0, Math.min(12, encryptQueryParam.length())));
            // Use CDN base URL for media download (from OpenClaw source)
            String cdnBaseUrl = "https://novac2c.cdn.weixin.qq.com/c2c";
            String downloadUrl = cdnBaseUrl + "/download?encrypted_query_param="
                    + java.net.URLEncoder.encode(encryptQueryParam, StandardCharsets.UTF_8);
            // CDN download does not need bot token authorization
            org.springframework.http.ResponseEntity<byte[]> response = restTemplate.exchange(
                    URI.create(downloadUrl),
                    org.springframework.http.HttpMethod.GET,
                    null,
                    byte[].class);
            byte[] encrypted = response.getBody();
            if (encrypted == null || encrypted.length == 0) {
                log.warn("Downloaded empty encrypted {} data", label);
                return null;
            }
            log.info("Downloaded encrypted {}: {} bytes, decrypting", label, encrypted.length);
            byte[] decrypted = decryptAes(encrypted, aeskeyHex);
            log.info("Decrypted {}: {} bytes", label, decrypted.length);
            return decrypted;
        } catch (Exception e) {
            log.error("Failed to download/decrypt {}: {}", label, e.getMessage(), e);
            return null;
        }
    }

    private boolean sendTypingQuietly(String botToken, String ilinkUserId, String contextToken, int status) {
        try {
            sendTyping(botToken, ilinkUserId, contextToken, status);
            return true;
        } catch (Exception exception) {
            log.warn("WeChat iLink typing status={} failed for user={}: {}", status, ilinkUserId,
                    exception.getMessage());
            return false;
        }
    }

    private void sendTyping(String botToken, String ilinkUserId, String contextToken, int status) {
        String typingTicket = resolveTypingTicket(botToken, ilinkUserId, contextToken);
        WechatILinkDtos.SendTypingRequest request = new WechatILinkDtos.SendTypingRequest();
        request.setIlinkUserId(ilinkUserId);
        request.setTypingTicket(typingTicket);
        request.setStatus(status);
        request.setBaseInfo(baseInfo());
        post(SEND_TYPING_ENDPOINT, request, botToken, Void.class, "send iLink typing status", true);
        log.info("Sent WeChat iLink typing status={} to={}", status, ilinkUserId);
    }

    private String resolveTypingTicket(String botToken, String ilinkUserId, String contextToken) {
        String cacheKey = typingTicketCacheKey(botToken, ilinkUserId);
        CachedTypingTicket cached = typingTicketCache.get(cacheKey);
        if (cached != null && cached.isValid()) {
            return cached.value();
        }

        WechatILinkDtos.GetConfigRequest request = new WechatILinkDtos.GetConfigRequest();
        request.setIlinkUserId(ilinkUserId);
        request.setContextToken(blankToNull(contextToken));
        request.setBaseInfo(baseInfo());
        WechatILinkDtos.GetConfigResponse response = post(GET_CONFIG_ENDPOINT, request, botToken,
                WechatILinkDtos.GetConfigResponse.class, "get iLink typing config", true);
        if (response == null || blankToNull(response.getTypingTicket()) == null) {
            throw new BusinessException(50230, "获取 iLink 打字配置返回空ticket");
        }
        String typingTicket = response.getTypingTicket().trim();
        typingTicketCache.put(cacheKey,
                new CachedTypingTicket(typingTicket, System.currentTimeMillis() + TYPING_TICKET_TTL_MILLIS));
        return typingTicket;
    }

    private void runPollingLoop(String botToken, AtomicBoolean running, WechatILinkDtos.MessageHandler handler) {
        String syncBuffer = "";
        long backoffMillis = 1000L;
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                WechatILinkDtos.GetUpdatesRequest request = new WechatILinkDtos.GetUpdatesRequest();
                request.setGetUpdatesBuf(syncBuffer);
                request.setBaseInfo(baseInfo());
                WechatILinkDtos.GetUpdatesResponse response = post(GET_UPDATES_ENDPOINT, request, botToken,
                        WechatILinkDtos.GetUpdatesResponse.class, "long poll iLink messages", true);
                if (response.getGetUpdatesBuf() != null) {
                    syncBuffer = response.getGetUpdatesBuf();
                }
                if (response.getMsgs() != null) {
                    if (!response.getMsgs().isEmpty()) {
                        log.info("WeChat iLink getupdates received {} message(s)", response.getMsgs().size());
                    }
                    for (WechatILinkDtos.WechatMessage message : response.getMsgs()) {
                        if (message != null && markMessageIfFirstSeen(resolveMessageIdentity(message))) {
                            handler.handle(message);
                        }
                    }
                }
                backoffMillis = 1000L;
            } catch (WechatILinkTokenExpiredException exception) {
                running.set(false);
                log.warn("WeChat iLink long polling stopped because bot token expired");
                throw exception;
            } catch (Exception exception) {
                log.warn("WeChat iLink long polling failed, will retry in {} ms: {}", backoffMillis,
                        exception.getMessage());
                sleepQuietly(backoffMillis);
                backoffMillis = Math.min(backoffMillis * 2, 30_000L);
            }
        }
    }

    private boolean markMessageIfFirstSeen(String msgId) {
        if (msgId == null || msgId.isBlank()) {
            return true;
        }
        String key = "wechat:ilink:msg:" + msgId.trim();
        try {
            Boolean success = redisTemplate.opsForValue()
                    .setIfAbsent(key, "1", Duration.ofSeconds(properties.getMessageDedupTtlSeconds()));
            return Boolean.TRUE.equals(success);
        } catch (RuntimeException exception) {
            return markLocalMessageIfFirstSeen(key);
        }
    }

    private boolean markLocalMessageIfFirstSeen(String key) {
        long now = System.currentTimeMillis();
        long ttlMillis = Math.max(1, properties.getMessageDedupTtlSeconds()) * 1000L;
        localMessageDedup.entrySet().removeIf(entry -> now - entry.getValue() > ttlMillis);
        return localMessageDedup.putIfAbsent(key, now) == null;
    }

    private String resolveMessageIdentity(WechatILinkDtos.WechatMessage message) {
        if (message.getMsgId() != null && !message.getMsgId().isBlank()) {
            return message.getMsgId();
        }
        try {
            return "ilink_" + sha256Hex(objectMapper.writeValueAsString(message)).substring(0, 32);
        } catch (JsonProcessingException exception) {
            String source = String.join("|",
                    safe(message.getFromUserId()),
                    safe(message.getToUserId()),
                    safe(message.getContextToken()),
                    String.valueOf(message.getCreateTimeMs()));
            return "ilink_" + sha256Hex(source).substring(0, 32);
        }
    }

    private <T> T get(String endpoint, Class<T> responseType, String label) {
        return exchange("GET", endpoint, null, null, responseType, label, false);
    }

    private <T> T post(String endpoint, Object body, String token, Class<T> responseType, String label,
                       boolean tokenRequired) {
        return exchange("POST", endpoint, body, token, responseType, label, tokenRequired);
    }

    private <T> T exchange(String method, String endpoint, Object body, String token, Class<T> responseType,
                           String label, boolean tokenRequired) {
        int attempt = 0;
        while (true) {
            attempt++;
            try {
                org.springframework.http.HttpHeaders headers = headers(token);
                String jsonBody = body == null ? null : toJson(body);
                org.springframework.http.HttpEntity<String> entity = new org.springframework.http.HttpEntity<>(jsonBody, headers);
                org.springframework.http.ResponseEntity<String> response = restTemplate.exchange(
                        trimSlash(properties.getBaseUrl()) + endpoint,
                        org.springframework.http.HttpMethod.valueOf(method),
                        entity,
                        String.class);
                if (responseType == Void.class) {
                    return null;
                }
                String responseBody = response.getBody();
                if (label.contains("upload URL")) {
                    log.info("iLink {} raw response: {}", label, responseBody);
                }
                return objectMapper.readValue(responseBody == null ? "{}" : responseBody, responseType);
            } catch (RestClientResponseException exception) {
                if (tokenRequired && isTokenExpired(exception)) {
                    throw new WechatILinkTokenExpiredException("WeChat iLink bot token expired");
                }
                if (!isRetryableStatus(exception.getStatusCode()) || attempt >= MAX_RETRIES) {
                    String msg = label.contains("QR code") || label.contains("二维码")
                            ? "微信服务请求失败，请稍后重试"
                            : label + " 失败: HTTP " + exception.getStatusCode().value();
                    throw new BusinessException(50220, msg);
                }
                sleepQuietly(retryDelay(attempt));
            } catch (ResourceAccessException exception) {
                if (attempt >= MAX_RETRIES) {
                    String message = label.contains("QR code") || label.contains("二维码")
                            ? "微信服务连接超时，请稍后重试"
                            : "网络请求超时，请稍后重试";
                    throw new BusinessException(50221, message);
                }
                sleepQuietly(retryDelay(attempt));
            } catch (JsonProcessingException exception) {
                throw new BusinessException(50222, label + " 响应解析失败");
            }
        }
    }

    private org.springframework.http.HttpHeaders headers(String token) {
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        headers.set("iLink-App-Id", blankToNull(properties.getAppId()) == null ? "bot" : properties.getAppId().trim());
        headers.set("iLink-App-ClientVersion", String.valueOf(properties.getAppClientVersion()));
        if (token != null && !token.isBlank()) {
            headers.set("AuthorizationType", "ilink_bot_token");
            headers.setBearerAuth(token.trim());
            headers.set("X-WECHAT-UIN", randomWechatUin());
        }
        return headers;
    }

    private WechatILinkDtos.BaseInfo baseInfo() {
        return new WechatILinkDtos.BaseInfo("0.1.0",
                blankToNull(properties.getBotAgent()) == null ? "YunxiOne/0.1.0" : properties.getBotAgent().trim());
    }

    private ClientHttpRequestFactory requestFactory(AuthProperties.WechatILink properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()));
        factory.setReadTimeout(Duration.ofSeconds(properties.getLongPollTimeoutSeconds()));
        String proxyHost = blankToNull(properties.getProxyHost());
        Integer proxyPort = properties.getProxyPort();
        if (proxyHost != null && proxyPort != null && proxyPort > 0) {
            factory.setProxy(new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyHost, proxyPort)));
        }
        return factory;
    }

    private boolean isTokenExpired(RestClientResponseException exception) {
        int status = exception.getStatusCode().value();
        String body = exception.getResponseBodyAsString();
        return status == 401 || status == 403 || body.contains("token") && body.contains("expired")
                || body.contains("errcode") && body.contains("-14");
    }

    private boolean isRetryableStatus(HttpStatusCode status) {
        return status.is5xxServerError() || status.value() == 429;
    }

    private String toJson(Object value) throws JsonProcessingException {
        return objectMapper.writeValueAsString(value);
    }

    private String trimSlash(String value) {
        if (value == null || value.isBlank()) {
            return "https://ilinkai.weixin.qq.com";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private String urlEncode(String value) {
        return java.net.URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private long retryDelay(int attempt) {
        return Math.min(1000L * (1L << Math.max(0, attempt - 1)), 8000L);
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private String randomWechatUin() {
        long value = System.currentTimeMillis() & 0xffffffffL;
        return Base64.getEncoder().encodeToString(String.valueOf(value).getBytes(StandardCharsets.UTF_8));
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String typingTicketCacheKey(String botToken, String ilinkUserId) {
        return sha256Hex(blankToNull(botToken) == null ? "" : botToken.trim()).substring(0, 16)
                + ":" + ilinkUserId.trim();
    }

    private record CachedTypingTicket(String value, long expiresAtMillis) {
        private boolean isValid() {
            return value != null && !value.isBlank() && System.currentTimeMillis() < expiresAtMillis;
        }
    }
}
