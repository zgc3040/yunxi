package com.yunxi.ai.module.generation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.common.security.CurrentUser;
import com.yunxi.ai.module.ai.AiModel;
import com.yunxi.ai.module.ai.AiModelRepository;
import com.yunxi.ai.module.ai.AiTool;
import com.yunxi.ai.module.ai.AiToolRepository;
import com.yunxi.ai.module.generation.dto.GenerateRequest;
import com.yunxi.ai.module.generation.dto.GenerateResponse;
import com.yunxi.ai.module.generation.provider.AiCompletion;
import com.yunxi.ai.module.generation.provider.RoutingAiProvider;
import com.yunxi.ai.module.generation.provider.TextChunkHandler;
import com.yunxi.ai.module.user.UserAccount;
import com.yunxi.ai.module.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Service
public class AiGenerateService {
    private static final String LATEST_MESSAGE_TITLE_FIELD = "_latestMessageTitle";
    private static final ZoneId CHAT_TIME_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter CHAT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm");
    private static final String HUMANIZED_CREATION_REQUIREMENT = "去除AI味，尽量以真人的方式进行创作。";
    private static final String MARKDOWN_FORMAT_REQUIREMENT = "请使用 Markdown 格式输出。";
    private static final Set<String> SINGLE_RECORD_CHAT_TOOLS = new HashSet<String>(
            Arrays.asList("AI_GIRLFRIEND", "AI_BOYFRIEND")
    );
    // 安全修复：SSE 流式生成使用有界线程池，防并发用户耗尽线程
    // ponytail: 核心 8 + 队列 100 + 拒绝策略 AbortPolicy（触发 503 由前端兜底）
    // 升级路径：SSE 改用 WebFlux 响应式可彻底解决线程阻塞
    private static final ThreadPoolExecutor STREAM_EXECUTOR = new ThreadPoolExecutor(
            8, 8, 60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<Runnable>(100),
            new ThreadPoolExecutor.AbortPolicy()
    );

    private final AiToolRepository aiToolRepository;
    private final AiModelRepository aiModelRepository;
    private final UserRepository userRepository;
    private final GenerationRecordRepository generationRecordRepository;
    private final RoutingAiProvider aiProvider;
    private final PromptRenderer promptRenderer;
    private final ArticleContentFetcher articleContentFetcher;
    private final ObjectMapper objectMapper;
    private final String defaultModelCode;

    public AiGenerateService(AiToolRepository aiToolRepository,
                             AiModelRepository aiModelRepository,
                             UserRepository userRepository,
                             GenerationRecordRepository generationRecordRepository,
                             RoutingAiProvider aiProvider,
                             PromptRenderer promptRenderer,
                             ArticleContentFetcher articleContentFetcher,
                             ObjectMapper objectMapper,
                             @Value("${yunxi.ai.default-model-code:}") String defaultModelCode) {
        this.aiToolRepository = aiToolRepository;
        this.aiModelRepository = aiModelRepository;
        this.userRepository = userRepository;
        this.generationRecordRepository = generationRecordRepository;
        this.aiProvider = aiProvider;
        this.promptRenderer = promptRenderer;
        this.articleContentFetcher = articleContentFetcher;
        this.objectMapper = objectMapper;
        this.defaultModelCode = defaultModelCode;
    }

    public GenerateResponse generate(GenerateRequest request) {
        GenerateContext context = prepareGenerate(request);
        // 安全修复：非会员在生成前原子扣减次数，避免并发请求绕过限制
        // ponytail: 生成失败不回补次数（API 费用已产生），符合"按调用计费"惯例
        if (!isActiveMember(context.user)) {
            boolean consumed = userRepository.consumeGenerateCount(context.userId);
            if (!consumed) {
                generationRecordRepository.markFailed(context.recordId, "生成次数不足");
                throw new BusinessException(ErrorCode.GENERATE_COUNT_NOT_ENOUGH);
            }
        }

        try {
            AiCompletion completion = aiProvider.chat(context.model, context.prompt);
            String documentContent = completion.getContent() == null ? "" : completion.getContent();
            generationRecordRepository.markSuccess(context.recordId, documentContent, completion.getTokenUsage(), completion.getModelName());
            return new GenerateResponse(context.recordId, documentContent);
        } catch (BusinessException ex) {
            generationRecordRepository.markFailed(context.recordId, ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            generationRecordRepository.markFailed(context.recordId, ex.getMessage());
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED);
        }
    }

