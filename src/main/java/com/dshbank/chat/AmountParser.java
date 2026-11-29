package com.dshbank.chat;

import java.util.Locale;

/**
 * 金额解析：1000 / 1k / 2.5w / 1m / 1亿，支持逗号分隔。
 */
public final class AmountParser {

    private AmountParser() {
    }

    /** 解析失败返回 -1 */
    public static double parse(String raw) {
        if (raw == null) return -1D;
        String s = raw.trim().toLowerCase(Locale.ROOT)
                .replace(",", "")
                .replace("\uff0c", "")
                .replace("_", "");
        if (s.isEmpty()) return -1D;

        double mult = 1D;
        if (s.endsWith("\u4ebf")) {
            mult = 100000000D;
            s = s.substring(0, s.length() - 1);
        } else if (s.endsWith("k")) {
            mult = 1000D;
            s = s.substring(0, s.length() - 1);
        } else if (s.endsWith("w") || s.endsWith("\u4e07")) {
            mult = 10000D;
            s = s.substring(0, s.length() - 1);
        } else if (s.endsWith("m") || s.endsWith("b")) {
            mult = 1000000D;
            s = s.substring(0, s.length() - 1);
        }

        s = s.trim();
        if (s.isEmpty()) return -1D;
        try {
            double v = Double.parseDouble(s);
            if (Double.isNaN(v) || Double.isInfinite(v) || v <= 0D) {
                return -1D;
            }
            return v * mult;
        } catch (NumberFormatException e) {
            return -1D;
        }
    }

    /** 是否是「全部」 */
    public static boolean isAll(String raw) {
        if (raw == null) return false;
        String s = raw.trim().toLowerCase(Locale.ROOT);
        return s.equals("all") || s.equals("max") || s.equals("\u5168\u90e8");
    }
}
