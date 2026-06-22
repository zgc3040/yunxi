package com.yunxi.one.common.util;

public final class StringUtils {

    private StringUtils() {}

    public static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) return value;
        return value.substring(0, maxLength);
    }

    /**
     * 智能截断：在 maxLength 附近寻找最佳断句位置，避免在句子中间硬切。
     * 优先级：句末标点 → 分句标点 → 空格 → 硬截断。
     * 允许在 maxLength 的 80%~100% 范围内寻找断点。
     */
    public static String smartTruncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) return value;
        // 句末标点（优先）
        int best = findBefore(value, maxLength, "。！？!?…~");
        if (best > 0 && best >= maxLength * 0.8) {
            return value.substring(0, best + 1);
        }
        // 分句标点
        int clause = findBefore(value, maxLength, "，,；;：:、）)」』】");
        if (clause > 0 && clause >= maxLength * 0.8) {
            return value.substring(0, clause + 1);
        }
        // 空格
        int space = value.lastIndexOf(' ', maxLength);
        if (space > 0 && space >= maxLength * 0.8) {
            return value.substring(0, space);
        }
        // 兜底：硬截断
        return value.substring(0, maxLength);
    }

    private static int findBefore(String value, int limit, String chars) {
        int best = -1;
        for (int i = 0; i < Math.min(limit, value.length()); i++) {
            if (chars.indexOf(value.charAt(i)) >= 0) {
                best = i;
            }
        }
        return best;
    }

    /** Returns null if value is null/blank, otherwise trimmed value. */
    public static String cleanOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** Returns empty string if value is null/blank, otherwise trimmed value. */
    public static String cleanOrEmpty(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }

    /** Returns null if value is null/blank, otherwise the value as-is (no trim). */
    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    public static int estimateTokens(String value) {
        return value == null ? 0 : Math.max(1, value.length() / 2);
    }

    public static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
