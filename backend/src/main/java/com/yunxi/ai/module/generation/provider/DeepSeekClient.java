package com.yunxi.ai.module.generation.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.module.ai.AiModel;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RequestCallback;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.ResponseExtractor;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class DeepSeekClient {

    private final DeepSeekProperties properties;
    private final ObjectMapper objectMapper;
    // 安全修复：显式设置超时，防止上游 AI 服务挂起导致 Tomcat 线程被长期占用
    private final RestTemplate restTemplate;

    public DeepSeekClient(DeepSeekProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);   // 5s 连接超时
        factory.setReadTimeout(60000);     // 60s 读超时（SSE 流式可能较慢，但仍需上限）
        this.restTemplate = new RestTemplate(factory);
    }

    public AiCompletion chat(AiModel model, String prompt) {
        String apiKey = apiKey(model);
        if (!StringUtils.hasText(apiKey)) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型 API Key 未配置");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.set("Authorization", "Bearer " + bearerToken(apiKey));

        Map<String, Object> request = new LinkedHashMap<String, Object>();
        request.put("model", model.getModelName());
        request.put("messages", messages(model, prompt));
        request.put("stream", false);
        if (model.getTemperature() != null) {
            request.put("temperature", model.getTemperature());
        }
        if (model.getMaxTokens() != null) {
            request.put("max_tokens", model.getMaxTokens());
        }

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    endpoint(model),
                    new HttpEntity<Map<String, Object>>(request, headers),
                    String.class
            );
            return parseResponse(response.getBody(), model.getModelName());
        } catch (RestClientResponseException ex) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, providerErrorMessage(ex, model));
        } catch (ResourceAccessException ex) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型接口连接失败，请检查 Base URL 或网络");
        }
    }

    public AiCompletion streamChat(AiModel model, String prompt, TextChunkHandler handler) {
        String apiKey = apiKey(model);
        if (!StringUtils.hasText(apiKey)) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型 API Key 未配置");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.TEXT_EVENT_STREAM));
        headers.set("Authorization", "Bearer " + bearerToken(apiKey));

        Map<String, Object> request = new LinkedHashMap<String, Object>();
        request.put("model", model.getModelName());
        request.put("messages", messages(model, prompt));
        request.put("stream", true);
        if (model.getTemperature() != null) {
            request.put("temperature", model.getTemperature());
        }
        if (model.getMaxTokens() != null) {
            request.put("max_tokens", model.getMaxTokens());
        }

        StringBuilder content = new StringBuilder();
        RequestCallback requestCallback = httpRequest -> {
            headers.forEach((name, values) -> values.forEach(value -> httpRequest.getHeaders().add(name, value)));
            objectMapper.writeValue(httpRequest.getBody(), request);
        };
        ResponseExtractor<Void> responseExtractor = response -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.getBody(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String value = line.trim();
                    if (!value.startsWith("data:")) {
                        continue;
                    }
                    String data = value.substring(5).trim();
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    String chunk = streamContent(data);
                    if (chunk.isEmpty()) {
                        continue;
                    }
                    content.append(chunk);
                    try {
                        handler.onChunk(chunk);
                    } catch (Exception ex) {
                        throw new IllegalStateException(ex);
                    }
                }
            }
            return null;
        };

        try {
            restTemplate.execute(endpoint(model), HttpMethod.POST, requestCallback, responseExtractor);
            if (!StringUtils.hasText(content.toString())) {
                throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型返回内容为空");
            }
            return new AiCompletion(content.toString(), model.getModelName(), Math.max(1, content.length() / 2));
        } catch (BusinessException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, providerErrorMessage(ex, model));
        } catch (ResourceAccessException ex) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型接口连接失败，请检查 Base URL 或网络");
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型流式返回解析失败");
        }
    }

    private String apiKey(AiModel model) {
        if (model != null && StringUtils.hasText(model.getApiKey())) {
            return model.getApiKey();
        }
        if (model != null && StringUtils.hasText(model.getApiKeyEnv())) {
            String value = System.getenv(model.getApiKeyEnv().trim());
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return isDeepSeek(model) ? properties.getApiKey() : "";
    }

    private List<Map<String, String>> messages(AiModel model, String prompt) {
        List<Map<String, String>> messages = new ArrayList<Map<String, String>>();
        if (model != null && StringUtils.hasText(model.getSystemPrompt())) {
            Map<String, String> systemMessage = new LinkedHashMap<String, String>();
            systemMessage.put("role", "system");
            systemMessage.put("content", model.getSystemPrompt().trim());
            messages.add(systemMessage);
        }
        Map<String, String> userMessage = new LinkedHashMap<String, String>();
        userMessage.put("role", "user");
        userMessage.put("content", prompt == null ? "" : prompt);
        messages.add(userMessage);
        return messages;
    }

    private String endpoint(AiModel model) {
        String baseUrl = StringUtils.hasText(model.getBaseUrl()) ? model.getBaseUrl() : defaultBaseUrl(model);
        // 安全修复：SSRF 防护 - baseUrl 必须是 https/http 公网地址，防 admin 配置内网地址作扫描器
        if (!isPublicHttpUrl(baseUrl)) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型 Base URL 必须为公网 http(s) 地址");
        }
        String normalized = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        if (normalized.endsWith("/chat/completions")) {
            return normalized;
        }
        return normalized + "/chat/completions";
    }

    /**
     * 安全修复：校验 baseUrl 仅使用 http/https 协议且目标主机为公网地址。
     * ponytail: 与 ArticleContentFetcher.isPublicHttpUrl 同源逻辑，未抽公共工具避免引入新依赖。
     * 升级路径：如有多处复用需求，可抽到 common.security 包。
     */
    private boolean isPublicHttpUrl(String urlValue) {
        if (!StringUtils.hasText(urlValue)) {
            return false;
        }
        try {
            java.net.URL url = new java.net.URL(urlValue);
            String protocol = url.getProtocol();
            if (!"http".equalsIgnoreCase(protocol) && !"https".equalsIgnoreCase(protocol)) {
                return false;
            }
            String host = url.getHost();
            if (!StringUtils.hasText(host)) {
                return false;
            }
            java.net.InetAddress[] addresses = java.net.InetAddress.getAllByName(host);
            for (java.net.InetAddress addr : addresses) {
                if (addr.isLoopbackAddress()
                        || addr.isAnyLocalAddress()
                        || addr.isLinkLocalAddress()
                        || addr.isSiteLocalAddress()
                        || addr.isMulticastAddress()) {
                    return false;
                }
            }
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private String bearerToken(String apiKey) {
        String token = apiKey == null ? "" : apiKey.trim();
        if (token.toLowerCase().startsWith("bearer ")) {
            return token.substring(7).trim();
        }
        return token;
    }

    private AiCompletion parseResponse(String body, String fallbackModelName) {
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.size() == 0) {
                throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型返回内容为空");
            }
            String content = choices.get(0).path("message").path("content").asText("");
            if (!StringUtils.hasText(content)) {
                throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型返回内容为空");
            }
            String modelName = root.path("model").asText(fallbackModelName);
            int tokenUsage = root.path("usage").path("total_tokens").asInt(0);
            return new AiCompletion(content, modelName, Math.max(tokenUsage, 1));
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型返回解析失败");
        }
    }

    private String streamContent(String data) {
        try {
            JsonNode root = objectMapper.readTree(data);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.size() == 0) {
                return "";
            }
            JsonNode choice = choices.get(0);
            String content = choice.path("delta").path("content").asText("");
            if (!content.isEmpty()) {
                return content;
            }
            return choice.path("message").path("content").asText("");
        } catch (Exception ignored) {
            return "";
        }
    }

    private String providerErrorMessage(RestClientResponseException ex, AiModel model) {
        int status = ex.getRawStatusCode();
        if (status == 401 || status == 403) {
            return "AI 模型密钥无效或账号无调用权限";
        }
        if (status == 404) {
            return "AI 模型接口地址或模型名不存在，请检查 Base URL：" + endpoint(model) + "，模型名：" + model.getModelName();
        }
        if (status == 429) {
            return "AI 模型调用频率受限或额度不足";
        }
        if (status == 400) {
            String message = providerResponseMessage(ex.getResponseBodyAsString());
            return StringUtils.hasText(message) ? "AI 模型请求参数错误：" + message : "AI 模型请求参数错误";
        }
        String message = providerResponseMessage(ex.getResponseBodyAsString());
        return StringUtils.hasText(message) ? "AI 模型调用失败：" + message : "AI 模型调用失败，状态码 " + status;
    }

    private String providerResponseMessage(String body) {
        if (!StringUtils.hasText(body)) {
            return "";
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode error = root.path("error");
            if (error.isTextual()) {
                return error.asText("");
            }
            String message = error.path("message").asText("");
            if (StringUtils.hasText(message)) {
                return message;
            }
            return root.path("message").asText("");
        } catch (Exception ignored) {
            return "";
        }
    }

    private boolean isDeepSeek(AiModel model) {
        return model != null && "DEEPSEEK".equalsIgnoreCase(model.getProvider());
    }

    private String defaultBaseUrl(AiModel model) {
        if (model != null && "DOUBAO".equalsIgnoreCase(model.getProvider())) {
            return "https://ark.cn-beijing.volces.com/api/v3";
        }
        if (model != null && "XIAOMI".equalsIgnoreCase(model.getProvider())) {
            return "https://api.xiaomimimo.com/v1";
        }
        return properties.getDefaultBaseUrl();
    }
}
