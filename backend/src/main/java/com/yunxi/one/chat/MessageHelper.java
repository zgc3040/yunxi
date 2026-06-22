package com.yunxi.one.chat;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.wechat.ilink.WechatILinkClient;
import org.springframework.stereotype.Component;

@Component
public class MessageHelper {

    private final AdminPlatformConfigService platformConfigService;
    private final WechatILinkClient wechatILinkClient;

    public MessageHelper(AdminPlatformConfigService platformConfigService,
                         WechatILinkClient wechatILinkClient) {
        this.platformConfigService = platformConfigService;
        this.wechatILinkClient = wechatILinkClient;
    }

    public String getConfigMessage(String configKey, String fallback) {
        return platformConfigService.findConfigValue("replyMessages", configKey)
                .filter(v -> !v.isBlank()).orElse(fallback);
    }

    public void sendConfigMessage(String botToken, String openid, String contextToken,
                                   String configKey, String fallback) {
        String msg = getConfigMessage(configKey, fallback);
        wechatILinkClient.sendTextMessage(botToken, openid, msg, contextToken);
    }
}
