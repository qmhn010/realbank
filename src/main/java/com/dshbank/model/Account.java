package com.dshbank.model;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.UUID;

/**
 * 银行账户（简化版：只有存款与统计，没有信用分）。
 */
public class Account {

    public static final int MAX_TX = 120;

    private final UUID uuid;
    private String name;

    /** 银行存款（不是 Essentials 钱包余额） */
    private double deposit;

    /** 上次结算利息的小时序号 */
    private long lastSettleHour;

    private double totalDeposited;
    private double totalWithdrawn;
    private double totalBorrowed;
    private double totalRepaid;

    private final Deque<Tx> txs = new ArrayDeque<Tx>();

    public Account(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        this.lastSettleHour = 0L;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getDeposit() {
        return deposit;
    }

    public void setDeposit(double deposit) {
        this.deposit = Math.max(0D, deposit);
    }

    public void addDeposit(double amount) {
        this.deposit = Math.max(0D, this.deposit + amount);
        if (amount > 0D) {
            this.totalDeposited += amount;
        } else {
            this.totalWithdrawn += -amount;
        }
    }

    public long getLastSettleHour() {
        return lastSettleHour;
    }

    public void setLastSettleHour(long lastSettleHour) {
        this.lastSettleHour = lastSettleHour;
    }

    public double getTotalDeposited() {
        return totalDeposited;
    }

    public void setTotalDeposited(double totalDeposited) {
        this.totalDeposited = totalDeposited;
    }

    public double getTotalWithdrawn() {
        return totalWithdrawn;
    }

    public void setTotalWithdrawn(double totalWithdrawn) {
        this.totalWithdrawn = totalWithdrawn;
    }

    public double getTotalBorrowed() {
        return totalBorrowed;
    }

    public void setTotalBorrowed(double totalBorrowed) {
        this.totalBorrowed = totalBorrowed;
    }

    public double getTotalRepaid() {
        return totalRepaid;
    }

    public void setTotalRepaid(double totalRepaid) {
        this.totalRepaid = totalRepaid;
    }

    // ------------------------------------------------------------------

    public void addTx(Tx tx) {
        if (tx == null) {
            return;
        }
        txs.addFirst(tx);
        while (txs.size() > MAX_TX) {
            txs.removeLast();
        }
    }

    public Deque<Tx> getTxs() {
        return txs;
    }

    public void setTxs(Collection<Tx> list) {
        txs.clear();
        if (list != null) {
            for (Tx tx : list) {
                addTx(tx);
            }
        }
    }
}
