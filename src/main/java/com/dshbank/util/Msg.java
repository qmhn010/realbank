package com.dshbank.util;

import org.bukkit.ChatColor;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 文本 / 金额 / 颜色格式化工具。
 */
public final class Msg {

    public static final String PREFIX = "\u00a78[\u00a76\u94f6\u884c\u00a78]\u00a7r ";

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");
    private static final DecimalFormat SHORT = new DecimalFormat("#,##0.##");

    private Msg() {
    }

    /** & 转 § */
    public static String c(String s) {
        return s == null ? "" : ChatColor.translateAlternateColorCodes('&', s);
    }

    /** 金额：1,234.56 */
    public static String money(double v) {
        return MONEY.format(v);
    }

    /** 金额简写：1.2万 / 3.4亿 */
    public static String moneyShort(double v) {
        double a = Math.abs(v);
        if (a >= 100000000D) {
            return SHORT.format(v / 100000000D) + "\u4ebf";
        }
        if (a >= 10000D) {
            return SHORT.format(v / 10000D) + "\u4e07";
        }
        return SHORT.format(v);
    }

    /** 构建 lore（自动处理 & 颜色） */
    public static List<String> lore(String... lines) {
        List<String> out = new ArrayList<String>();
        if (lines != null) {
            for (String line : lines) {
                out.add(c(line));
            }
        }
        return out;
    }

    /** 信用评级 */
    public static String creditLevel(int score) {
        if (score >= 800) return "\u00a7aAAA";
        if (score >= 740) return "\u00a7aAA";
        if (score >= 680) return "\u00a7aA";
        if (score >= 620) return "\u00a7eB";
        if (score >= 560) return "\u00a76C";
        if (score >= 500) return "\u00a7cD";
        return "\u00a74E";
    }

    /** 进度条 */
    public static String bar(double ratio, int len, String fill, String empty) {
        if (ratio < 0) ratio = 0;
        if (ratio > 1) ratio = 1;
        int n = (int) Math.round(ratio * len);
        StringBuilder sb = new StringBuilder();
        sb.append(fill);
        for (int i = 0; i < len; i++) {
            if (i == n) sb.append(empty);
            sb.append('|');
        }
        sb.append("\u00a7r");
        return sb.toString();
    }

    /** 交易类型中文名 */
    public static String txName(String type) {
        if (type == null) return "\u5176\u4ed6";
        String t = type.toUpperCase(Locale.US);
        if (t.equals("DEPOSIT")) return "\u5b58\u6b3e";
        if (t.equals("WITHDRAW")) return "\u53d6\u6b3e";
        if (t.equals("LOAN_OUT")) return "\u653e\u6b3e";
        if (t.equals("REPAY")) return "\u8fd8\u6b3e";
        if (t.equals("INTEREST")) return "\u5229\u606f";
        if (t.equals("OVERDUE")) return "\u903e\u671f\u7f5a\u606f";
        if (t.equals("BAD_DEBT")) return "\u574f\u8d26";
        if (t.equals("TRANSFER")) return "\u8f6c\u8d26";
        if (t.equals("ADMIN")) return "\u7ba1\u7406\u8c03\u6574";
        return type;
    }

    /** 交易类型颜色 */
    public static String txColor(String type) {
        if (type == null) return "\u00a77";
        String t = type.toUpperCase(Locale.US);
        if (t.equals("DEPOSIT")) return "\u00a7a";
        if (t.equals("WITHDRAW")) return "\u00a76";
        if (t.equals("LOAN_OUT")) return "\u00a7b";
        if (t.equals("REPAY")) return "\u00a7a";
        if (t.equals("INTEREST")) return "\u00a7e";
        if (t.equals("OVERDUE")) return "\u00a7c";
        if (t.equals("BAD_DEBT")) return "\u00a74";
        return "\u00a77";
    }
}
