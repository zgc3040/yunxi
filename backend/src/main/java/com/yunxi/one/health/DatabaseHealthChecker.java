package com.yunxi.one.health;

import com.yunxi.one.platform.MailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DatabaseHealthChecker {

    private static final Logger log = LoggerFactory.getLogger(DatabaseHealthChecker.class);

    private final JdbcTemplate jdbcTemplate;
    private final MailService mailService;

    public DatabaseHealthChecker(JdbcTemplate jdbcTemplate, MailService mailService) {
        this.jdbcTemplate = jdbcTemplate;
        this.mailService = mailService;
    }

    @Scheduled(fixedDelayString = "${app.health.db-check-interval-ms:60000}")
    public void checkDatabase() {
        try {
            jdbcTemplate.execute("SELECT 1");
            mailService.sendDbRecovery();
        } catch (Exception e) {
            log.error("Database health check failed: {}", e.getMessage());
            mailService.sendDbAlert(e.getMessage());
        }
    }
}
