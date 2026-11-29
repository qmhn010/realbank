package com.dshbank.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * 自定义 Holder，用于区分银行界面与普通箱子。
 */
public class BankGuiHolder implements InventoryHolder {

    public enum Page {
        MAIN,
        DEPOSIT,
        WITHDRAW,
        LOAN,
        LOAN_TERM,
        REPAY,
        REPAY_DETAIL,
        LOANS,
        HISTORY,
        RULES
    }

    private final Page page;
    private String loanId;
    private double amount;
    private Inventory inventory;

    public BankGuiHolder(Page page) {
        this(page, null, 0D);
    }

    public BankGuiHolder(Page page, String loanId, double amount) {
        this.page = page;
        this.loanId = loanId;
        this.amount = amount;
    }

    public Page getPage() {
        return page;
    }

    public String getLoanId() {
        return loanId;
    }

    public double getAmount() {
        return amount;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
