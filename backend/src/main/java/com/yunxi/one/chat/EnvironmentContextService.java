package com.yunxi.one.chat;

import com.yunxi.one.auth.AuthProperties;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class EnvironmentContextService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String[] WEEKDAYS = {"星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日"};

    private final AuthProperties.Environment properties;

    public EnvironmentContextService(AuthProperties authProperties) {
        this.properties = authProperties.getEnvironment();
    }

    public String currentContext() {
        ZoneId zoneId = resolveZoneId();
        LocalDateTime now = LocalDateTime.now(zoneId);
        String weekday = WEEKDAYS[now.getDayOfWeek().getValue() - 1];
        String period = timePeriod(now.getHour());
        return "当前时间：" + DATE_TIME_FORMATTER.format(now)
                + " " + weekday
                + "，" + period
                + "\n时区：" + zoneId;
    }

    private String timePeriod(int hour) {
        if (hour >= 0 && hour < 6) return "深夜/凌晨";
        if (hour >= 6 && hour < 9) return "早上";
        if (hour >= 9 && hour < 12) return "上午";
        if (hour >= 12 && hour < 14) return "中午";
        if (hour >= 14 && hour < 18) return "下午";
        if (hour >= 18 && hour < 22) return "晚上";
        return "深夜";
    }

    private ZoneId resolveZoneId() {
        try {
            String timezone = properties.getTimezone();
            if (timezone == null || timezone.isBlank()) {
                timezone = "Asia/Shanghai";
            }
            return ZoneId.of(timezone.trim());
        } catch (Exception exception) {
            return ZoneId.of("Asia/Shanghai");
        }
    }
}