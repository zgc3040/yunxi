package com.yunxi.one.model;

import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.util.StringUtils;
import com.yunxi.one.model.dto.ChatModelRequest;
import com.yunxi.one.model.dto.ChatModelResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class OpenAiCompatibleModelClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleModelClient.class);
    private static final String FRIENDLY_FALLBACK = "服务暂时不可用，请稍后再试";
    private final AuthProperties.AiModel properties;
    private final RestTemplate restTemplate;
    private final JdbcTemplate jdbcTemplate;
    // ponnytail: multi-key round-robin — volatile list + AtomicInteger, no external dependency
    private volatile List<String> allKeys;
    private final AtomicInteger keyIndex = new AtomicInteger(0);

    public OpenAiCompatibleModelClient(AuthProperties authProperties, JdbcTemplate jdbcTemplate) {
        this.properties = authProperties.getAiModel();
        this.jdbcTemplate = jdbcTemplate;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()));
        factory.setReadTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()));
        this.restTemplate = new RestTemplate(factory);
        this.allKeys = buildKeyList(properties.getApiKey(), properties.getExtraApiKeys());
    }

    private static List<String> buildKeyList(String primaryKey, String extraKeys) {
        List<String> keys = new ArrayList<>();
        if (primaryKey != null && !primaryKey.isBlank()) keys.add(primaryKey.trim());
        if (extraKeys != null && !extraKeys.isBlank()) {
            for (String k : extraKeys.split(",")) {
                String trimmed = k.trim();
                if (!trimmed.isEmpty() && !trimmed.equals(primaryKey != null ? primaryKey.trim() : "")) {
                    keys.add(trimmed);
                }
            }
        }
        return keys;
    }

    /** 轮询选择下一个 API Key，用于单 Key 调用方。 */
    public String nextKey() {
        if (allKeys.isEmpty()) return properties.getApiKey();
        return allKeys.get(keyIndex.getAndIncrement() % allKeys.size());
    }

    /** 每 30 秒从 platform_config 刷新额外 Key 池，合并 env 配置 + DB 配置。 */
    @Scheduled(fixedRate = 30_000, initialDelay = 60_000)
    public void refreshKeysFromDb() {
        try {
            String dbExtra = jdbcTemplate.queryForObject(
                    "SELECT config_value FROM platform_config WHERE group_key='ai_model' AND config_key='extraApiKeys' LIMIT 1",
                    String.class);
            String envExtra = properties.getExtraApiKeys();
            String combined = (envExtra == null || envExtra.isBlank()) ? "" : envExtra;
            if (dbExtra != null && !dbExtra.isBlank()) {
                combined = combined.isEmpty() ? dbExtra : combined + "," + dbExtra;
            }
            List<String> newKeys = buildKeyList(properties.getApiKey(), combined);
            if (!newKeys.isEmpty()) {
                this.allKeys = newKeys;
            }
        } catch (Exception ignored) {
            // DB unavailable, keep current keys
        }
    }

    @PostConstruct
    public void logConfigurationState() {
        log.info("AI model config baseUrl={}, defaultModel={}, keyCount={}",
                properties.getBaseUrl(), properties.getDefaultModel(), allKeys.size());
    }

    public ChatModelResponse chat(ChatModelRequest request) {
        return chat(request, properties.getBaseUrl(), nextKey());
    }

    public ChatModelResponse chat(ChatModelRequest request, String baseUrl, String apiKey) {
        requireConfigured(apiKey);
        try {
            log.info("Calling AI model model={}, baseUrl={}, messages={}", request.getModel(),
                    baseUrl, request.getMessages() == null ? 0 : request.getMessages().size());
            return restTemplate.exchange(endpoint(baseUrl, "/v1/chat/completions"), HttpMethod.POST,
                    new HttpEntity<>(request, headers(apiKey)), ChatModelResponse.class).getBody();
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();
            log.warn("AI model HTTP failed status={}, body={}", status,
                    StringUtils.truncate(exception.getResponseBodyAsString(), 800));
            throw new BusinessException(50302, "Model service unavailable: HTTP " + status);
        } catch (ResourceAccessException exception) {
            log.warn("AI model network failed: {}", exception.getMessage());
            throw new BusinessException(50302, "Model service unavailable: network error");
        }
    }

    @SuppressWarnings("unchecked")
    public List<Double> embed(String text) {
        return embed(text, properties.getBaseUrl(), nextKey());
    }

    @SuppressWarnings("unchecked")
    public List<Double> embed(String text, String baseUrl, String apiKey) {
        requireConfigured(apiKey);
        Map<String, Object> request = Map.of("model", properties.getEmbeddingModel(), "input", text);
        try {
            Map<String, Object> response = restTemplate.exchange(endpoint(baseUrl, "/v1/embeddings"), HttpMethod.POST,
                    new HttpEntity<>(request, headers(apiKey)), Map.class).getBody();
            if (response == null || !(response.get("data") instanceof List<?> data) || data.isEmpty()) {
                return List.of();
            }
            Object first = data.get(0);
            if (first instanceof Map<?, ?> item && item.get("embedding") instanceof List<?> embedding) {
                return embedding.stream().filter(Number.class::isInstance)
                        .map(Number.class::cast).map(Number::doubleValue).toList();
            }
            return List.of();
        } catch (ResourceAccessException | RestClientResponseException exception) {
            return List.of();
        }
    }

    public String friendlyFallback() {
        return FRIENDLY_FALLBACK;
    }

    /**
     * Call MiMo ASR to transcribe audio.
     * @param audioDataUrl data URL like "data:audio/wav;base64,..."
     * @param modelKey the ASR model key (e.g. "mimo-v2.5-asr")
     * @param baseUrl the model API base URL
     * @param apiKey the model API key
     * @return transcription text, or null on failure
     */
    public String transcribeAudio(String audioDataUrl, String modelKey, String baseUrl, String apiKey) {
        requireConfigured(apiKey);
        try {
            Map<String, Object> inputAudio = new java.util.LinkedHashMap<>();
            inputAudio.put("type", "input_audio");
            inputAudio.put("input_audio", Map.of("data", audioDataUrl));
            Map<String, Object> userMsg = new java.util.LinkedHashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", java.util.List.of(inputAudio));
            Map<String, Object> request = new java.util.LinkedHashMap<>();
            request.put("model", modelKey);
            request.put("messages", java.util.List.of(userMsg));
            Map<String, Object> asrOptions = Map.of("language", "zh");
            request.put("asr_options", asrOptions);
            log.info("Calling ASR model={} for audio transcription", modelKey);
            Map response = restTemplate.exchange(endpoint(baseUrl, "/v1/chat/completions"), HttpMethod.POST,
                    new HttpEntity<>(request, headers(apiKey)), Map.class).getBody();
            if (response != null && response.get("choices") instanceof java.util.List<?> choices
                    && !choices.isEmpty()) {
                Object first = choices.get(0);
                if (first instanceof Map<?, ?> choice && choice.get("message") instanceof Map<?, ?> msg) {
                    Object content = msg.get("content");
                    if (content instanceof String text && !text.isBlank()) {
                        log.info("ASR transcription successful, length={}", text.length());
                        return text;
                    }
                    Object reasoning = msg.get("reasoning_content");
                    if (reasoning instanceof String rText && !rText.isBlank()) {
                        log.info("ASR transcription from reasoning_content, length={}", rText.length());
                        return rText;
                    }
                }
            }
            log.warn("ASR returned empty transcription");
            return null;
        } catch (Exception e) {
            log.warn("ASR failed: {}", e.getMessage());
            return null;
        }
    }

    private HttpHeaders headers(String apiKey) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey.trim());
        headers.set("api-key", apiKey.trim());
        return headers;
    }

    private String endpoint(String baseUrl, String path) {
        String url = baseUrl;
        if (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.endsWith("/v1") && path.startsWith("/v1/")) {
            return url + path.substring(3);
        }
        return url + path;
    }

    private void requireConfigured(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException(50300, "AI model API key is not configured");
        }
    }

}