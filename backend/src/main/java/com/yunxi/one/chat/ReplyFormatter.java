package com.yunxi.one.chat;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.model.OpenAiCompatibleModelClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static com.yunxi.one.common.util.StringUtils.cleanOrNull;
import static com.yunxi.one.common.util.StringUtils.smartTruncate;

@Component
public class ReplyFormatter {

    private final OpenAiCompatibleModelClient modelClient;
    private final AdminPlatformConfigService platformConfigService;

    public ReplyFormatter(OpenAiCompatibleModelClient modelClient,
                          AdminPlatformConfigService platformConfigService) {
        this.modelClient = modelClient;
        this.platformConfigService = platformConfigService;
    }

    public String cleanReply(String reply) {
        if (reply == null || reply.isBlank()) {
            return modelClient.friendlyFallback();
        }
        int maxChars = Math.max(10, Math.min(1000,
                platformConfigService.getIntConfig("chat", "replyMaxChars", 80)));
        reply = reply.trim();
        // 去掉中文句子末尾多余的逗号（AI 有时会在短句结尾加逗号而非句号）
        reply = reply.replaceAll("，(?=[\\n\\r]|$)", "。");
        return smartTruncate(reply, maxChars);
    }

    public List<String> splitBubbles(String reply) {
        String cleaned = cleanOrNull(stripEmoji(reply));
        if (cleaned == null) {
            return List.of(modelClient.friendlyFallback());
        }
        List<String> bubbles = new ArrayList<>();
        for (String line : cleaned.replace("\r", "").split("\\n+")) {
            String item = cleanOrNull(line);
            if (item != null) {
                bubbles.add(item);
            }
        }
        if (bubbles.size() <= 1) {
            bubbles = splitSentences(cleaned);
        }
        if (bubbles.isEmpty()) {
            return List.of(modelClient.friendlyFallback());
        }
        List<String> result = new ArrayList<>();
        for (String bubble : bubbles) {
            result.addAll(splitSentences(bubble));
        }
        return result;
    }

    private String stripEmoji(String text) {
        if (text == null) return null;
        return text.replaceAll("[\\p{So}\\uFE0F\\u200D]", "");
    }

    private List<String> splitSentences(String reply) {
        List<String> sentences = new ArrayList<>();
        for (String segment : reply.split("(?<=[。！？!?])\\s*")) {
            String item = cleanOrNull(segment);
            if (item == null) continue;
            if (item.length() > 20 && (item.contains("，") || item.contains(","))) {
                for (String sub : item.split("(?<=[，,])")) {
                    String subItem = cleanOrNull(sub.replaceAll("[，。,]+$", ""));
                    if (subItem != null) sentences.add(subItem);
                }
            } else {
                String cleaned = item.replaceAll("[，。,]+$", "");
                if (cleanOrNull(cleaned) != null) sentences.add(cleaned);
            }
        }
        return sentences.isEmpty() ? List.of(reply) : sentences;
    }
}
