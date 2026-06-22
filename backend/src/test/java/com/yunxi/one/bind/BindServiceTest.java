package com.yunxi.one.bind;

import com.yunxi.one.bind.domain.BindScene;
import com.yunxi.one.bind.dto.BindQrCodeResponse;
import com.yunxi.one.bind.dto.BindStatusResponse;
import com.yunxi.one.role.RoleService;
import com.yunxi.one.wechat.ilink.WechatILinkClient;
import com.yunxi.one.wechat.ilink.WechatILinkPollingManager;
import com.yunxi.one.wechat.ilink.dto.WechatILinkDtos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BindServiceTest {

    @Mock private BindStore bindStore;
    @Mock private RoleService roleService;
    @Mock private WechatILinkClient client;
    @Mock private WechatILinkPollingManager pollingManager;

    @Test
    void doesNotExposeBoundUntilPollingAccountIsStarted() {
        WechatILinkDtos.GenerateBindQrcodeResponse qr = new WechatILinkDtos.GenerateBindQrcodeResponse();
        qr.setQrcode("ticket");
        qr.setQrcodeImgContent("qr-content");
        when(client.generateBindQrcode()).thenReturn(qr);

        BindService service = new BindService(bindStore, roleService, client, pollingManager);
        BindQrCodeResponse created = service.createQrCode(7L, 9L);
        ArgumentCaptor<BindScene> sceneCaptor = ArgumentCaptor.forClass(BindScene.class);
        verify(bindStore).saveScene(sceneCaptor.capture());
        BindScene scene = sceneCaptor.getValue();
        when(bindStore.findScene(created.getSceneId())).thenReturn(Optional.of(scene));

        WechatILinkDtos.QrcodeStatusResponse confirmed = new WechatILinkDtos.QrcodeStatusResponse();
        confirmed.setStatus("confirmed");
        confirmed.setIlinkBotId("bot-account");
        confirmed.setIlinkUserId("wechat-user");
        confirmed.setBotToken("bot-token");
        confirmed.setBaseurl("https://ilink.example");
        when(client.getQrcodeStatus("ticket")).thenReturn(confirmed);
        doThrow(new IllegalStateException("polling unavailable"))
                .when(pollingManager).startAccount(any(BindStore.WechatILinkAccount.class));

        BindStatusResponse status = service.getStatus(7L, created.getSceneId());

        assertThat(status.getStatus()).isEqualTo("PENDING");
        verify(bindStore).saveConfirmedBinding(any(BindScene.class), any(), any(), any(), any(), any(), any());
    }
}
