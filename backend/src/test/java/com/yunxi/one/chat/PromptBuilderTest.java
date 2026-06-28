package com.yunxi.one.chat;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.chat.dto.ConversationTurn;
import com.yunxi.one.chat.dto.MemoryHit;
import com.yunxi.one.common.security.UserRole;
import com.yunxi.one.model.dto.ModelMessage;
import com.yunxi.one.role.domain.AiRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PromptBuilderTest {

    private static final String RENDERED_SYSTEM_PROMPT = "rendered-system-prompt";

    @Mock
    private PromptTemplateRenderer promptRenderer;
    @Mock
    private EnvironmentContextService environmentContextService;
    @Mock
    private AdminPlatformConfigService platformConfigService;
    @Mock
    private StickerService stickerService;

    private PromptBuilder promptBuilder;

    @BeforeEach
    void setUp() {
        AuthProperties authProperties = new AuthProperties();
        authProperties.getAiModel().setMaxPromptChars(50000);
        authProperties.getAiModel().setDefaultModel("mimo-v2.5-pro");

        promptBuilder = new PromptBuilder(promptRenderer, environmentContextService,
                platformConfigService, stickerService, authProperties);

        lenient().when(environmentContextService.currentContext()).thenReturn("当前时间：2026-06-17 10:00:00");
        lenient().when(stickerService.getStickerInstructions()).thenReturn("");
        lenient().when(platformConfigService.getIntConfig("chat", "maxPromptChars", 50000)).thenReturn(50000);
    }

    @Test
    void buildProducesValidPromptBundleWithSystemPromptAndMessages() {
        AiRole role = defaultRole();
        UserAccount user = defaultUser(false);
        List<MemoryHit> memories = List.of(new MemoryHit(1L, "喜欢画画", 0.9));
        List<ConversationTurn> recentTurns = List.of(
                new ConversationTurn("你好", "你好呀！"));
        String userContent = "今天天气真好";

        when(promptRenderer.renderSystemPromptWithoutContext(eq(role), eq(user), any(), any()))
                .thenReturn(RENDERED_SYSTEM_PROMPT);
        when(promptRenderer.renderConversationMessages(recentTurns))
                .thenReturn(List.of(new String[]{"user", "你好"}, new String[]{"assistant", "你好呀！"}));
        when(platformConfigService.findConfigValue("chat", "globalPromptTemplate"))
                .thenReturn(Optional.empty());

        PromptBuilder.PromptBundle bundle = promptBuilder.build(role, user, memories, recentTurns,
                userContent, null, null, null, null);

        assertThat(bundle.systemPrompt()).isEqualTo(RENDERED_SYSTEM_PROMPT);
        assertThat(bundle.request()).isNotNull();
        assertThat(bundle.request().getModel()).isEqualTo("mimo-v2.5-pro");
        assertThat(bundle.request().getMessages()).isNotEmpty();

        List<ModelMessage> messages = bundle.request().getMessages();
        assertThat(messages.get(0).getRole()).isEqualTo("system");
        assertThat(messages.get(0).getContent()).isEqualTo(RENDERED_SYSTEM_PROMPT);
        assertThat(messages.get(messages.size() - 1).getRole()).isEqualTo("user");
        assertThat(messages.get(messages.size() - 1).getContent()).isEqualTo(userContent);
    }

    @Test
    void buildAppendsYouthModeInstructionsWhenYouthModeEnabled() {
        AiRole role = defaultRole();
        UserAccount user = defaultUser(true);
        String userContent = "你好";

        when(promptRenderer.renderSystemPromptWithoutContext(eq(role), eq(user), any(), any()))
                .thenReturn(RENDERED_SYSTEM_PROMPT);
        when(promptRenderer.renderConversationMessages(any()))
                .thenReturn(List.of());
        when(platformConfigService.findConfigValue("chat", "globalPromptTemplate"))
                .thenReturn(Optional.empty());

        PromptBuilder.PromptBundle bundle = promptBuilder.build(role, user, List.of(), List.of(),
                userContent, null, null, null, null);

        String systemPrompt = bundle.systemPrompt();
        assertThat(systemPrompt).startsWith(RENDERED_SYSTEM_PROMPT);
        assertThat(systemPrompt).contains("【青少年模式已开启】");
        assertThat(systemPrompt).contains("回复内容必须健康、积极、适合青少年");
        assertThat(systemPrompt).contains("不涉及恋爱、暧昧、暴力、恐怖等话题");
    }

    @Test
    void buildDoesNotAppendYouthModeInstructionsWhenYouthModeDisabled() {
        AiRole role = defaultRole();
        UserAccount user = defaultUser(false);
        String userContent = "你好";

        when(promptRenderer.renderSystemPromptWithoutContext(eq(role), eq(user), any(), any()))
                .thenReturn(RENDERED_SYSTEM_PROMPT);
        when(promptRenderer.renderConversationMessages(any()))
                .thenReturn(List.of());
        when(platformConfigService.findConfigValue("chat", "globalPromptTemplate"))
                .thenReturn(Optional.empty());

        PromptBuilder.PromptBundle bundle = promptBuilder.build(role, user, List.of(), List.of(),
                userContent, null, null, null, null);

        String systemPrompt = bundle.systemPrompt();
        assertThat(systemPrompt).isEqualTo(RENDERED_SYSTEM_PROMPT);
        assertThat(systemPrompt).doesNotContain("青少年模式");
    }

    @Test
    void buildAppliesGlobalTemplateWhenPlatformConfigPresent() {
        AiRole role = defaultRole();
        UserAccount user = defaultUser(false);
        String globalTemplate = "你是{role_name}，语气{tone}。";

        when(promptRenderer.renderSystemPromptWithoutContext(eq(role), eq(user), any(), any()))
                .thenReturn(RENDERED_SYSTEM_PROMPT);
        when(promptRenderer.renderConversationMessages(any()))
                .thenReturn(List.of());
        when(platformConfigService.findConfigValue("chat", "globalPromptTemplate"))
                .thenReturn(Optional.of(globalTemplate));

        PromptBuilder.PromptBundle bundle = promptBuilder.build(role, user, List.of(), List.of(),
                "你好", null, null, null, null);

        String systemPrompt = bundle.systemPrompt();
        assertThat(systemPrompt).startsWith("你是" + role.getName());
        assertThat(systemPrompt).contains(RENDERED_SYSTEM_PROMPT);
    }

    @Test
    void globalTemplateDoesNotDuplicateUserContentIntoSystemPrompt() {
        AiRole role = defaultRole();
        UserAccount user = defaultUser(false);
        when(promptRenderer.renderSystemPromptWithoutContext(eq(role), eq(user), any(), any()))
                .thenReturn(RENDERED_SYSTEM_PROMPT);
        when(promptRenderer.renderConversationMessages(any())).thenReturn(List.of());
        when(platformConfigService.findConfigValue("chat", "globalPromptTemplate"))
                .thenReturn(Optional.of("用户内容：{content}"));

        PromptBuilder.PromptBundle bundle = promptBuilder.build(role, user, List.of(), List.of(),
                "这段内容只能作为user消息", null, null, null, null);

        assertThat(bundle.systemPrompt()).contains("请参考本轮 user 消息");
        assertThat(bundle.systemPrompt()).doesNotContain("这段内容只能作为user消息");
    }

    @Test
    void resolveModelNameReturnsMimoNameForMimoInput() {
        assertThat(promptBuilder.resolveModelName("mimo-v2.5-pro")).isEqualTo("mimo-v2.5-pro");
        assertThat(promptBuilder.resolveModelName("mimo-v2.5")).isEqualTo("mimo-v2.5");
        assertThat(promptBuilder.resolveModelName("MIMO-CUSTOM")).isEqualTo("MIMO-CUSTOM");
    }

    @Test
    void resolveModelNamePreservesConfiguredModelAndDefaultsOnlyWhenBlank() {
        assertThat(promptBuilder.resolveModelName("gpt-4o")).isEqualTo("gpt-4o");
        assertThat(promptBuilder.resolveModelName("claude-3")).isEqualTo("claude-3");
        assertThat(promptBuilder.resolveModelName(null)).isEqualTo("mimo-v2.5-pro");
        assertThat(promptBuilder.resolveModelName("  ")).isEqualTo("mimo-v2.5-pro");
    }

    private AiRole defaultRole() {
        AiRole role = new AiRole(1L, "小云", OffsetDateTime.now());
        role.setSystemPrompt("你是一个温柔的AI伴侣");
        role.setCharacterConfig("{\"speakingStyle\":\"温柔体贴\"}");
        role.setModelName("mimo-v2.5-pro");
        return role;
    }

    private UserAccount defaultUser(boolean youthMode) {
        UserAccount user = new UserAccount(1L, "19912916510", "testuser", "hash",
                "测试用户", UserRole.USER, "PHONE_SMS", 1, OffsetDateTime.now());
        user.setYouthMode(youthMode);
        return user;
    }
}
