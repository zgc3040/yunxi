package com.yunxi.one.admin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
public class SensitiveAccessAuditService {

    private static final Logger log = LoggerFactory.getLogger(SensitiveAccessAuditService.class);
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public SensitiveAccessAuditService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void record(Long operatorId, String action, HttpServletRequest request, Map<String, Object> details) {
        try {
            jdbcTemplate.update("""
                    INSERT INTO sensitive_access_audit(operator_id, action, request_path, client_ip, details, created_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, operatorId, action, request.getRequestURI(), request.getRemoteAddr(), toJson(details),
                    Timestamp.from(OffsetDateTime.now().toInstant()));
        } catch (RuntimeException exception) {
            log.error("Failed to persist sensitive access audit: action={}, operatorId={}",
                    action, operatorId, exception);
        }
    }

    private String toJson(Map<String, Object> details) {
        try {
            return objectMapper.writeValueAsString(details);
        } catch (JsonProcessingException exception) {
            return "{}";
        }
    }
}
