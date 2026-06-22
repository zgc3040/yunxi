package com.yunxi.one.bind;

import com.yunxi.one.bind.domain.BindScene;
import com.yunxi.one.bind.domain.BindStatus;
import static com.yunxi.one.common.util.StringUtils.blankToNull;
import com.yunxi.one.bind.domain.UserWechatBind;
import com.yunxi.one.bind.dto.BindQrCodeResponse;
import com.yunxi.one.bind.dto.BindStatusResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.role.RoleService;
import com.yunxi.one.wechat.ilink.WechatILinkClient;
import com.yunxi.one.wechat.ilink.WechatILinkPollingManager;
import com.yunxi.one.wechat.ilink.dto.WechatILinkDtos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class BindService {

    private static final Logger log = LoggerFactory.getLogger(BindService.class);
    private static final String WECHAT_ILINK_CHANNEL = "wechat-ilink";

    private final BindStore bindStore;
    private final RoleService roleService;
    private final WechatILinkClient wechatILinkClient;
    private final WechatILinkPollingManager pollingManager;
    private final Map<String, ILinkQrSession> qrSessionsBySceneId = new ConcurrentHashMap<>();

    public BindService(BindStore bindStore, RoleService roleService, WechatILinkClient wechatILinkClient,
                       WechatILinkPollingManager pollingManager) {
        this.bindStore = bindStore;
        this.roleService = roleService;
        this.wechatILinkClient = wechatILinkClient;
        this.pollingManager = pollingManager;
    }

    public BindQrCodeResponse createQrCode(Long userId, Long roleId) {
        roleService.getUserRole(roleId, userId);
        OffsetDateTime now = OffsetDateTime.now();
        cancelLatestPendingScene(userId, now);

        WechatILinkDtos.GenerateBindQrcodeResponse qrResponse = wechatILinkClient.generateBindQrcode();
        if (blankToNull(qrResponse.getQrcode()) == null || blankToNull(qrResponse.getQrcodeImgContent()) == null) {
            throw new BusinessException(50231, "微信 iLink 二维码响应缺少字段");
        }

        String sceneId = "ilink_" + UUID.randomUUID().toString().replace("-", "");
        int expiresIn = 300;
        BindScene scene = new BindScene(sceneId, userId, roleId, now, now.plusSeconds(expiresIn));
        scene.setMessage("Waiting for WeChat scan confirmation");
        bindStore.saveScene(scene);
        qrSessionsBySceneId.put(sceneId, new ILinkQrSession(qrResponse.getQrcode(), qrResponse.getQrcodeImgContent(),
                null));

        return new BindQrCodeResponse(sceneId, roleId, WECHAT_ILINK_CHANNEL, qrResponse.getQrcode(),
                qrResponse.getQrcodeImgContent(), scene.getStatus().name().toLowerCase(Locale.ROOT),
                qrResponse.getQrcodeImgContent(), qrResponse.getQrcodeImgContent(), null, null, expiresIn,
                2, scene.getExpiresAt());
    }

    public BindStatusResponse getStatus(Long userId, String sceneId) {
        BindScene scene = requireOwnedScene(userId, sceneId);
        try {
            refreshILinkQrStatus(scene);
        } catch (Exception e) {
            log.error("Failed to refresh iLink QR status for scene {}: {}", sceneId, e.getMessage(), e);
            if (scene.getStatus() == BindStatus.PENDING) {
                scene.setMessage("Status refresh error: " + e.getMessage());
                bindStore.saveScene(scene);
            }
        }
        refreshExpired(scene, OffsetDateTime.now());
        return toResponse(scene);
    }

    public BindStatusResponse mockBindSuccess(String sceneId, String wechatOpenid) {
        return bindSuccess(sceneId, wechatOpenid, OffsetDateTime.now(), "Mock bind success");
    }

    private void refreshILinkQrStatus(BindScene scene) {
        if (scene.getStatus() != BindStatus.PENDING) {
            // Retry iLink account setup if bind succeeded but account wasn't saved
            if (scene.getStatus() == BindStatus.BOUND && scene.getMessage() != null
                    && scene.getMessage().contains("account setup failed")) {
                ILinkQrSession retrySession = qrSessionsBySceneId.get(scene.getSceneId());
                if (retrySession != null) {
                    try {
                        WechatILinkDtos.QrcodeStatusResponse retryStatus =
                                wechatILinkClient.getQrcodeStatus(retrySession.ticket());
                        handleConfirmed(scene, retryStatus, retrySession);
                        scene.setMessage("WeChat iLink Bot connected");
                        bindStore.saveScene(scene);
                        qrSessionsBySceneId.remove(scene.getSceneId());
                    } catch (Exception e) {
                        log.error("Retry iLink account setup failed for scene {}: {}",
                                scene.getSceneId(), e.getMessage(), e);
                    }
                }
            }
            return;
        }
        ILinkQrSession qrSession = qrSessionsBySceneId.get(scene.getSceneId());
        if (qrSession == null) {
            scene.setMessage("QR login session is not available, please create a new QR code");
            bindStore.saveScene(scene);
            return;
        }

        WechatILinkDtos.QrcodeStatusResponse status = wechatILinkClient.getQrcodeStatus(qrSession.ticket());
        String statusText = blankToNull(status.getStatus());
        if ("wait".equals(statusText)) {
            scene.setMessage("Waiting for scan");
            bindStore.saveScene(scene);
            return;
        }
        if ("scaned".equals(statusText)) {
            scene.setMessage("Scanned, waiting for confirmation");
            bindStore.saveScene(scene);
            return;
        }
        if ("scaned_but_redirect".equals(statusText)) {
            scene.setMessage("Scanned, waiting for redirected WeChat region confirmation");
            bindStore.saveScene(scene);
            return;
        }
        if ("expired".equals(statusText)) {
            scene.setStatus(BindStatus.EXPIRED);
            scene.setMessage("QR code expired");
            bindStore.saveScene(scene);
            qrSessionsBySceneId.remove(scene.getSceneId());
            return;
        }
        if ("need_verifycode".equals(statusText) || "verify_code_blocked".equals(statusText)) {
            scene.setMessage("WeChat requires extra verification on phone");
            bindStore.saveScene(scene);
            return;
        }
        if ("confirmed".equals(statusText) || "binded_redirect".equals(statusText)) {
            try {
                handleConfirmed(scene, status, qrSession);
                qrSessionsBySceneId.remove(scene.getSceneId());
            } catch (Exception e) {
                log.error("Failed to handle confirmed bind for scene {}: {}", scene.getSceneId(), e.getMessage(), e);
                // Keep the scene pending so the browser continues polling and account setup can retry.
                scene.setMessage("Bind confirmation is being finalized, will retry");
                bindStore.saveScene(scene);
            }
            return;
        }

        scene.setMessage(statusText == null ? "Waiting for WeChat confirmation" : "WeChat status: " + statusText);
        bindStore.saveScene(scene);
    }

    private void handleConfirmed(BindScene scene, WechatILinkDtos.QrcodeStatusResponse status,
                                 ILinkQrSession qrSession) {
        String accountId = blankToNull(status.getIlinkBotId());
        String botToken = blankToNull(status.getBotToken());
        if (accountId == null || botToken == null) {
            throw new BusinessException(50232, "微信 iLink 确认响应缺少账号字段");
        }
        OffsetDateTime boundAt = scene.getBoundAt() != null ? scene.getBoundAt() : OffsetDateTime.now();

        // Persist the user binding and account atomically before exposing BOUND to the frontend.
        bindStore.saveConfirmedBinding(scene, accountId, status.getIlinkUserId(), botToken,
                status.getBaseurl(), qrSession.ticket(), boundAt);
        pollingManager.startAccount(new BindStore.WechatILinkAccount(scene.getUserId(), scene.getRoleId(),
                accountId, status.getIlinkUserId(), botToken, status.getBaseurl(), qrSession.ticket(),
                scene.getSceneId(), boundAt));
        scene.setWechatOpenid(accountId);
        scene.setBoundAt(boundAt);
        scene.setStatus(BindStatus.BOUND);
        scene.setMessage("WeChat iLink Bot connected");
        bindStore.saveScene(scene);
    }

    private BindStatusResponse bindSuccess(String sceneId, String wechatOpenid, OffsetDateTime boundAt, String message) {
        OffsetDateTime now = OffsetDateTime.now();
        BindScene scene = bindStore.findScene(sceneId)
                .orElseThrow(() -> new BusinessException(40403, "绑定场景未找到"));
        refreshExpired(scene, now);
        if (scene.getStatus() == BindStatus.BOUND) {
            return toResponse(scene);
        }
        if (scene.getStatus() != BindStatus.PENDING) {
            throw new BusinessException(40043, "绑定场景不在待处理状态");
        }
        String openid = blankToNull(wechatOpenid) == null ? "mock_openid_" + scene.getUserId() : wechatOpenid.trim();
        scene.setWechatOpenid(openid);
        scene.setBoundAt(boundAt);
        scene.setStatus(BindStatus.BOUND);
        scene.setMessage(message);
        bindStore.saveScene(scene);
        bindStore.saveBind(new UserWechatBind(scene.getUserId(), openid, scene.getRoleId(), scene.getSceneId(), boundAt));
        return toResponse(scene);
    }

    private void cancelLatestPendingScene(Long userId, OffsetDateTime now) {
        bindStore.findLatestScene(userId).ifPresent(scene -> {
            refreshExpired(scene, now);
            if (scene.getStatus() == BindStatus.PENDING) {
                scene.setStatus(BindStatus.CANCELLED);
                scene.setMessage("Cancelled by newer QR code");
                bindStore.saveScene(scene);
            }
        });
    }

    private BindScene requireOwnedScene(Long userId, String sceneId) {
        return bindStore.findScene(sceneId)
                .filter(scene -> scene.getUserId().equals(userId))
                .orElseThrow(() -> new BusinessException(40403, "绑定场景未找到"));
    }

    private void refreshExpired(BindScene scene, OffsetDateTime now) {
        if (scene.getStatus() == BindStatus.PENDING && scene.isExpired(now)) {
            scene.setStatus(BindStatus.EXPIRED);
            scene.setMessage("QR code expired");
            bindStore.saveScene(scene);
        }
    }

    private BindStatusResponse toResponse(BindScene scene) {
        int remainingSeconds = 0;
        if (scene.getStatus() == BindStatus.PENDING) {
            remainingSeconds = Math.max(0, (int) Duration.between(OffsetDateTime.now(), scene.getExpiresAt()).getSeconds());
        }
        return new BindStatusResponse(scene.getSceneId(), scene.getStatus().name(), scene.getRoleId(),
                scene.getWechatOpenid(), remainingSeconds, scene.getBoundAt(), scene.getMessage());
    }

    private record ILinkQrSession(String ticket, String qrCodeUrl, String redirectBaseUrl) {
    }
}
