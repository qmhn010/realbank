package com.dshbank.bank;

import com.dshbank.core.BankConfig;
import com.dshbank.core.EconomyBridge;
import com.dshbank.model.Account;
import com.dshbank.model.Loan;
import com.dshbank.model.Tx;
import com.dshbank.store.BankStore;
import com.dshbank.util.Msg;
import com.dshbank.util.TimeUtil;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 银行业务（简化版）：
 * - 存款按小时计息，利息直接加到银行存款里；
 * - 借款到期一次性还本付息，逾期未还自动从 Essentials 钱包扣款（允许扣成负数）。
 */
public class BankService {

    private final BankConfig cfg;
    private final BankStore store;
    private final EconomyBridge eco;

    public BankService(BankConfig cfg, BankStore store, EconomyBridge eco) {
        this.cfg = cfg;
        this.store = store;
        this.eco = eco;
    }

    // ------------------------------------------------------------------ 基础

    public Account account(Player player) {
        return store.getOrCreate(player.getUniqueId(), player.getName());
    }

    public Account account(OfflinePlayer player) {
        return store.getOrCreate(player.getUniqueId(), player.getName());
    }

    public double wallet(OfflinePlayer player) {
        return eco.balance(player);
    }

    /** 可借额度上限 = 基础额度 + 存款 * 系数（不超过 max-amount） */
    public double loanLimit(Account account) {
        double limit = cfg.loanBaseLimit + account.getDeposit() * cfg.loanPerDeposit;
        return Math.min(cfg.loanMaxAmount, Math.max(0D, limit));
    }

    /** 当前未结清贷款的应还合计 */
    public double totalDebt(UUID uuid) {
        double sum = 0D;
        for (Loan loan : openLoans(uuid)) {
            sum += loan.getRemaining();
        }
        return round2(sum);
    }

    /** 还能借多少 */
    public double availableLimit(Account account) {
        return Math.max(0D, round2(loanLimit(account) - totalDebt(account.getUuid())));
    }

    public List<Loan> loansOf(UUID uuid) {
        List<Loan> out = new ArrayList<Loan>();
        for (Loan loan : store.loans()) {
            if (loan.getUuid().equals(uuid)) {
                out.add(loan);
            }
        }
        Collections.sort(out, new Comparator<Loan>() {
            @Override
            public int compare(Loan a, Loan b) {
                return Long.compare(b.getStartHour(), a.getStartHour());
            }
        });
        return out;
    }

    public List<Loan> openLoans(UUID uuid) {
        List<Loan> out = new ArrayList<Loan>();
        for (Loan loan : store.loans()) {
            if (!loan.isClosed() && loan.getUuid().equals(uuid)) {
                out.add(loan);
            }
        }
        Collections.sort(out, new Comparator<Loan>() {
            @Override
            public int compare(Loan a, Loan b) {
                return Long.compare(a.getDueHour(), b.getDueHour());
            }
        });
        return out;
    }

