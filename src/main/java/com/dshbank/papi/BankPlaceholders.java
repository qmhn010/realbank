package com.dshbank.papi;

import com.dshbank.BankPlugin;
import com.dshbank.model.Account;
import com.dshbank.model.Loan;
import com.dshbank.util.Msg;
import com.dshbank.util.TimeUtil;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.List;

/**
 * PlaceholderAPI 变量（只读，不创建账户）：
 * %bank_deposit% %bank_wallet% %bank_limit% %bank_available%
 * %bank_debt% %bank_loans% %bank_next_due% %bank_rate%
 */
public class BankPlaceholders extends PlaceholderExpansion {

    private final BankPlugin plugin;

    public BankPlaceholders(BankPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "bank";
    }

    @Override
    public String getAuthor() {
        return "DSH";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null) {
            return "";
        }
        Account account = plugin.store().get(player.getUniqueId());
        long now = TimeUtil.hour();
        String key = params.toLowerCase();

        if (key.equals("deposit") || key.equals("balance")) {
            return account == null ? "0.00" : Msg.money(account.getDeposit());
        }
        if (key.equals("wallet") || key.equals("money")) {
            return Msg.money(plugin.eco().balance(player));
        }
        if (key.equals("limit") || key.equals("credit_limit")) {
            return account == null ? "0.00" : Msg.money(plugin.service().loanLimit(account));
        }
        if (key.equals("available")) {
            return account == null ? "0.00" : Msg.money(plugin.service().availableLimit(account));
        }
        if (key.equals("debt")) {
            return Msg.money(plugin.service().totalDebt(player.getUniqueId()));
        }
        if (key.equals("loans")) {
            return String.valueOf(plugin.service().openLoans(player.getUniqueId()).size());
        }
        if (key.equals("rate")) {
            return plugin.cfg().depositRateText();
        }
        if (key.equals("next_due")) {
            List<Loan> open = plugin.service().openLoans(player.getUniqueId());
            if (open.isEmpty()) {
                return "";
            }
            return TimeUtil.dateHour(open.get(0).getDueHour());
        }
        if (key.equals("next_due_amount")) {
            List<Loan> open = plugin.service().openLoans(player.getUniqueId());
            if (open.isEmpty()) {
                return "0.00";
            }
            return Msg.money(open.get(0).getRemaining());
        }
        if (key.equals("next_due_left")) {
            List<Loan> open = plugin.service().openLoans(player.getUniqueId());
            if (open.isEmpty()) {
                return "";
            }
            return TimeUtil.leftText(open.get(0).getDueHour());
        }
        return "";
    }

    /** 当前小时（供调试用，未注册到变量） */
    long nowHour() {
        return TimeUtil.hour();
    }
}
