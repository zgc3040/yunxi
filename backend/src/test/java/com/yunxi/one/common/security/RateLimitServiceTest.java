package com.yunxi.one.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RateLimitServiceTest {

    @Test
    void boundedLocalFallbackStillEnforcesLimitWhenRedisIsDown() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.execute(any(), anyList(), any()))
                .thenThrow(new RedisConnectionFailureException("down"));
        RateLimitService service = new RateLimitService(redisTemplate);

        assertThat(service.tryAcquire("test-key", 2, Duration.ofMinutes(1))).isTrue();
        assertThat(service.tryAcquire("test-key", 2, Duration.ofMinutes(1))).isTrue();
        assertThat(service.tryAcquire("test-key", 2, Duration.ofMinutes(1))).isFalse();
    }
}