    public SseEmitter generateStream(GenerateRequest request) {
        SseEmitter emitter = new SseEmitter(180_000L);
        GenerateContext context = prepareGenerate(request);
        // 安全修复：非会员在生成前原子扣减次数，避免并发请求绕过限制
        if (!isActiveMember(context.user)) {
            boolean consumed = userRepository.consumeGenerateCount(context.userId);
            if (!consumed) {
                generationRecordRepository.markFailed(context.recordId, "生成次数不足");
                sendStreamError(emitter, ErrorCode.GENERATE_COUNT_NOT_ENOUGH.getMessage());
                return emitter;
            }
        }
        try {
            emitter.send(SseEmitter.event().name("record").data(context.recordId));
        } catch (IOException ex) {
            emitter.completeWithError(ex);
            return emitter;
        }

        try {
            STREAM_EXECUTOR.submit(() -> {
                StreamChunkBuffer buffer = new StreamChunkBuffer(emitter);
                try {
                    AiCompletion completion = aiProvider.streamChat(context.model, context.prompt, new TextChunkHandler() {
                        @Override
                        public void onChunk(String chunk) throws Exception {
                            buffer.append(chunk);
                        }
                    });
                    buffer.flush();
                    String documentContent = completion.getContent() == null ? "" : completion.getContent();
                    generationRecordRepository.markSuccess(context.recordId, documentContent, completion.getTokenUsage(), completion.getModelName());
                    emitter.send(SseEmitter.event().name("done").data(context.recordId));
                    emitter.complete();
                } catch (BusinessException ex) {
                    generationRecordRepository.markFailed(context.recordId, ex.getMessage());
                    sendStreamError(emitter, ex.getMessage());
                } catch (Exception ex) {
                    generationRecordRepository.markFailed(context.recordId, ex.getMessage());
                    sendStreamError(emitter, ErrorCode.AI_GENERATE_FAILED.getMessage());
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException ex) {
            // 队列满：触发 503 兜底，让前端重试
            generationRecordRepository.markFailed(context.recordId, "服务繁忙，请稍后重试");
            sendStreamError(emitter, "当前生成请求较多，请稍后重试");
        }
        return emitter;
    }

    private GenerateContext prepareGenerate(GenerateRequest request) {
        Long userId = CurrentUser.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        UserAccount user = userRepository.findById(userId);
        validateUserCanGenerate(user);

        String toolCode = request.getToolCode() == null ? "" : request.getToolCode().trim();
        AiTool tool = aiToolRepository.findEnabledByCode(toolCode);
        if (tool == null) {
            throw new BusinessException(ErrorCode.AI_TOOL_NOT_FOUND);
        }

        Map<String, Object> input = request.getInput();
        validateInput(tool, input);
        String inputJson = writeInputJson(input);
        Map<String, Object> promptInput = enrichLinkRewriteInput(tool, input);
        String prompt = promptRenderer.render(tool.getPromptTemplate(), promptInput);
        prompt = appendFetchedArticlePrompt(prompt, promptInput);
        prompt = appendLengthPrompt(prompt, promptInput);
        boolean singleRecordChatTool = isSingleRecordChatTool(tool);
        prompt = appendMarkdownFormatRequirement(prompt, singleRecordChatTool);
        prompt = appendHumanizedCreationRequirement(prompt, singleRecordChatTool);
        prompt = appendRoleChatTimeContext(prompt, singleRecordChatTool);
        String title = singleRecordChatTool ? extractLatestMessageTitle(tool, input) : extractTitle(tool, promptInput);
        AiModel model = resolveModel(tool);

        Long recordId = singleRecordChatTool
                ? generationRecordRepository.createOrReplacePending(userId, tool.getCode(), title, inputJson, prompt, model.getModelName())
                : generationRecordRepository.createPending(userId, tool.getCode(), title, inputJson, prompt, model.getModelName());
        return new GenerateContext(userId, user, prompt, model, recordId);
    }

    private AiModel resolveModel(AiTool tool) {
        AiModel model = null;
        if (StringUtils.hasText(tool.getModelCode())) {
            model = aiModelRepository.findEnabledByCode(tool.getModelCode());
        }
        if (model == null && StringUtils.hasText(defaultModelCode)) {
            model = aiModelRepository.findEnabledByCode(defaultModelCode.trim());
        }
        if (model == null) {
            model = aiModelRepository.findFirstEnabled();
        }
        if (model == null) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型未配置");
        }
        return model;
    }

    private void validateUserCanGenerate(UserAccount user) {
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        if (!isActiveMember(user) && (user.getRemainGenerateCount() == null || user.getRemainGenerateCount() <= 0)) {
            throw new BusinessException(ErrorCode.GENERATE_COUNT_NOT_ENOUGH);
        }
    }

    private boolean isActiveMember(UserAccount user) {
        return user != null && user.getIsMember() != null && user.getIsMember() == 1;
    }

    private String writeInputJson(Map<String, Object> input) {
        try {
            return objectMapper.writeValueAsString(input);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "输入内容格式错误");
        }
    }

    private Map<String, Object> enrichLinkRewriteInput(AiTool tool, Map<String, Object> input) {
        Map<String, Object> promptInput = new LinkedHashMap<String, Object>(input);
        if (!"LINK_REWRITE".equalsIgnoreCase(tool.getCode()) && !"LINK_FUSION".equalsIgnoreCase(tool.getCode())) {
            return promptInput;
        }
        String url = "";
        for (Object value : input.values()) {
            url = articleContentFetcher.firstUrl(value);
            if (StringUtils.hasText(url)) {
                break;
            }
        }
        if (!StringUtils.hasText(url)) {
            return promptInput;
        }
        FetchedArticle article = articleContentFetcher.fetch(url);
        promptInput.put("articleUrl", article.getUrl());
        promptInput.put("articleTitle", article.getTitle());
        promptInput.put("articleContent", article.getContent());
        return promptInput;
    }

    private String appendFetchedArticlePrompt(String prompt, Map<String, Object> input) {
        Object articleContent = input.get("articleContent");
        if (articleContent == null || !StringUtils.hasText(String.valueOf(articleContent))) {
            return prompt;
        }
        StringBuilder builder = new StringBuilder(prompt == null ? "" : prompt);
        builder.append("\n\n以下是系统已经从用户链接中抓取到的文章正文，请基于这段正文进行改写，不要声称无法访问链接。");
        Object articleTitle = input.get("articleTitle");
        Object articleUrl = input.get("articleUrl");
        if (articleTitle != null && StringUtils.hasText(String.valueOf(articleTitle))) {
            builder.append("\n标题：").append(articleTitle);
        }
        if (articleUrl != null && StringUtils.hasText(String.valueOf(articleUrl))) {
            builder.append("\n原文链接：").append(articleUrl);
        }
        builder.append("\n正文：\n").append(articleContent);
        return builder.toString();
    }

    private String appendLengthPrompt(String prompt, Map<String, Object> input) {
        Object length = input.get("length");
        if (length == null || !StringUtils.hasText(String.valueOf(length))) {
            return prompt;
        }
        String lengthValue = String.valueOf(length).trim();
        return (prompt == null ? "" : prompt)
                + "\n\n篇幅要求："
                + lengthValue
                + "。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。";
    }

    private String appendMarkdownFormatRequirement(String prompt, boolean roleChatTool) {
        if (roleChatTool) {
            return prompt;
        }
        String value = prompt == null ? "" : prompt;
        if (value.contains(MARKDOWN_FORMAT_REQUIREMENT)) {
            return value;
        }
        return value
                + "\n\n输出格式要求："
                + "\n1. " + MARKDOWN_FORMAT_REQUIREMENT
                + "\n2. 禁止使用一级标题 #；只使用二级或三级标题组织内容，例如：## 标题、### 小标题。"
                + "\n3. 标题必须单独占一行，# 后必须有一个空格；标题行只能包含标题本身，不能把正文放在标题同一行。"
                + "\n4. 标题内容控制在 30 个字以内；如果标题太长，请拆成短标题加正文段落。"
                + "\n5. 标题行后必须保留一个空行，段落之间也必须保留一个空行，避免整篇内容挤在同一段。"
                + "\n6. 不要把 ## 或 ### 插入正文句子中间；需要分段时请先换行，再输出标题。"
                + "\n7. 列表请使用「- 项目」或「1. 项目」格式，每个列表项单独占一行。"
                + "\n8. 不要整篇文章使用加粗；不要用 ** 包裹小标题或菜名。只有少量关键词可以使用 **关键词**，且必须成对闭合。"
                + "\n9. 不要输出 HTML 标签，只输出 Markdown 原文。";
    }

    private String appendHumanizedCreationRequirement(String prompt, boolean roleChatTool) {
        if (roleChatTool) {
            return prompt;
        }
        String value = prompt == null ? "" : prompt;
        if (value.contains(HUMANIZED_CREATION_REQUIREMENT)) {
            return value;
        }
        return value + "\n\n创作要求：" + HUMANIZED_CREATION_REQUIREMENT;
    }

    private String appendRoleChatTimeContext(String prompt, boolean roleChatTool) {
        if (!roleChatTool) {
            return prompt;
        }
        LocalDateTime now = LocalDateTime.now(CHAT_TIME_ZONE);
        return (prompt == null ? "" : prompt)
                + "\n\n沉浸式时间上下文：当前真实时间是"
                + now.format(CHAT_TIME_FORMATTER)
                + "，"
                + chineseWeekday(now.getDayOfWeek())
                + "，时区为中国标准时间。"
                + "请把这个时间当作你和用户此刻聊天的真实场景来使用。"
                + "当用户提到今天、明天、早上、中午、晚上、睡觉、吃饭、工作、上学、节日或问时间时，要结合这个时间自然回应；"
                + "不要生硬复述时间，除非用户明确询问。";
    }

    private String chineseWeekday(DayOfWeek dayOfWeek) {
        switch (dayOfWeek) {
            case MONDAY:
                return "星期一";
            case TUESDAY:
                return "星期二";
            case WEDNESDAY:
                return "星期三";
            case THURSDAY:
                return "星期四";
            case FRIDAY:
                return "星期五";
            case SATURDAY:
                return "星期六";
            case SUNDAY:
                return "星期日";
            default:
                return "";
        }
    }

    private void validateInput(AiTool tool, Map<String, Object> input) {
        if (input == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "输入内容不能为空");
        }
        JsonNode schema = parseSchema(tool.getInputSchema());
        if (!schema.isArray()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "工具表单配置必须是数组");
        }
        for (JsonNode field : schema) {
            String fieldName = text(field, "field");
            if (!StringUtils.hasText(fieldName)) {
                continue;
            }
            String label = StringUtils.hasText(text(field, "label")) ? text(field, "label") : fieldName;
            Object value = input.get(fieldName);
            String textValue = value == null ? "" : String.valueOf(value).trim();
            boolean required = field.has("required") && field.get("required").asBoolean(false);
            if (required && !StringUtils.hasText(textValue)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "请填写" + label);
            }
            if (!StringUtils.hasText(textValue)) {
                continue;
            }
            String type = text(field, "type");
            if ("number".equals(type)) {
                try {
                    Double.parseDouble(textValue);
                } catch (NumberFormatException ex) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, label + "必须是数字");
                }
            }
        }
    }

    private JsonNode parseSchema(String inputSchema) {
        if (!StringUtils.hasText(inputSchema)) {
            return objectMapper.createArrayNode();
        }
        try {
            return objectMapper.readTree(inputSchema);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "工具表单配置解析失败");
        }
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        return value == null || value.isNull() ? "" : value.asText();
    }

    private String extractTitle(AiTool tool, Map<String, Object> input) {
        Object title = input.get("title");
        if (title == null) {
            title = input.get("topic");
        }
        if (title == null) {
            title = input.get("content");
        }
        String value = title == null ? tool.getName() : String.valueOf(title).trim();
        if (!StringUtils.hasText(value)) {
            value = tool.getName();
        }
        return value.length() > 100 ? value.substring(0, 100) : value;
    }

    private String extractLatestMessageTitle(AiTool tool, Map<String, Object> input) {
        Object latestMessageTitle = input.get(LATEST_MESSAGE_TITLE_FIELD);
        if (latestMessageTitle != null) {
            String value = String.valueOf(latestMessageTitle).trim();
            if (StringUtils.hasText(value)) {
                return truncateTitle(value);
            }
        }

        Object content = input.get("content");
        String latestUserMessage = extractLatestUserMessage(content == null ? "" : String.valueOf(content));
        if (StringUtils.hasText(latestUserMessage)) {
            return truncateTitle(latestUserMessage);
        }

        return extractTitle(tool, input);
    }

    private String extractLatestUserMessage(String content) {
        if (!StringUtils.hasText(content)) {
            return "";
        }
        String latest = "";
        String[] lines = content.replace("\r\n", "\n").replace("\r", "\n").split("\n");
        for (String line : lines) {
            String value = line == null ? "" : line.trim();
            if (value.startsWith("用户：") || value.startsWith("用户:")) {
                latest = value.substring(value.indexOf(value.startsWith("用户：") ? "：" : ":") + 1).trim();
            }
        }
        return latest;
    }

    private String truncateTitle(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return value.length() > 100 ? value.substring(0, 100) : value;
    }

    private boolean isSingleRecordChatTool(AiTool tool) {
        if (tool == null) {
            return false;
        }
        String toolCode = tool.getCode();
        if (toolCode != null && SINGLE_RECORD_CHAT_TOOLS.contains(toolCode.toUpperCase())) {
            return true;
        }
        String name = tool.getName();
        return "AI女友".equals(name) || "AI男友".equals(name);
    }

    private static class GenerateContext {
        private final Long userId;
        private final UserAccount user;
        private final String prompt;
        private final AiModel model;
        private final Long recordId;

        private GenerateContext(Long userId, UserAccount user, String prompt, AiModel model, Long recordId) {
            this.userId = userId;
            this.user = user;
            this.prompt = prompt;
            this.model = model;
            this.recordId = recordId;
        }
    }

    private void sendStreamError(SseEmitter emitter, String message) {
        try {
            emitter.send(SseEmitter.event().name("error").data(StringUtils.hasText(message) ? message : ErrorCode.AI_GENERATE_FAILED.getMessage()));
            emitter.complete();
        } catch (IOException ioException) {
            emitter.completeWithError(ioException);
        }
    }

    private static class StreamChunkBuffer {
        private static final int FLUSH_MIN_CHARS = 24;
        private static final long FLUSH_INTERVAL_MILLIS = 80L;

        private final SseEmitter emitter;
        private final StringBuilder pending = new StringBuilder();
        private long lastFlushAt = System.currentTimeMillis();

        private StreamChunkBuffer(SseEmitter emitter) {
            this.emitter = emitter;
        }

        private void append(String chunk) throws IOException {
            if (chunk == null || chunk.isEmpty()) {
                return;
            }
            pending.append(chunk);
            long now = System.currentTimeMillis();
            if (pending.length() >= FLUSH_MIN_CHARS
                    || chunk.contains("\n\n")
                    || now - lastFlushAt >= FLUSH_INTERVAL_MILLIS) {
                flush();
            }
        }

        private void flush() throws IOException {
            if (pending.length() == 0) {
                return;
            }
            emitter.send(SseEmitter.event().name("chunk").data(pending.toString()));
            pending.setLength(0);
            lastFlushAt = System.currentTimeMillis();
        }
    }

}
