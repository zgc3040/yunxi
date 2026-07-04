package com.yunxi.ai.module.admin;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryAdminTokenStore implements AdminTokenStore {

    private final Map<String, TokenValue> tokens = new ConcurrentHashMap<String, TokenValue>();

    @Override
    public void save(String token, String username, long ttlMillis) {
        tokens.put(token, new TokenValue(username, System.currentTimeMillis() + ttlMillis));
    }

    @Override
    public AdminSession get(String token) {
        // 安全修复：用 compute 原子化检查过期 + 移除，避免 TOCTOU 竞态放行已过期 token
        TokenValue value = tokens.compute(token, (k, v) -> {
            if (v == null || v.expireAt < System.currentTimeMillis()) {
                return null;
            }
            return v;
        });
        return value == null ? null : new AdminSession(value.username, token);
    }

    @Override
    public void remove(String token) {
        tokens.remove(token);
    }

    /**
     * 安全修复：定时清理过期 token，避免长期运行内存泄漏。
     * ponytail: 永不被访问的过期 token 在 get() 中不会触发移除，需后台扫描清理。
     * 升级路径：替换为 Caffeine expireAfterWrite 或迁移到 DB 存储（与用户 token 一致）。
     */
    @Scheduled(fixedDelay = 600_000L) // 每 10 分钟清理一次
    public void cleanupExpiredTokens() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, TokenValue>> it = tokens.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().expireAt < now) {
                it.remove();
            }
        }
    }

    private static class TokenValue {
        private final String username;
        private final long expireAt;

        private TokenValue(String username, long expireAt) {
            this.username = username;
            this.expireAt = expireAt;
        }
    }
}
