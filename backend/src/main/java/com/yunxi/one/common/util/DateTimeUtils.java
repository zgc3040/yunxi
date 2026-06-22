package com.yunxi.one.common.util;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public final class DateTimeUtils {

    private DateTimeUtils() {}

    public static OffsetDateTime toOffsetDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }
}
