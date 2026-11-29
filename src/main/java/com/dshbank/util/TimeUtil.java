package com.dshbank.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * 游戏内时间工具：银行利息 / 贷款期限一律按「小时」计算。
 */
public final class TimeUtil {

    private static final DateTimeFormatter MD_HH = DateTimeFormatter.ofPattern("MM-dd HH:00");
    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm");
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private TimeUtil() {
    }

    /** 当前小时序号（Unix 小时） */
    public static long hour() {
        return System.currentTimeMillis() / 3600000L;
    }

    /** 小时序号 -> "MM-dd HH:00" */
    public static String dateHour(long epochHour) {
        LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochSecond(epochHour * 3600L), ZONE);
        return t.format(MD_HH);
    }

    /** 距离某个到期小时还有多少分钟（可为负 = 已过期） */
    public static long minutesLeft(long dueHour) {
        long nowSec = System.currentTimeMillis() / 1000L;
        return (dueHour * 3600L - nowSec) / 60L;
    }

    /** 剩余时间文本：1天2小时 / 3小时20分 / 已到期 */
    public static String leftText(long dueHour) {
        long mins = minutesLeft(dueHour);
        if (mins <= 0L) {
            return "\u00a7c\u5df2\u5230\u671f";
        }
        long h = mins / 60L;
        long m = mins % 60L;
        if (h >= 24L) {
            return (h / 24L) + "\u5929" + (h % 24L) + "\u5c0f\u65f6";
        }
        if (h > 0L) {
            return h + "\u5c0f\u65f6" + m + "\u5206";
        }
        return m + "\u5206\u949f";
    }

    /** 小时数文本：1天 / 3天 / 7天 */
    public static String hoursText(int hours) {
        if (hours % 24 == 0) {
            return (hours / 24) + "\u5929";
        }
        return hours + "\u5c0f\u65f6";
    }

    public static String now() {
        return java.time.LocalTime.now().format(HMS);
    }

    public static long today() {
        return LocalDate.now().toEpochDay();
    }
}
