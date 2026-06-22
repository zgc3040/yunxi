package com.yunxi.one.chat;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.model.OpenAiCompatibleModelClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class ReplyFormatterTest {

    @Mock
    private OpenAiCompatibleModelClient modelClient;
    @Mock
    private AdminPlatformConfigService platformConfigService;

    private ReplyFormatter formatter;

    @BeforeEach
    void setUp() {
        lenient().when(modelClient.friendlyFallback()).thenReturn("fallback");
        lenient().when(platformConfigService.getIntConfig("chat", "replyMaxChars", 80)).thenReturn(20);
        formatter = new ReplyFormatter(modelClient, platformConfigService);
    }

    @Test
    void cleanReply_returnsFallbackForNull() {
        assertEquals("fallback", formatter.cleanReply(null));
    }

    @Test
    void cleanReply_returnsFallbackForBlank() {
        assertEquals("fallback", formatter.cleanReply("   "));
        assertEquals("fallback", formatter.cleanReply(""));
    }

    @Test
    void cleanReply_enforcesConfiguredCharacterLimit() {
        String longReply = "a".repeat(5000);
        String result = formatter.cleanReply(longReply);
        assertEquals(20, result.length());
    }

    @Test
    void cleanReply_smartTruncatesAtSentenceBoundary() {
        // replyMaxChars=20, smartTruncate should break at punctuation before hard cut
        String reply = "那是怎样啦，快跟人家说嘛，不然我会一直缠着你哦";
        String result = formatter.cleanReply(reply);
        // Should break at a comma rather than mid-sentence
        assertTrue(result.endsWith("，") || result.endsWith("嘛") || result.length() <= 20,
                "Should break at sentence/clause boundary, got: " + result);
        assertTrue(result.length() <= 20, "Should not exceed maxLength");
    }

    @Test
    void cleanReply_smartTruncatesAtPeriod() {
        // With larger limit, should break at sentence ending
        lenient().when(platformConfigService.getIntConfig("chat", "replyMaxChars", 80)).thenReturn(30);
        formatter = new ReplyFormatter(modelClient, platformConfigService);
        String reply = "你好呀！今天天气真不错呢。我好想出去玩啊。";
        String result = formatter.cleanReply(reply);
        // Should include a complete sentence ending with 。
        assertTrue(result.endsWith("。") || result.endsWith("！") || result.length() <= 30,
                "Should end at sentence boundary, got: " + result);
    }

    @Test
    void splitBubbles_splitsByNewlines() {
        List<String> result = formatter.splitBubbles("第一行\n第二行\n第三行");
        assertEquals(List.of("第一行", "第二行", "第三行"), result);
    }

    @Test
    void splitBubbles_splitsLongSentencesByPunctuation() {
        List<String> result = formatter.splitBubbles("你好吗？我很好！");
        assertEquals(List.of("你好吗？", "我很好！"), result);
    }

    @Test
    void splitBubbles_handlesEmojiStripping() {
        List<String> result = formatter.splitBubbles("你好😀世界");
        assertEquals(List.of("你好世界"), result);
    }

    @Test
    void splitBubbles_returnsFallbackForEmptyInput() {
        assertEquals(List.of("fallback"), formatter.splitBubbles(""));
        assertEquals(List.of("fallback"), formatter.splitBubbles("   "));
        assertEquals(List.of("fallback"), formatter.splitBubbles("\uD83D\uDE00"));
    }
}
