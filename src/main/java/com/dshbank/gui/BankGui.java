package com.dshbank.gui;

import com.dshbank.BankPlugin;
import com.dshbank.bank.BankService;
import com.dshbank.core.BankConfig;
import com.dshbank.core.EconomyBridge;
import com.dshbank.model.Account;
import com.dshbank.model.Loan;
import com.dshbank.model.Tx;
import com.dshbank.util.Items;
import com.dshbank.util.Msg;
import com.dshbank.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 银行界面（54 格箱子）。
 */
public class BankGui {

    private static final SimpleDateFormat TX_TIME = new SimpleDateFormat("MM-dd HH:mm");

    private static final int[] DEPOSIT_PRESETS = {100, 500, 1000, 5000, 10000, 50000};
    private static final int[] WITHDRAW_PRESETS = {100, 500, 1000, 5000, 10000, 50000};
    private static final int[] LOAN_PRESETS = {1000, 5000, 10000, 50000};

    private final BankPlugin plugin;

    public BankGui(BankPlugin plugin) {
        this.plugin = plugin;
    }

    private BankService service() {
        return plugin.service();
    }

    private BankConfig cfg() {
        return plugin.cfg();
    }

    private EconomyBridge eco() {
        return plugin.eco();
    }

    // ------------------------------------------------------------------ 入口

