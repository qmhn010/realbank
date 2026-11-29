package com.dshbank.gui;

import com.dshbank.BankPlugin;
import com.dshbank.bank.BankService;
import com.dshbank.chat.ChatInput;
import com.dshbank.model.Loan;
import com.dshbank.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;

/**
 * 银行界面点击处理。
 */
public class GuiListener implements Listener {

    private final BankPlugin plugin;

    public GuiListener(BankPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof BankGuiHolder)) {
            return;
        }
        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        BankGuiHolder bankHolder = (BankGuiHolder) holder;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }
        handle(player, bankHolder, slot);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof BankGuiHolder) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------

    private void handle(Player player, BankGuiHolder holder, int slot) {
        if (slot == 49) {
            player.closeInventory();
            return;
        }
        if (slot == 45) {
            back(player, holder);
            return;
        }

        switch (holder.getPage()) {
            case MAIN:
                handleMain(player, slot);
                break;
            case DEPOSIT:
                handleDeposit(player, slot);
                break;
            case WITHDRAW:
                handleWithdraw(player, slot);
                break;
            case LOAN:
                handleLoan(player, slot);
                break;
            case LOAN_TERM:
                handleLoanTerm(player, holder, slot);
                break;
            case REPAY:
                handleRepay(player, slot);
                break;
            case REPAY_DETAIL:
                handleRepayDetail(player, holder, slot);
                break;
            case LOANS:
                handleLoans(player, slot);
                break;
            default:
                break;
        }
    }

    private void back(Player player, BankGuiHolder holder) {
        switch (holder.getPage()) {
            case DEPOSIT:
            case WITHDRAW:
            case LOAN:
            case REPAY:
            case LOANS:
            case HISTORY:
            case RULES:
            case LOAN_TERM:
                plugin.gui().openMain(player);
                break;
            case REPAY_DETAIL:
                plugin.gui().openRepay(player);
                break;
            default:
                plugin.gui().openMain(player);
                break;
        }
    }

    private void handleMain(Player player, int slot) {
        switch (slot) {
            case 19:
                plugin.gui().openDeposit(player);
                break;
            case 20:
                plugin.gui().openWithdraw(player);
                break;
            case 21:
                plugin.gui().openLoan(player);
                break;
            case 22:
                plugin.gui().openRepay(player);
                break;
            case 23:
                plugin.gui().openLoans(player);
                break;
            case 24:
                plugin.gui().openHistory(player);
                break;
            case 28:
                plugin.gui().openRules(player);
                break;
            default:
                break;
        }
    }

    private void handleDeposit(Player player, int slot) {
        int[] presets = BankGui.depositPresets();
        if (slot >= 19 && slot < 19 + presets.length) {
            doDeposit(player, presets[slot - 19]);
        } else if (slot == 25) {
            double all = plugin.service().wallet(player);
            if (all <= 0D) {
                player.sendMessage(Msg.c("&c\u94b1\u5305\u91cc\u6ca1\u6709\u53ef\u5b58\u7684\u94b1\u3002"));
                plugin.gui().openDeposit(player);
                return;
            }
            doDeposit(player, all);
        } else if (slot == 26) {
            requestInput(player, ChatInput.Action.DEPOSIT, "\u5b58\u5165");
        }
    }

    private void handleWithdraw(Player player, int slot) {
        int[] presets = BankGui.withdrawPresets();
        if (slot >= 19 && slot < 19 + presets.length) {
            doWithdraw(player, presets[slot - 19]);
        } else if (slot == 25) {
            double all = plugin.service().account(player).getDeposit();
            if (all <= 0D) {
                player.sendMessage(Msg.c("&c\u94f6\u884c\u91cc\u6ca1\u6709\u5b58\u6b3e\u3002"));
                plugin.gui().openWithdraw(player);
                return;
            }
            doWithdraw(player, all);
        } else if (slot == 26) {
            requestInput(player, ChatInput.Action.WITHDRAW, "\u53d6\u51fa");
        }
    }

    private void handleLoan(Player player, int slot) {
        int[] presets = BankGui.loanPresets();
        if (slot >= 19 && slot < 19 + presets.length) {
            double amount = presets[slot - 19];
            double available = plugin.service().availableLimit(plugin.service().account(player));
            if (amount > available) {
                player.sendMessage(Msg.c("&c\u8d85\u51fa\u53ef\u501f\u989d\u5ea6 " + plugin.service().money(available) + "\u3002"));
                plugin.gui().openLoan(player);
                return;
            }
            plugin.gui().openLoanTerm(player, amount);
        } else if (slot == 23) {
            requestInput(player, ChatInput.Action.LOAN_AMOUNT, "\u501f\u6b3e");
        }
    }

    private void handleLoanTerm(Player player, BankGuiHolder holder, int slot) {
        List<Integer> terms = plugin.cfg().loanTermsHours;
        int index = slot - 19;
        if (index < 0 || index >= terms.size()) {
            return;
        }
        int term = terms.get(index);
        BankService.Result result = plugin.service().takeLoan(player, holder.getAmount(), term);
        player.sendMessage(Msg.c((result.isSuccess() ? "&a" : "&c") + result.getMessage()));
        if (result.isSuccess()) {
            plugin.gui().openMain(player);
        } else {
            plugin.gui().openLoan(player);
        }
    }

    private void handleRepay(Player player, int slot) {
        List<Loan> open = plugin.service().openLoans(player.getUniqueId());
        int index = slot - 9;
        if (index < 0 || index >= open.size()) {
            return;
        }
        plugin.gui().openRepayDetail(player, open.get(index));
    }

    private void handleRepayDetail(Player player, BankGuiHolder holder, int slot) {
        if (slot != 19) {
            return;
        }
        Loan loan = plugin.service().loanById(holder.getLoanId());
        if (loan == null) {
            player.sendMessage(Msg.c("&c\u8d37\u6b3e\u4e0d\u5b58\u5728\u3002"));
            plugin.gui().openRepay(player);
            return;
        }
        BankService.Result result = plugin.service().repay(player, loan);
        player.sendMessage(Msg.c((result.isSuccess() ? "&a" : "&c") + result.getMessage()));
        plugin.gui().openRepay(player);
    }

    private void handleLoans(Player player, int slot) {
        List<Loan> list = plugin.service().loansOf(player.getUniqueId());
        int index = slot - 9;
        if (index < 0 || index >= list.size()) {
            return;
        }
        Loan loan = list.get(index);
        if (!loan.isClosed()) {
            plugin.gui().openRepayDetail(player, loan);
        }
    }

    // ------------------------------------------------------------------

    private void doDeposit(Player player, double amount) {
        BankService.Result result = plugin.service().deposit(player, amount);
        player.sendMessage(Msg.c((result.isSuccess() ? "&a" : "&c") + result.getMessage()));
        plugin.gui().openDeposit(player);
    }

    private void doWithdraw(Player player, double amount) {
        BankService.Result result = plugin.service().withdraw(player, amount);
        player.sendMessage(Msg.c((result.isSuccess() ? "&a" : "&c") + result.getMessage()));
        plugin.gui().openWithdraw(player);
    }

    private void requestInput(Player player, ChatInput.Action action, String label) {
        plugin.chatInputs().put(player.getUniqueId(), new ChatInput(player.getUniqueId(), action, 60000L));
        player.closeInventory();
        player.sendMessage(Msg.c("&e\u8bf7\u5728\u804a\u5929\u680f\u8f93\u5165" + label + "\u91d1\u989d\uff08\u4f8b\uff1a1000 / 1k / 2.5w\uff09\uff0c\u8f93\u5165 cancel \u53d6\u6d88\u3002"));
    }
}
