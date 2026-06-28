package com.yunxi.one.common.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@EnableScheduling
public class AsyncConfig implements AsyncConfigurer {

    private static final Logger log = LoggerFactory.getLogger(AsyncConfig.class);

    // ponnytail: adaptive pool — simple feedback loop, no external dependency
    private static final int MIN_CORE = 4;
    private static final int DEFAULT_MAX = 200;
    private static final int QUEUE_CAPACITY = 1000;
    private static final int SCALE_UP_THRESHOLD = 80;   // percent queue usage to trigger scale-up
    private static final int SCALE_DOWN_THRESHOLD = 20;  // percent queue usage to trigger scale-down
    private volatile int maxCore = 120;                   // hard ceiling, updatable from DB

    private volatile ThreadPoolTaskExecutor chatExecutor;
    private final JdbcTemplate jdbcTemplate;

    public AsyncConfig(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Bean("chatAsyncExecutor")
    public ThreadPoolTaskExecutor chatAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(MIN_CORE);
        executor.setMaxPoolSize(DEFAULT_MAX);
        executor.setQueueCapacity(QUEUE_CAPACITY);
        executor.setThreadNamePrefix("chat-async-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        this.chatExecutor = executor;
        return executor;
    }

    /**
     * 每 15 秒根据队列压力自适应调整核心线程数。
     * 队列使用率 > 80% → 扩容；< 20% 且核心 > MIN_CORE → 缩容。
     */
    @Scheduled(fixedRate = 15_000, initialDelay = 30_000)
    public void adaptPoolSize() {
        if (chatExecutor == null) return;
        ThreadPoolExecutor pool = chatExecutor.getThreadPoolExecutor();
        int queueSize = pool.getQueue().size();
        int queueCap = QUEUE_CAPACITY;
        int active = pool.getActiveCount();
        int core = pool.getCorePoolSize();
        int queueUsagePct = queueCap == 0 ? 0 : (queueSize * 100 / queueCap);

        if (queueUsagePct > SCALE_UP_THRESHOLD && core < maxCore) {
            int newCore = Math.min(core + Math.max(4, core / 4), maxCore);
            chatExecutor.setCorePoolSize(newCore);
            log.info("Adaptive pool scale UP: core {} → {}, active={}, queue={}/{}",
                    core, newCore, active, queueSize, queueCap);
        } else if (queueUsagePct < SCALE_DOWN_THRESHOLD && core > MIN_CORE) {
            int newCore = Math.max(core - Math.max(2, core / 8), MIN_CORE);
            chatExecutor.setCorePoolSize(newCore);
            log.info("Adaptive pool scale DOWN: core {} → {}, active={}, queue={}/{}",
                    core, newCore, active, queueSize, queueCap);
        }
    }

    /** 每 60 秒从 platform_config 读取线程池配置并动态应用。 */
    @Scheduled(fixedRate = 60_000, initialDelay = 60_000)
    public void refreshPoolConfig() {
        if (chatExecutor == null) return;
        try {
            String maxStr = queryConfig("chatThreadPoolMax");
            if (maxStr != null && !maxStr.isBlank()) {
                int dbMax = Integer.parseInt(maxStr.trim());
                if (dbMax > 0) {
                    chatExecutor.setMaxPoolSize(dbMax);
                }
            }
            String coreMaxStr = queryConfig("chatThreadPoolCoreMax");
            if (coreMaxStr != null && !coreMaxStr.isBlank()) {
                int dbCoreMax = Integer.parseInt(coreMaxStr.trim());
                if (dbCoreMax >= MIN_CORE) {
                    maxCore = dbCoreMax;
                }
            }
        } catch (Exception ignored) {
            // DB unavailable, keep current config
        }
    }

    private String queryConfig(String key) {
        try {
            return jdbcTemplate.queryForObject(
                    "SELECT config_value FROM platform_config WHERE group_key='ai_model' AND config_key=? LIMIT 1",
                    String.class, key);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public Executor getAsyncExecutor() {
        return chatAsyncExecutor();
    }

    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (ex, method, params) -> log.warn("Async task failed: method={}", method.getName(), ex);
    }
}
