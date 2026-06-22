package com.yunxi.one.wechat.ilink;

import com.yunxi.one.bind.BindStore;
import com.yunxi.one.chat.WechatILinkMessageRouter;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WechatILinkPollingManager {

    private static final Logger log = LoggerFactory.getLogger(WechatILinkPollingManager.class);

    private final BindStore bindStore;
    private final WechatILinkClient wechatILinkClient;
    private final WechatILinkMessageRouter messageRouter;
    private final Map<String, WechatILinkLongPollingHandle> handlesByAccountId = new ConcurrentHashMap<>();

    public WechatILinkPollingManager(BindStore bindStore, WechatILinkClient wechatILinkClient,
                                     WechatILinkMessageRouter messageRouter) {
        this.bindStore = bindStore;
        this.wechatILinkClient = wechatILinkClient;
        this.messageRouter = messageRouter;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startActiveAccounts() {
        List<BindStore.WechatILinkAccount> accounts = bindStore.listActiveWechatILinkAccounts();
        for (BindStore.WechatILinkAccount account : accounts) {
            startAccount(account);
        }
        if (!accounts.isEmpty()) {
            log.info("Started {} WeChat iLink polling account(s)", accounts.size());
        }
    }

    public void startAccount(BindStore.WechatILinkAccount account) {
        if (account == null || isBlank(account.accountId()) || isBlank(account.botToken())) {
            return;
        }
        handlesByAccountId.compute(account.accountId(), (accountId, oldHandle) -> {
            if (oldHandle != null && oldHandle.isRunning()) {
                return oldHandle;
            }
            if (oldHandle != null) {
                oldHandle.stop();
            }
            WechatILinkLongPollingHandle handle = wechatILinkClient.startLongPolling(account.botToken(),
                    message -> messageRouter.route(account.accountId(), account.botToken(), message));
            log.info("Started WeChat iLink polling for account {}", account.accountId());
            return handle;
        });
    }

    public void stopAccount(String accountId) {
        if (isBlank(accountId)) {
            return;
        }
        WechatILinkLongPollingHandle handle = handlesByAccountId.remove(accountId);
        if (handle != null) {
            handle.stop();
            log.info("Stopped WeChat iLink polling for account {}", accountId);
        }
    }

    @PreDestroy
    public void stopAll() {
        handlesByAccountId.forEach((accountId, handle) -> {
            if (handle != null) {
                handle.stop();
            }
        });
        handlesByAccountId.clear();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
