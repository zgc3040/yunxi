package com.yunxi.one.admin.log;

import com.yunxi.one.common.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.regex.Pattern;

@Service
public class SystemErrorLogService {

    private static final Logger log = LoggerFactory.getLogger(SystemErrorLogService.class);
    private static final Pattern SECRET_PATTERN = Pattern.compile(
            "(?i)(token|password|secret|api[_-]?key)(\\s*[=:]\\s*)([^\\s,;]+)");
    private final JdbcTemplate jdbcTemplate;

    public SystemErrorLogService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void logError(String source, String errorType, String message, String stackTrace, String requestUrl) {
        try {
            jdbcTemplate.update("""
                    INSERT INTO system_error_log(source, error_type, message, stack_trace, request_url, created_at)
                    VALUES (?, ?, ?, ?, ?, ?)
            """, clean(source, 50), clean(errorType, 200), clean(message, 5000), clean(stackTrace, 5000),
                    clean(stripQuery(requestUrl), 500), Timestamp.from(Instant.now()));
        } catch (Exception exception) {
            log.error("Failed to save error log", exception);
        }
    }

    public List<ErrorLogView> listErrors(String source, String keyword, int offset, int limit) {
        StringBuilder sql = new StringBuilder("SELECT * FROM system_error_log WHERE 1=1");
        List<Object> arguments = new ArrayList<>();
        if (source != null && !source.isBlank()) {
            sql.append(" AND source = ?");
            arguments.add(source.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (message LIKE ? OR error_type LIKE ?)");
            String pattern = "%" + escapeLike(keyword.trim()) + "%";
            arguments.add(pattern);
            arguments.add(pattern);
        }
        sql.append(" ORDER BY created_at DESC LIMIT ? OFFSET ?");
        arguments.add(Math.max(1, Math.min(limit, 100)));
        arguments.add(Math.max(0, offset));
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new ErrorLogView(
                rs.getLong("id"),
                rs.getString("source"),
                rs.getString("error_type"),
                rs.getString("message"),
                rs.getString("request_url"),
                toOffsetDateTime(rs.getTimestamp("created_at"))
        ), arguments.toArray());
    }

    public int countErrors(String source, String keyword) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM system_error_log WHERE 1=1");
        List<Object> arguments = new ArrayList<>();
        if (source != null && !source.isBlank()) {
            sql.append(" AND source = ?");
            arguments.add(source.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (message LIKE ? OR error_type LIKE ?)");
            String pattern = "%" + escapeLike(keyword.trim()) + "%";
            arguments.add(pattern);
            arguments.add(pattern);
        }
        Integer result = jdbcTemplate.queryForObject(sql.toString(), Integer.class, arguments.toArray());
        return result == null ? 0 : result;
    }

    public void clearErrors() {
        jdbcTemplate.update("DELETE FROM system_error_log");
    }

    private static String clean(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return StringUtils.truncate(SECRET_PATTERN.matcher(value).replaceAll("$1$2[redacted]"), maxLength);
    }

    private static String stripQuery(String value) {
        if (value == null) {
            return null;
        }
        int queryIndex = value.indexOf('?');
        return queryIndex < 0 ? value : value.substring(0, queryIndex);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public record ErrorLogView(Long id, String source, String errorType, String message,
                               String requestUrl, OffsetDateTime createdAt) {
    }
}
