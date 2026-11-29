package com.dshbank.model;

/**
 * 一条交易流水。
 */
public class Tx {

    private final long time;
    private final String type;
    private final double amount;
    private final double after;
    private final String note;

    public Tx(long time, String type, double amount, double after, String note) {
        this.time = time;
        this.type = type;
        this.amount = amount;
        this.after = after;
        this.note = note == null ? "" : note;
    }

    public long getTime() {
        return time;
    }

    public String getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public double getAfter() {
        return after;
    }

    public String getNote() {
        return note;
    }
}
