package com.yunxi.one.chat;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.model.ActiveModelService;
import com.yunxi.one.model.ModelConfig;
import com.yunxi.one.model.OpenAiCompatibleModelClient;
import com.yunxi.one.model.dto.ChatModelRequest;
import com.yunxi.one.model.dto.ChatModelResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatModelRouterTest {

    @Mock
    private OpenAiCompatibleModelClient modelClient;
    @Mock
    private ActiveModelService activeModelService;
    @Mock
    private AdminPlatformConfigService platformConfigService;

    @Test
    void startsWithPreferredModel() {
        ModelConfig first = new ModelConfig("first", "https://first", "key-1");
        ModelConfig preferred = new ModelConfig("preferred", "https://preferred", "key-2");
        ChatModelResponse response = new ChatModelResponse();
        ChatModelRequest request = new ChatModelRequest();
        request.setModel("preferred");
        when(activeModelService.pool()).thenReturn(List.of(first, preferred));
        when(modelClient.chat(request, preferred.baseUrl(), preferred.apiKey())).thenReturn(response);

        ChatModelResponse actual = router().call(request, null, 1L, "message-1");

        assertThat(actual).isSameAs(response);
        verify(modelClient).chat(request, preferred.baseUrl(), preferred.apiKey());
    }

    @Test
    void promotesFallbackModelAfterFailure() {
        ModelConfig first = new ModelConfig("first", "https://first", "key-1");
        ModelConfig fallback = new ModelConfig("fallback", "https://fallback", "key-2");
        ChatModelResponse response = new ChatModelResponse();
        ChatModelRequest request = new ChatModelRequest();
        request.setModel("first");
        when(activeModelService.pool()).thenReturn(List.of(first, fallback));
        when(modelClient.chat(request, first.baseUrl(), first.apiKey())).thenThrow(new RuntimeException("down"));
        when(modelClient.chat(request, fallback.baseUrl(), fallback.apiKey())).thenReturn(response);

        assertThat(router().call(request, null, 1L, "message-1")).isSameAs(response);
        verify(activeModelService).setActiveModelKey("fallback");
    }

    private ChatModelRouter router() {
        return new ChatModelRouter(modelClient, activeModelService, platformConfigService);
    }
}
