package com.dshbank.model;

import java.util.UUID;

/**
 * 贷款（简化版：到期一次性还本付息，逾期自动扣款）。
 */
public class Loan {

    private final String id;
    private final UUID uuid;
    private String name;

    /** 本金 */
    private double principal;

    /** 利息（一次性，固定） */
    private double interest;

    /** 期限（小时） */
    private int termHours;

    /** 放款小时序号 */
    private long startHour;

    /** 到期小时序号 */
    private long dueHour;

    /** 已还金额 */
    private double repaid;

    private boolean closed;

    public Loan(String id, UUID uuid, String name, double principal, double interest, int termHours, long startHour) {
        this.id = id;
        this.uuid = uuid;
        this.name = name;
        this.principal = principal;
        this.interest = interest;
        this.termHours = termHours;
        this.startHour = startHour;
        this.dueHour = startHour + termHours;
        this.repaid = 0D;
        this.closed = false;
    }

    public String getId() {
        return id;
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

    public double getPrincipal() {
        return principal;
    }

    public void setPrincipal(double principal) {
        this.principal = principal;
    }

    public double getInterest() {
        return interest;
    }

    public void setInterest(double interest) {
        this.interest = interest;
    }

    public int getTermHours() {
        return termHours;
    }

    public void setTermHours(int termHours) {
        this.termHours = termHours;
    }

    public long getStartHour() {
        return startHour;
    }

    public void setStartHour(long startHour) {
        this.startHour = startHour;
    }

    public long getDueHour() {
        return dueHour;
    }

    public void setDueHour(long dueHour) {
        this.dueHour = dueHour;
    }

    public double getRepaid() {
        return repaid;
    }

    public void setRepaid(double repaid) {
        this.repaid = Math.max(0D, repaid);
    }

    public boolean isClosed() {
        return closed;
    }

    public void setClosed(boolean closed) {
        this.closed = closed;
    }

    // ------------------------------------------------------------------

    /** 应还总额 = 本金 + 利息 */
    public double getTotal() {
        return principal + interest;
    }

    /** 还没还的钱 */
    public double getRemaining() {
        return Math.max(0D, getTotal() - repaid);
    }

    /** 是否已到期（按小时判定） */
    public boolean isDue(long nowHour) {
        return !closed && nowHour >= dueHour;
    }
}
