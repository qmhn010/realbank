package com.dshbank.core;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * 配置（利率按小时计算）。
 */
public class BankConfig {

    public final String currencySymbol;

    /** 存款小时利率，例如 0.0005 = 每小时 0.05% */
    public final double depositHourlyRate;
    public final double depositMaxBalance;

    /** 贷款小时利率，利息 = 本金 * 小时利率 * 期限小时 */
    public final double loanHourlyRate;
    public final double loanMinAmount;
    public final double loanMaxAmount;
    public final List<Integer> loanTermsHours;

    /** 可借额度 = base-limit + 存款 * per-deposit，最高 max-amount */
    public final double loanBaseLimit;
    public final double loanPerDeposit;
    public final int loanMaxActive;

    /** 存款时是否允许把 Essentials 余额扣成负数（透支） */
    public final boolean allowNegativeDeposit;

    /** 距离上次结算，最多补多少小时利息（防止离线太久爆息） */
    public final int maxCatchupHours;

    public final int settleCheckSeconds;
    public final int guiRefreshSeconds;
    public final int txHistory;

    public BankConfig(FileConfiguration c) {
        this.currencySymbol = c.getString("currency-symbol", "\uff04");
        this.depositHourlyRate = Math.max(0D, c.getDouble("deposit.hourly-rate", 0.0005D));
        this.depositMaxBalance = Math.max(0D, c.getDouble("deposit.max-balance", 10000000D));
        this.loanHourlyRate = Math.max(0D, c.getDouble("loan.hourly-rate", 0.001D));
        this.loanMinAmount = Math.max(1D, c.getDouble("loan.min-amount", 500D));
        this.loanMaxAmount = Math.max(this.loanMinAmount, c.getDouble("loan.max-amount", 500000D));
        this.loanTermsHours = loadTerms(c);
        this.loanBaseLimit = Math.max(0D, c.getDouble("loan.base-limit", 2000D));
        this.loanPerDeposit = Math.max(0D, c.getDouble("loan.per-deposit", 0.5D));
        this.loanMaxActive = Math.max(1, c.getInt("loan.max-active", 2));
        this.allowNegativeDeposit = c.getBoolean("economy.allow-negative-deposit", true);
        this.maxCatchupHours = Math.max(1, c.getInt("settle.max-catchup-hours", 72));
        this.settleCheckSeconds = Math.max(10, c.getInt("settle.check-seconds", 60));
        this.guiRefreshSeconds = Math.max(1, c.getInt("gui.refresh-seconds", 5));
        this.txHistory = Math.max(10, c.getInt("limits.tx-history", 120));
    }

    private List<Integer> loadTerms(FileConfiguration c) {
        List<Integer> out = new ArrayList<Integer>();
        List<Integer> raw = c.getIntegerList("loan.terms-hours");
        if (raw != null) {
            for (Integer v : raw) {
                if (v != null && v > 0 && !out.contains(v)) {
                    out.add(v);
                }
            }
        }
        if (out.isEmpty()) {
            out.add(24);
            out.add(72);
            out.add(168);
        }
        return out;
    }

    /** 存钱每小时 0.05% 这种中文描述 */
    public String depositRateText() {
        return String.format("%.4f%%", depositHourlyRate * 100D);
    }

    public String loanRateText() {
        return String.format("%.4f%%", loanHourlyRate * 100D);
    }
}
