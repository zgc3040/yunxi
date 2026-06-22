package com.yunxi.one.common.security;

import com.yunxi.one.common.api.BusinessException;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Set;

/**
 * 防止 SSRF：校验用户提供的 URL 不指向内网或云元数据地址。
 */
public final class UrlSafetyValidator {

    private static final Set<String> BLOCKED_HOSTS = Set.of(
            "metadata.google.internal", "169.254.169.254"
    );

    private UrlSafetyValidator() {
    }

    public static void requireSafePublicUrl(String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        URI uri;
        try {
            uri = URI.create(url.trim());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(40010, "URL 格式无效");
        }

        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme)) {
            throw new BusinessException(40010, "仅允许 HTTPS 协议");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BusinessException(40010, "URL 缺少主机名");
        }

        if (BLOCKED_HOSTS.contains(host.toLowerCase())) {
            throw new BusinessException(40010, "不允许访问该地址");
        }

        // 解析 DNS 并检查是否为内网 IP
        try {
            InetAddress addr = InetAddress.getByName(host);
            if (addr.isLoopbackAddress() || addr.isSiteLocalAddress() || addr.isLinkLocalAddress()
                    || addr.isAnyLocalAddress() || isCloudMetadata(addr)) {
                throw new BusinessException(40010, "不允许访问内网地址");
            }
        } catch (UnknownHostException e) {
            throw new BusinessException(40010, "无法解析主机名");
        }
    }

    private static boolean isCloudMetadata(InetAddress addr) {
        byte[] raw = addr.getAddress();
        // 169.254.x.x (link-local, includes cloud metadata)
        return raw.length == 4 && (raw[0] & 0xFF) == 169 && (raw[1] & 0xFF) == 254;
    }
}