    public void open(Player player, BankGuiHolder holder) {
        Inventory inv = Bukkit.createInventory(holder, 54, title(holder.getPage()));
        holder.setInventory(inv);
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, Items.filler());
        }
        render(player, holder, inv);
        player.openInventory(inv);
    }

    public void openMain(Player player) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.MAIN));
    }

    public void openDeposit(Player player) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.DEPOSIT));
    }

    public void openWithdraw(Player player) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.WITHDRAW));
    }

    public void openLoan(Player player) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.LOAN));
    }

    public void openLoanTerm(Player player, double amount) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.LOAN_TERM, null, amount));
    }

    public void openRepay(Player player) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.REPAY));
    }

    public void openRepayDetail(Player player, Loan loan) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.REPAY_DETAIL, loan.getId(), 0D));
    }

    public void openLoans(Player player) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.LOANS));
    }

    public void openHistory(Player player) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.HISTORY));
    }

    public void openRules(Player player) {
        open(player, new BankGuiHolder(BankGuiHolder.Page.RULES));
    }

    // ------------------------------------------------------------------ 标题

    private String title(BankGuiHolder.Page page) {
        String name;
        switch (page) {
            case DEPOSIT:
                name = "\u5b58\u6b3e";
                break;
            case WITHDRAW:
                name = "\u53d6\u6b3e";
                break;
            case LOAN:
                name = "\u501f\u6b3e";
                break;
            case LOAN_TERM:
                name = "\u9009\u671f\u9650";
                break;
            case REPAY:
                name = "\u8fd8\u6b3e";
                break;
            case REPAY_DETAIL:
                name = "\u8d37\u6b3e\u8be6\u60c5";
                break;
            case LOANS:
                name = "\u6211\u7684\u8d37\u6b3e";
                break;
            case HISTORY:
                name = "\u4ea4\u6613\u8bb0\u5f55";
                break;
            case RULES:
                name = "\u89c4\u5219";
                break;
            default:
                name = "\u4e3b\u83dc\u5355";
                break;
        }
        return Msg.c("&8[&6\u94f6\u884c&8] &7" + name);
    }

    // ------------------------------------------------------------------ 渲染

    private void render(Player player, BankGuiHolder holder, Inventory inv) {
        switch (holder.getPage()) {
            case DEPOSIT:
                renderDeposit(player, inv);
                break;
            case WITHDRAW:
                renderWithdraw(player, inv);
                break;
            case LOAN:
                renderLoan(player, inv);
                break;
            case LOAN_TERM:
                renderLoanTerm(player, inv, holder.getAmount());
                break;
            case REPAY:
                renderRepay(player, inv);
                break;
            case REPAY_DETAIL:
                renderRepayDetail(player, inv, holder.getLoanId());
                break;
            case LOANS:
                renderLoans(player, inv);
                break;
            case HISTORY:
                renderHistory(player, inv);
                break;
            case RULES:
                renderRules(inv);
                break;
            default:
                renderMain(player, inv);
                break;
        }
        basicButtons(inv, holder.getPage());
    }

    private void basicButtons(Inventory inv, BankGuiHolder.Page page) {
        if (page != BankGuiHolder.Page.MAIN) {
            inv.setItem(45, Items.of(Items.mat("ARROW"), "&e\u8fd4\u56de", "&7\u70b9\u51fb\u8fd4\u56de\u4e0a\u4e00\u9875"));
        }
        inv.setItem(49, Items.of(Items.mat("BARRIER", "BEDROCK"), "&c\u5173\u95ed", "&7\u5173\u95ed\u94f6\u884c\u754c\u9762"));
    }

    // 主菜单 -----------------------------------------------------------------

    private void renderMain(Player player, Inventory inv) {
        Account account = service().account(player);
        double wallet = service().wallet(player);
        double debt = service().totalDebt(player.getUniqueId());
        double limit = service().loanLimit(account);
        double available = service().availableLimit(account);

        inv.setItem(4, Items.head(player.getName(), "&6" + player.getName(),
                "&7\u94b1\u5305\u4f59\u989d\uff1a&f" + service().money(wallet),
                "&7\u94f6\u884c\u5b58\u6b3e\uff1a&a" + service().money(account.getDeposit()),
                "&7\u53ef\u501f\u989d\u5ea6\uff1a&b" + service().money(available) + " &8/ &7" + service().money(limit),
                "&7\u672a\u8fd8\u8d37\u6b3e\uff1a&c" + service().money(debt),
                "",
                "&8\u5b58\u6b3e\u5229\u7387 " + cfg().depositRateText() + "/\u5c0f\u65f6"));

        inv.setItem(19, Items.of(Items.mat("EMERALD"), "&a\u5b58\u6b3e",
                "&7\u628a\u94b1\u5305\u91cc\u7684\u94b1\u5b58\u8fdb\u94f6\u884c",
                "&7\u6bcf\u5c0f\u65f6\u6309\u5b58\u6b3e\u989d\u8ba1\u606f",
                "&8\u5229\u7387 " + cfg().depositRateText() + "/\u5c0f\u65f6"));
        inv.setItem(20, Items.of(Items.mat("GOLD_INGOT"), "&6\u53d6\u6b3e",
                "&7\u628a\u94f6\u884c\u91cc\u7684\u94b1\u53d6\u56de\u94b1\u5305",
                "&7\u5f53\u524d\u5b58\u6b3e\uff1a&f" + service().money(account.getDeposit())));
        inv.setItem(21, Items.of(Items.mat("PAPER"), "&b\u501f\u6b3e",
                "&7\u5411\u94f6\u884c\u501f\u94b1\uff0c\u5230\u671f\u8fd8\u672c\u4ed8\u606f",
                "&7\u53ef\u501f\uff1a&b" + service().money(available),
                "&7\u5229\u7387\uff1a&f" + cfg().loanRateText() + "/\u5c0f\u65f6"));
        inv.setItem(22, Items.of(Items.mat("GOLD_BLOCK", "GOLD_INGOT"), "&e\u8fd8\u6b3e",
                "&7\u63d0\u524d\u8fd8\u6e05\u8d37\u6b3e",
                "&7\u672a\u8fd8\u8d37\u6b3e\uff1a&c" + service().money(debt)));
        inv.setItem(23, Items.of(Items.mat("BOOK", "PAPER"), "&d\u6211\u7684\u8d37\u6b3e",
                "&7\u67e5\u770b\u501f\u6b3e\u8bb0\u5f55\u4e0e\u5230\u671f\u65f6\u95f4"));
        inv.setItem(24, Items.of(Items.mat("MAP", "PAPER"), "&f\u4ea4\u6613\u8bb0\u5f55",
                "&7\u67e5\u770b\u6700\u8fd1\u7684\u5b58\u53d6\u6b3e\u3001\u501f\u8fd8\u6b3e\u8bb0\u5f55"));
        inv.setItem(28, Items.of(Items.mat("BOOK_AND_QUILL", "WRITABLE_BOOK", "BOOK"), "&e\u94f6\u884c\u89c4\u5219",
                "&7\u5b58\u6b3e\u3001\u8d37\u6b3e\u3001\u9000\u671f\u89c4\u5219\u8bf4\u660e"));

        String dueHint = openDueHint(player);
        inv.setItem(45, Items.of(Items.mat("PAPER"), "&7\u63d0\u793a", dueHint));
    }

    private String openDueHint(Player player) {
        List<Loan> open = service().openLoans(player.getUniqueId());
        if (open.isEmpty()) {
            return "&7\u5f53\u524d\u6ca1\u6709\u672a\u8fd8\u8d37\u6b3e";
        }
        Loan first = open.get(0);
        return "&7\u6700\u8fd1\u4e00\u7b14\u8d37\u6b3e\uff1a&f" + TimeUtil.dateHour(first.getDueHour())
                + " &8(" + TimeUtil.leftText(first.getDueHour()) + "&8)";
    }

    // 存款 -------------------------------------------------------------------

    private void renderDeposit(Player player, Inventory inv) {
        Account account = service().account(player);
        double wallet = service().wallet(player);

        inv.setItem(4, Items.of(Items.mat("EMERALD"), "&a\u5b58\u6b3e",
                "&7\u94b1\u5305\uff1a&f" + service().money(wallet),
                "&7\u5b58\u6b3e\uff1a&a" + service().money(account.getDeposit()),
                "&8\u6bcf\u5c0f\u65f6 " + cfg().depositRateText()));

        for (int i = 0; i < DEPOSIT_PRESETS.length; i++) {
            int amount = DEPOSIT_PRESETS[i];
            String name = amount % 10000 == 0
                    ? "&a" + (amount / 10000) + "\u4e07"
                    : "&a" + Msg.money(amount);
            inv.setItem(19 + i, Items.of(Items.mat("GOLD_INGOT"), "\u5b58\u5165 " + name,
                    "&7\u5b58\u5165 &f" + Msg.money(amount),
                    "&7\u94b1\u5305\uff1a&f" + service().money(wallet)));
        }
        inv.setItem(25, Items.of(Items.mat("DIAMOND_BLOCK", "DIAMOND"), "&b\u5b58\u5165\u5168\u90e8",
                "&7\u628a\u94b1\u5305\u91cc\u7684\u94b1\u5168\u5b58\u8fdb\u53bb",
                "&7\u94b1\u5305\uff1a&f" + service().money(wallet)));
        inv.setItem(26, Items.of(Items.mat("NAME_TAG"), "&e\u81ea\u5b9a\u4e49\u91d1\u989d",
                "&7\u5728\u804a\u5929\u680f\u8f93\u5165\u91d1\u989d",
                "&7\u4f8b\uff1a1000 / 1k / 2.5w"));
    }

    // 取款 -------------------------------------------------------------------

    private void renderWithdraw(Player player, Inventory inv) {
        Account account = service().account(player);
        double deposit = account.getDeposit();

        inv.setItem(4, Items.of(Items.mat("GOLD_INGOT"), "&6\u53d6\u6b3e",
                "&7\u5b58\u6b3e\uff1a&a" + service().money(deposit),
                "&7\u94b1\u5305\uff1a&f" + service().money(service().wallet(player))));

        for (int i = 0; i < WITHDRAW_PRESETS.length; i++) {
            int amount = WITHDRAW_PRESETS[i];
            inv.setItem(19 + i, Items.of(Items.mat("GOLD_INGOT"), "\u53d6\u51fa &6" + Msg.money(amount),
                    "&7\u53d6\u51fa &f" + Msg.money(amount),
                    deposit >= amount ? "&7\u53ef\u53d6" : "&c\u5b58\u6b3e\u4e0d\u8db3"));
        }
        inv.setItem(25, Items.of(Items.mat("DIAMOND_BLOCK", "DIAMOND"), "&b\u53d6\u51fa\u5168\u90e8",
                "&7\u628a\u5b58\u6b3e\u5168\u90e8\u53d6\u56de",
                "&7\u5b58\u6b3e\uff1a&a" + service().money(deposit)));
        inv.setItem(26, Items.of(Items.mat("NAME_TAG"), "&e\u81ea\u5b9a\u4e49\u91d1\u989d",
                "&7\u5728\u804a\u5929\u680f\u8f93\u5165\u91d1\u989d",
                "&7\u4f8b\uff1a500 / 5k"));
    }

    // 借款 -------------------------------------------------------------------

    private void renderLoan(Player player, Inventory inv) {
        Account account = service().account(player);
        double available = service().availableLimit(account);
        double min = cfg().loanMinAmount;

        inv.setItem(4, Items.of(Items.mat("PAPER"), "&b\u501f\u6b3e",
                "&7\u53ef\u501f\u989d\u5ea6\uff1a&b" + service().money(available),
                "&7\u5355\u7b14\uff1a&f" + service().money(min) + " ~ " + service().money(cfg().loanMaxAmount),
                "&7\u5229\u7387\uff1a&f" + cfg().loanRateText() + "/\u5c0f\u65f6",
                "&7\u5230\u671f\u81ea\u52a8\u4ece\u94b1\u5305\u6263\u6b3e\uff08\u53ef\u8d1f\uff09"));

        for (int i = 0; i < LOAN_PRESETS.length; i++) {
            int amount = LOAN_PRESETS[i];
            boolean ok = amount >= min && amount <= available;
            inv.setItem(19 + i, Items.of(ok ? Items.mat("PAPER") : Items.mat("PAPER"),
                    (ok ? "&b" : "&8") + "\u501f " + Msg.money(amount),
                    ok ? "&7\u70b9\u51fb\u9009\u62e9\u671f\u9650" : "&c\u8d85\u51fa\u53ef\u501f\u989d\u5ea6",
                    "&7\u53ef\u501f\uff1a&b" + service().money(available)));
        }
        inv.setItem(23, Items.of(Items.mat("NAME_TAG"), "&e\u81ea\u5b9a\u4e49\u91d1\u989d",
                "&7\u5728\u804a\u5929\u680f\u8f93\u5165\u91d1\u989d",
                "&7\u4f8b\uff1a1000 / 1w"));
    }

    private void renderLoanTerm(Player player, Inventory inv, double amount) {
        inv.setItem(4, Items.of(Items.mat("PAPER"), "&b\u501f\u6b3e\u91d1\u989d",
                "&7\u672c\u91d1\uff1a&f" + service().money(amount),
                "&7\u5229\u7387\uff1a&f" + cfg().loanRateText() + "/\u5c0f\u65f6",
                "&7\u9009\u4e00\u4e2a\u671f\u9650\uff0c\u5230\u671f\u8fd8\u672c\u4ed8\u606f"));

        List<Integer> terms = cfg().loanTermsHours;
        for (int i = 0; i < terms.size() && i < 27; i++) {
            int hours = terms.get(i);
            double interest = BankService.round2(amount * cfg().loanHourlyRate * hours);
            inv.setItem(19 + i, Items.of(Items.mat("CLOCK", "WATCH", "COMPASS"),
                    "&a" + TimeUtil.hoursText(hours),
                    "&7\u672c\u91d1\uff1a&f" + service().money(amount),
                    "&7\u5229\u606f\uff1a&e" + service().money(interest),
                    "&7\u5230\u671f\u5e94\u8fd8\uff1a&c" + service().money(amount + interest),
                    "",
                    "&8\u5230\u671f\u672a\u8fd8\u4f1a\u81ea\u52a8\u6263\u6b3e\uff08\u53ef\u8d1f\uff09"));
        }
    }

    // 还款 -------------------------------------------------------------------

    private void renderRepay(Player player, Inventory inv) {
        List<Loan> open = service().openLoans(player.getUniqueId());
        inv.setItem(4, Items.of(Items.mat("GOLD_BLOCK", "GOLD_INGOT"), "&e\u8fd8\u6b3e",
                "&7\u672a\u8fd8\u8d37\u6b3e\uff1a&c" + service().money(service().totalDebt(player.getUniqueId())),
                "&7\u70b9\u51fb\u4e0b\u9762\u7684\u8d37\u6b3e\u8fd8\u6e05"));

        if (open.isEmpty()) {
            inv.setItem(22, Items.of(Items.mat("EMERALD"), "&a\u6ca1\u6709\u672a\u8fd8\u8d37\u6b3e",
                    "&7\u4f60\u5f53\u524d\u4e0d\u6b20\u94b6\u884c\u4efb\u4f55\u94b1"));
            return;
        }
        for (int i = 0; i < open.size() && i < 36; i++) {
            Loan loan = open.get(i);
            inv.setItem(9 + i, loanIcon(loan, player));
        }
    }

    private void renderRepayDetail(Player player, Inventory inv, String loanId) {
        Loan loan = service().loanById(loanId);
        if (loan == null) {
            inv.setItem(22, Items.of(Items.mat("BARRIER", "BEDROCK"), "&c\u8d37\u6b3e\u4e0d\u5b58\u5728"));
            return;
        }
        double due = loan.getRemaining();
        double wallet = service().wallet(player);
        inv.setItem(19, Items.of(Items.mat("EMERALD"), "&a\u8fd8\u6e05",
                "&7\u5e94\u8fd8\uff1a&f" + service().money(due),
                "&7\u94b1\u5305\uff1a&f" + service().money(wallet),
                wallet < due ? "&c\u94b1\u5305\u4e0d\u8db3\uff0c\u4f1a\u6263\u6210\u8d1f\u6570" : "&a\u70b9\u51fb\u7acb\u5373\u8fd8\u6e05"));
        inv.setItem(20, loanIcon(loan, player));
    }

    private void renderLoans(Player player, Inventory inv) {
        List<Loan> list = service().loansOf(player.getUniqueId());
        inv.setItem(4, Items.of(Items.mat("BOOK", "PAPER"), "&d\u6211\u7684\u8d37\u6b3e",
                "&7\u5171 " + list.size() + " \u7b14\uff08\u542b\u5df2\u8fd8\u6e05\uff09"));
        if (list.isEmpty()) {
            inv.setItem(22, Items.of(Items.mat("BARRIER", "BEDROCK"), "&7\u8fd8\u6ca1\u6709\u8d37\u6b3e\u8bb0\u5f55"));
            return;
        }
        for (int i = 0; i < list.size() && i < 36; i++) {
            inv.setItem(9 + i, loanIcon(list.get(i), player));
        }
    }

    // 交易记录 ---------------------------------------------------------------

    private void renderHistory(Player player, Inventory inv) {
        Account account = service().account(player);
        inv.setItem(4, Items.of(Items.mat("MAP", "PAPER"), "&f\u4ea4\u6613\u8bb0\u5f55",
                "&7\u5171 " + account.getTxs().size() + " \u6761\uff08\u6700\u65b0\u5728\u524d\uff09"));
        int slot = 9;
        for (Tx tx : account.getTxs()) {
            if (slot > 44) {
                break;
            }
            String color = Msg.txColor(tx.getType());
            inv.setItem(slot++, Items.of(
                    Items.mat("PAPER"), (color + Msg.txName(tx.getType()) + " &f" + service().money(tx.getAmount())),
                    "&7\u65f6\u95f4\uff1a&f" + TX_TIME.format(new Date(tx.getTime())),
                    "&7\u4f59\u989d\uff1a&f" + service().money(tx.getAfter()),
                    "&7\u5907\u6ce8\uff1a&7" + (tx.getNote() == null ? "-" : tx.getNote())));
        }
    }

    // 规则 -------------------------------------------------------------------

    private void renderRules(Inventory inv) {
        inv.setItem(20, Items.of(Items.mat("BOOK_AND_QUILL", "WRITABLE_BOOK", "BOOK"), "&e\u5b58\u6b3e\u89c4\u5219",
                "&7\u5b58\u6b3e\u6309\u5c0f\u65f6\u8ba1\u606f\uff0c\u5229\u7387 " + cfg().depositRateText() + "\u3002",
                "&7\u6bcf\u5c0f\u65f6\u81ea\u52a8\u7ed3\u7b97\u4e00\u6b21\uff0c\u5229\u606f\u76f4\u63a5\u52a0\u5230\u5b58\u6b3e\u91cc\u3002",
                "&7\u5b58\u6b3e\u4e0a\u9650\uff1a&f" + service().money(cfg().depositMaxBalance)
                        + (cfg().allowNegativeDeposit ? "\uff08\u5141\u8bb8\u62bd\u6210\u8d1f\u6570\uff09" : "")));
        inv.setItem(21, Items.of(Items.mat("BOOK_AND_QUILL", "WRITABLE_BOOK", "BOOK"), "&e\u501f\u6b3e\u89c4\u5219",
                "&7\u501f\u6b3e\u5229\u606f = \u672c\u91d1 \u00d7 " + cfg().loanRateText() + " \u00d7 \u671f\u9650\u5c0f\u65f6\u3002",
                "&7\u53ef\u501f\u989d\u5ea6 = " + service().money(cfg().loanBaseLimit) + " + \u5b58\u6b3e \u00d7 "
                        + cfg().loanPerDeposit + "\uff0c\u6700\u9ad8 " + service().money(cfg().loanMaxAmount) + "\u3002",
                "&7\u6700\u591a\u540c\u65f6 " + cfg().loanMaxActive + " \u7b14\u672a\u8fd8\u3002"));
        inv.setItem(22, Items.of(Items.mat("CLOCK", "WATCH", "COMPASS"), "&e\u5230\u671f\u89c4\u5219",
                "&7\u5230\u671f\u672a\u8fd8\uff0c\u7cfb\u7edf\u4f1a\u81ea\u52a8\u4ece\u94b1\u5305\u6263\u6b3e\u3002",
                "&7\u94b1\u5305\u4e0d\u591f\u65f6\uff0c\u94b1\u5305\u4f1a\u88ab\u6263\u6210\u8d1f\u6570\u3002",
                "&7\u4e4b\u540e\u4f60\u53ef\u4ee5\u9760\u81ea\u5df1\u628a\u94b1\u5305\u8d5a\u56de\u6b63\u6570\u3002"));
        inv.setItem(23, Items.of(Items.mat("PAPER"), "&7\u63d0\u793a",
                "&7\u6bcf\u5c0f\u65f6\u7ed3\u7b97\uff0c\u4e0d\u9700\u8981\u5728\u7ebf\u3002",
                "&7\u5229\u7387\u53ef\u5728 config.yml \u4fee\u6539\u3002"));
    }

    // 公共图标 ---------------------------------------------------------------

    private org.bukkit.inventory.ItemStack loanIcon(Loan loan, Player player) {
        long now = TimeUtil.hour();
        String state = loan.isClosed()
                ? "&a\u5df2\u8fd8\u6e05"
                : (loan.isDue(now) ? "&c\u5df2\u5230\u671f\uff0c\u5c06\u81ea\u52a8\u6263\u6b3e" : "&e\u751f\u6548\u4e2d");
        return Items.of(Items.mat("PAPER"), (loan.isClosed() ? "&7" : "&b") + "\u8d37\u6b3e " + loan.getId(),
                "&7\u72b6\u6001\uff1a" + state,
                "&7\u672c\u91d1\uff1a&f" + service().money(loan.getPrincipal()),
                "&7\u5229\u606f\uff1a&e" + service().money(loan.getInterest()),
                "&7\u5e94\u8fd8\uff1a&f" + service().money(loan.getTotal()),
                "&7\u5df2\u8fd8\uff1a&a" + service().money(loan.getRepaid()),
                "&7\u671f\u9650\uff1a&f" + TimeUtil.hoursText(loan.getTermHours()),
                "&7\u5230\u671f\uff1a&f" + TimeUtil.dateHour(loan.getDueHour()),
                "&7\u5269\u4f59\uff1a&f" + TimeUtil.leftText(loan.getDueHour()),
                loan.isClosed() ? "&8\u70b9\u51fb\u67e5\u770b" : "&8\u70b9\u51fb\u8fd8\u6b3e");
    }

    /** 槽位 -> 是否金额向导 */
    public static int[] depositPresets() {
        return DEPOSIT_PRESETS.clone();
    }

    public static int[] withdrawPresets() {
        return WITHDRAW_PRESETS.clone();
    }

    public static int[] loanPresets() {
        return LOAN_PRESETS.clone();
    }
}