    public Loan loanById(String id) {
        if (id == null) {
            return null;
        }
        for (Loan loan : store.loans()) {
            if (id.equalsIgnoreCase(loan.getId())) {
                return loan;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ 存款

    public Result deposit(Player player, double amount) {
        if (amount <= 0D) {
            return Result.fail("\u91d1\u989d\u5fc5\u987b\u5927\u4e8e 0\u3002");
        }
        if (!eco.ready()) {
            return Result.fail("\u7ecf\u6d4e\u7cfb\u7edf\u672a\u5c31\u7eea\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5\u3002");
        }
        Account account = account(player);
        if (account.getDeposit() + amount > cfg.depositMaxBalance) {
            return Result.fail("\u8d85\u51fa\u5b58\u6b3e\u4e0a\u9650 " + money(cfg.depositMaxBalance) + "\u3002");
        }
        double wallet = wallet(player);
        if (!cfg.allowNegativeDeposit && wallet < amount) {
            return Result.fail("\u94b1\u5305\u4f59\u989d\u4e0d\u8db3\uff08" + money(wallet) + "\uff09\u3002");
        }
        EconomyResponse response = eco.withdraw(player, amount, cfg.allowNegativeDeposit);
        if (response == null || !response.transactionSuccess()) {
            return Result.fail("\u5b58\u6b3e\u5931\u8d25\uff1a" + (response == null ? "\u7ecf\u6d4e\u9519\u8bef" : response.errorMessage));
        }
        account.addDeposit(amount);
        account.addTx(new Tx(System.currentTimeMillis(), "DEPOSIT", amount, wallet(player), "\u5b58\u5165"));
        store.markDirty();
        return Result.ok("\u5df2\u5b58\u5165 " + money(amount) + "\uff0c\u5f53\u524d\u5b58\u6b3e " + money(account.getDeposit()) + "\u3002");
    }

    public Result withdraw(Player player, double amount) {
        if (amount <= 0D) {
            return Result.fail("\u91d1\u989d\u5fc5\u987b\u5927\u4e8e 0\u3002");
        }
        Account account = account(player);
        if (account.getDeposit() < amount) {
            return Result.fail("\u5b58\u6b3e\u4e0d\u8db3\uff0c\u5f53\u524d\u53ef\u53d6 " + money(account.getDeposit()) + "\u3002");
        }
        EconomyResponse response = eco.deposit(player, amount);
        if (response == null || !response.transactionSuccess()) {
            return Result.fail("\u53d6\u6b3e\u5931\u8d25\uff1a" + (response == null ? "\u7ecf\u6d4e\u9519\u8bef" : response.errorMessage));
        }
        account.addDeposit(-amount);
        account.addTx(new Tx(System.currentTimeMillis(), "WITHDRAW", amount, wallet(player), "\u53d6\u51fa"));
        store.markDirty();
        return Result.ok("\u5df2\u53d6\u51fa " + money(amount) + "\uff0c\u5269\u4f59\u5b58\u6b3e " + money(account.getDeposit()) + "\u3002");
    }

    // ------------------------------------------------------------------ 贷款

    public Result takeLoan(Player player, double amount, int termHours) {
        if (amount < cfg.loanMinAmount) {
            return Result.fail("\u6700\u4f4e\u501f\u6b3e " + money(cfg.loanMinAmount) + "\u3002");
        }
        if (amount > cfg.loanMaxAmount) {
            return Result.fail("\u6700\u9ad8\u501f\u6b3e " + money(cfg.loanMaxAmount) + "\u3002");
        }
        if (termHours <= 0) {
            return Result.fail("\u671f\u9650\u65e0\u6548\u3002");
        }
        if (!eco.ready()) {
            return Result.fail("\u7ecf\u6d4e\u7cfb\u7edf\u672a\u5c31\u7eea\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5\u3002");
        }
        Account account = account(player);
        List<Loan> open = openLoans(player.getUniqueId());
        if (open.size() >= cfg.loanMaxActive) {
            return Result.fail("\u6700\u591a\u540c\u65f6 " + cfg.loanMaxActive + " \u7b14\u672a\u8fd8\u8d37\u6b3e\uff0c\u8bf7\u5148\u8fd8\u6e05\u3002");
        }
        double available = availableLimit(account);
        if (amount > available) {
            return Result.fail("\u8d85\u51fa\u53ef\u501f\u989d\u5ea6 " + money(available) + "\uff08\u53ef\u501f\u989d\u5ea6\u968f\u5b58\u6b3e\u589e\u52a0\uff09\u3002");
        }
        double interest = round2(amount * cfg.loanHourlyRate * termHours);
        long nowHour = TimeUtil.hour();
        String id = UUID.randomUUID().toString().substring(0, 8);
        Loan loan = new Loan(id, player.getUniqueId(), player.getName(), amount, interest, termHours, nowHour);
        store.loans().add(loan);
        EconomyResponse response = eco.deposit(player, amount);
        if (response == null || !response.transactionSuccess()) {
            store.loans().remove(loan);
            return Result.fail("\u653e\u6b3e\u5931\u8d25\uff1a" + (response == null ? "\u7ecf\u6d4e\u9519\u8bef" : response.errorMessage));
        }
        account.setTotalBorrowed(account.getTotalBorrowed() + amount);
        account.addTx(new Tx(System.currentTimeMillis(), "LOAN_OUT", amount, wallet(player), "\u501f\u6b3e " + TimeUtil.hoursText(termHours)));
        store.markDirty();
        return Result.ok("\u5df2\u653e\u6b3e " + money(amount) + "\uff0c" + TimeUtil.hoursText(termHours)
                + "\u540e\u5e94\u8fd8 " + money(loan.getTotal()) + "\uff08\u5229\u606f " + money(interest) + "\uff09\u3002");
    }

    /** 手动还清：余额不足时允许扣成负数（与到期自动扣款一致） */
    public Result repay(Player player, Loan loan) {
        if (loan == null || loan.isClosed()) {
            return Result.fail("\u8d37\u6b3e\u4e0d\u5b58\u5728\u6216\u5df2\u8fd8\u6e05\u3002");
        }
        if (!loan.getUuid().equals(player.getUniqueId())) {
            return Result.fail("\u8fd9\u4e0d\u662f\u4f60\u7684\u8d37\u6b3e\u3002");
        }
        double due = loan.getRemaining();
        EconomyResponse response = eco.withdraw(player, due, true);
        if (response == null || !response.transactionSuccess()) {
            return Result.fail("\u8fd8\u6b3e\u5931\u8d25\uff1a" + (response == null ? "\u7ecf\u6d4e\u9519\u8bef" : response.errorMessage));
        }
        loan.setRepaid(loan.getTotal());
        loan.setClosed(true);
        Account account = account(player);
        account.setTotalRepaid(account.getTotalRepaid() + due);
        account.addTx(new Tx(System.currentTimeMillis(), "REPAY", due, wallet(player), "\u8fd8\u6e05\u8d37\u6b3e"));
        store.markDirty();
        return Result.ok("\u5df2\u8fd8\u6e05 " + money(due) + "\uff0c\u94b1\u5305\u4f59\u989d " + money(wallet(player)) + "\u3002");
    }

    // ------------------------------------------------------------------ 结算

    /**
     * 每小时结算：先给所有账户算存款利息，再处理到期贷款（自动扣款，允许负数）。
     *
     * @return 发生变化的账户 / 贷款数量
     */
    public int settleAll(long nowHour) {
        int changed = 0;
        for (Account account : store.accounts()) {
            if (settleAccount(account, nowHour)) {
                changed++;
            }
        }
        changed += settleLoans(nowHour);
        if (changed > 0) {
            store.markDirty();
        }
        return changed;
    }

    /** 按小时给单个账户结息（单利，补算上限 max-catchup-hours） */
    public boolean settleAccount(Account account, long nowHour) {
        long last = account.getLastSettleHour();
        if (last <= 0L) {
            account.setLastSettleHour(nowHour);
            return false;
        }
        long hours = nowHour - last;
        if (hours <= 0L) {
            return false;
        }
        if (hours > cfg.maxCatchupHours) {
            hours = cfg.maxCatchupHours;
        }
        double interest = round2(account.getDeposit() * cfg.depositHourlyRate * hours);
        account.setLastSettleHour(nowHour);
        if (interest <= 0D) {
            return false;
        }
        account.setDeposit(account.getDeposit() + interest);
        account.addTx(new Tx(System.currentTimeMillis(), "INTEREST", interest, account.getDeposit(),
                hours + " \u5c0f\u65f6\u5229\u606f"));
        return true;
    }

    /** 到期贷款自动扣款（允许把钱包扣成负数），扣款失败的保留到下次重试 */
    public int settleLoans(long nowHour) {
        int changed = 0;
        for (Loan loan : store.loans()) {
            if (!loan.isDue(nowHour)) {
                continue;
            }
            double due = loan.getRemaining();
            if (due <= 0D) {
                loan.setClosed(true);
                changed++;
                continue;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer(loan.getUuid());
            EconomyResponse response = eco.withdraw(target, due, true);
            if (response != null && response.transactionSuccess()) {
                loan.setRepaid(loan.getTotal());
                loan.setClosed(true);
                Account account = store.getOrCreate(loan.getUuid(), loan.getName());
                account.setTotalRepaid(account.getTotalRepaid() + due);
                account.addTx(new Tx(System.currentTimeMillis(), "REPAY", due, wallet(target),
                        "\u5230\u671f\u81ea\u52a8\u6263\u6b3e"));
                changed++;
                Bukkit.getLogger().info("[RealBank] \u8d37\u6b3e " + loan.getId() + " \u5230\u671f\uff0c\u81ea\u52a8\u6263\u6b3e "
                        + money(due) + "\uff08" + loan.getName() + "\uff09");
                Player online = Bukkit.getPlayer(loan.getUuid());
                if (online != null && online.isOnline()) {
                    online.sendMessage(Msg.c("&c\u4f60\u7684\u8d37\u6b3e\u5df2\u5230\u671f\uff0c\u81ea\u52a8\u6263\u6b3e "
                            + money(due) + "\uff0c\u5f53\u524d\u94b1\u5305 " + money(wallet(online)) + "\u3002"));
                }
            }
        }
        return changed;
    }

    /** 管理员直接调整钱包（不走银行账户） */
    public Result adminAdjust(Player player, double amount) {
        if (amount == 0D) {
            return Result.fail("\u91d1\u989d\u4e0d\u80fd\u4e3a 0\u3002");
        }
        EconomyResponse response;
        if (amount > 0D) {
            response = eco.deposit(player, amount);
        } else {
            response = eco.withdraw(player, -amount, true);
        }
        if (response == null || !response.transactionSuccess()) {
            return Result.fail("\u64cd\u4f5c\u5931\u8d25\uff1a" + (response == null ? "\u7ecf\u6d4e\u9519\u8bef" : response.errorMessage));
        }
        account(player).addTx(new Tx(System.currentTimeMillis(), "ADMIN", amount, wallet(player), "\u7ba1\u7406\u8c03\u6574"));
        store.markDirty();
        return Result.ok("\u5df2\u8c03\u6574 " + money(amount) + "\uff0c\u5f53\u524d\u94b1\u5305 " + money(wallet(player)) + "\u3002");
    }

    // ------------------------------------------------------------------ 工具

    public String money(double v) {
        return Msg.money(v);
    }

    public static double round2(double v) {
        return Math.round(v * 100D) / 100D;
    }

    /** 操作结果 */
    public static final class Result {

        private final boolean success;
        private final String message;

        private Result(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public static Result ok(String message) {
            return new Result(true, message);
        }

        public static Result fail(String message) {
            return new Result(false, message);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }
    }
}
