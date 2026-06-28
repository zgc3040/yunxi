package com.yunxi.one.chat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.chat.dto.ConversationTurn;
import com.yunxi.one.quota.MembershipService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static com.yunxi.one.common.util.StringUtils.truncate;

@Service
public class ConversationContextService {

    private static final Logger log = LoggerFactory.getLogger(ConversationContextService.class);
    private static final int HARD_MAX_CONTEXT_TURNS = 200;

    private static final TypeReference<List<ConversationTurn>> TURN_LIST_TYPE = new TypeReference<>() {
    };

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AuthProperties.AiModel properties;
    private final AdminPlatformConfigService platformConfigService;
    private final MembershipService membershipService;
    private static final int MAX_LOCAL_CACHE_SIZE = 500;
    private final Map<String, List<ConversationTurn>> localContextCache = new ConcurrentHashMap<>();
    private final Map<String, OffsetDateTime> localTimeCache = new ConcurrentHashMap<>();

    public ConversationContextService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper,
                                      AuthProperties authProperties,
                                      AdminPlatformConfigService platformConfigService,
                                      MembershipService membershipService) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.properties = authProperties.getAiModel();
        this.platformConfigService = platformConfigService;
        this.membershipService = membershipService;
    }

    @PostConstruct
    public void repairCorruptedContexts() {
        int maxTurns = HARD_MAX_CONTEXT_TURNS;
        // Note: At startup, DB config may not be readable yet. Use yml default for repair.
        // Dynamic reads happen at runtime in appendTurn().
        try {
            var keys = redisTemplate.keys("chat:ctx:u:*:r:*");
            if (keys != null) {
                for (String key : keys) {
                    try {
                        String raw = redisTemplate.opsForValue().get(key);
                        if (raw != null && !raw.isBlank()) {
                            List<ConversationTurn> turns = objectMapper.readValue(raw, TURN_LIST_TYPE);
                            if (turns != null && turns.size() > maxTurns) {
                                int originalSize = turns.size();
                                while (turns.size() > maxTurns) {
                                    turns.remove(0);
                                }
                                redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(turns),
                                        Duration.ofHours(properties.getContextExpireHours()));
                                log.info("Repaired corrupted context key={}, truncated {} -> {} turns",
                                        key, originalSize, turns.size());
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public List<ConversationTurn> listRecentTurns(Long userId, Long roleId) {
        String cacheKey = key(userId, roleId);
        String raw;
        try {
            raw = redisTemplate.opsForValue().get(cacheKey);
        } catch (RuntimeException exception) {
            return localContextCache.getOrDefault(cacheKey, List.of());
        }
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(raw, TURN_LIST_TYPE);
        } catch (JsonProcessingException exception) {
            return List.of();
        }
    }

    public void appendTurn(Long userId, Long roleId, String userMessage, String assistantMessage) {
        String cacheKey = key(userId, roleId);
        List<ConversationTurn> turns = new ArrayList<>(listRecentTurns(userId, roleId));
        turns.add(new ConversationTurn(truncate(userMessage, 1200), truncate(assistantMessage, 1200),
                OffsetDateTime.now()));
        int maxTurns = resolveMaxContextTurns(userId);
        while (turns.size() > maxTurns) {
            turns.remove(0);
        }
        localContextCache.put(cacheKey, List.copyOf(turns));
        evictIfNeeded(localContextCache);
        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(turns),
                    Duration.ofHours(properties.getContextExpireHours()));
        } catch (JsonProcessingException | RuntimeException ignored) {
            // Context is a cache. Redis/serialization failure should not block WeChat reply.
        }
    }

    private int resolveMaxContextTurns(Long userId) {
        int globalDefault = clampContextTurns(
                platformConfigService.getIntConfig("chat", "maxContextTurns", properties.getMaxContextTurns()));
        if (userId == null) return globalDefault;
        try {
            Integer planTurns = membershipService.getUserContextTurns(userId);
            if (planTurns != null && planTurns > 0) {
                return clampContextTurns(planTurns);
            }
        } catch (Exception ignored) {
        }
        return globalDefault;
    }

    private int clampContextTurns(int value) {
        return Math.max(1, Math.min(HARD_MAX_CONTEXT_TURNS, value));
    }

    public void recordUserMessage(Long userId, Long roleId, OffsetDateTime at) {
        recordTime(timeKey(userId, roleId, "last-user"), at);
    }

    public Optional<OffsetDateTime> findLastUserMessageAt(Long userId, Long roleId) {
        return findTime(timeKey(userId, roleId, "last-user"));
    }

    public void recordProactiveMessage(Long userId, Long roleId, OffsetDateTime at) {
        recordTime(timeKey(userId, roleId, "last-proactive"), at);
    }

    public Optional<OffsetDateTime> findLastProactiveMessageAt(Long userId, Long roleId) {
        return findTime(timeKey(userId, roleId, "last-proactive"));
    }

    private void recordTime(String cacheKey, OffsetDateTime at) {
        if (at == null) {
            return;
        }
        localTimeCache.put(cacheKey, at);
        evictIfNeeded(localTimeCache);
        try {
            redisTemplate.opsForValue().set(cacheKey, at.toString(),
                    Duration.ofHours(Math.max(24, properties.getContextExpireHours())));
        } catch (RuntimeException ignored) {
            // Timestamp is a cache hint. Redis failure should not block chat.
        }
    }

    private Optional<OffsetDateTime> findTime(String cacheKey) {
        try {
            String raw = redisTemplate.opsForValue().get(cacheKey);
            if (raw != null && !raw.isBlank()) {
                return Optional.of(OffsetDateTime.parse(raw));
            }
        } catch (RuntimeException ignored) {
            // Fall back to local cache.
        }
        return Optional.ofNullable(localTimeCache.get(cacheKey));
    }

    private String key(Long userId, Long roleId) {
        return "chat:ctx:u:" + userId + ":r:" + roleId;
    }

    public void clearContext(Long userId, Long roleId) {
        String cacheKey = key(userId, roleId);
        localContextCache.remove(cacheKey);
        try {
            redisTemplate.delete(cacheKey);
        } catch (RuntimeException ignored) {
        }
    }

    public void truncateContext(Long userId, Long roleId, int maxTurns) {
        String cacheKey = key(userId, roleId);
        List<ConversationTurn> turns = new ArrayList<>(listRecentTurns(userId, roleId));
        if (turns.size() <= maxTurns) return;
        while (turns.size() > maxTurns) {
            turns.remove(0);
        }
        localContextCache.put(cacheKey, List.copyOf(turns));
        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(turns),
                    Duration.ofHours(properties.getContextExpireHours()));
        } catch (JsonProcessingException | RuntimeException ignored) {
        }
    }

    private String timeKey(Long userId, Long roleId, String type) {
        return "chat:active:" + type + ":u:" + userId + ":r:" + roleId;
    }

    private static void evictIfNeeded(Map<?, ?> cache) {
        if (cache.size() > MAX_LOCAL_CACHE_SIZE) {
            cache.clear();
        }
    }
}
