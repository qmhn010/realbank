package com.dshbank.command;

import com.dshbank.BankPlugin;
import com.dshbank.bank.BankService;
import com.dshbank.chat.AmountParser;
import com.dshbank.model.Account;
import com.dshbank.model.Loan;
import com.dshbank.util.Msg;
import com.dshbank.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * /bank 命令。
 */
public class BankCommand implements CommandExecutor {

    private final BankPlugin plugin;

    public BankCommand(BankPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            if (args.length >= 2 && "admin".equalsIgnoreCase(args[0])) {
                admin(sender, args);
                return true;
            }
            sender.sendMessage("\u8fd9\u4e2a\u547d\u4ee4\u53ea\u80fd\u73a9\u5bb6\u4f7f\u7528\u3002");
            return true;
        }
        Player player = (Player) sender;

        if (!player.hasPermission("realbank.use") && !player.isOp()) {
            player.sendMessage(Msg.PREFIX + Msg.c("&c\u4f60\u6ca1\u6709\u4f7f\u7528\u94f6\u884c\u7684\u6743\u9650\u3002"));
            return true;
        }

        if (args.length == 0) {
            plugin.gui().openMain(player);
            return true;
        }

        String sub = args[0].toLowerCase();
        if (sub.equals("help") || sub.equals("\u5e2e\u52a9")) {
            help(player);
        } else if (sub.equals("deposit") || sub.equals("\u5b58\u6b3e")) {
            if (args.length < 2) {
                player.sendMessage(Msg.PREFIX + Msg.c("&c\u7528\u6cd5\uff1a/bank deposit <\u91d1\u989d>"));
                return true;
            }
            double amount = AmountParser.isAll(args[1]) ? plugin.service().wallet(player) : AmountParser.parse(args[1]);
            if (amount <= 0D) {
                player.sendMessage(Msg.PREFIX + Msg.c("&c\u91d1\u989d\u65e0\u6548\u3002"));
                return true;
            }
            say(player, plugin.service().deposit(player, amount));
        } else if (sub.equals("withdraw") || sub.equals("\u53d6\u6b3e")) {
            if (args.length < 2) {
                player.sendMessage(Msg.PREFIX + Msg.c("&c\u7528\u6cd5\uff1a/bank withdraw <\u91d1\u989d>"));
                return true;
            }
            double amount = AmountParser.isAll(args[1]) ? plugin.service().account(player).getDeposit() : AmountParser.parse(args[1]);
            if (amount <= 0D) {
                player.sendMessage(Msg.PREFIX + Msg.c("&c\u91d1\u989d\u65e0\u6548\u3002"));
                return true;
            }
            say(player, plugin.service().withdraw(player, amount));
        } else if (sub.equals("loan") || sub.equals("\u501f\u6b3e")) {
            if (args.length < 2) {
                player.sendMessage(Msg.PREFIX + Msg.c("&c\u7528\u6cd5\uff1a/bank loan <\u91d1\u989d> [\u671f\u9650\u5c0f\u65f6]"));
                return true;
            }
            double amount = AmountParser.parse(args[1]);
            if (amount <= 0D) {
                player.sendMessage(Msg.PREFIX + Msg.c("&c\u91d1\u989d\u65e0\u6548\u3002"));
                return true;
            }
            int term = defaultTerm();
            if (args.length >= 3) {
                try {
                    term = Integer.parseInt(args[2].trim());
                } catch (NumberFormatException e) {
                    player.sendMessage(Msg.PREFIX + Msg.c("&c\u671f\u9650\u5fc5\u987b\u662f\u5c0f\u65f6\u6570\u3002"));
                    return true;
                }
            }
            say(player, plugin.service().takeLoan(player, amount, term));
        } else if (sub.equals("repay") || sub.equals("\u8fd8\u6b3e")) {
            if (args.length >= 2) {
                Loan loan = plugin.service().loanById(args[1]);
                if (loan == null) {
                    player.sendMessage(Msg.PREFIX + Msg.c("&c\u627e\u4e0d\u5230\u8d37\u6b3e " + args[1]));
                    return true;
                }
                say(player, plugin.service().repay(player, loan));
            } else {
                plugin.gui().openRepay(player);
            }
        } else if (sub.equals("loans") || sub.equals("\u8d37\u6b3e")) {
            plugin.gui().openLoans(player);
        } else if (sub.equals("history") || sub.equals("\u8bb0\u5f55")) {
            plugin.gui().openHistory(player);
        } else if (sub.equals("rules") || sub.equals("\u89c4\u5219")) {
            plugin.gui().openRules(player);
        } else if (sub.equals("info") || sub.equals("\u4fe1\u606f")) {
            info(player);
        } else if (sub.equals("reload") || sub.equals("\u91cd\u8f7d")) {
            if (!player.hasPermission("realbank.admin") && !player.isOp()) {
                player.sendMessage(Msg.PREFIX + Msg.c("&c\u4f60\u6ca1\u6709\u91cd\u8f7d\u6743\u9650\u3002"));
                return true;
            }
            plugin.reloadPlugin();
            player.sendMessage(Msg.PREFIX + Msg.c("&a\u914d\u7f6e\u5df2\u91cd\u8f7d\u3002"));
        } else if (sub.equals("admin") || sub.equals("\u7ba1\u7406")) {
            admin(player, args);
        } else {
            player.sendMessage(Msg.PREFIX + Msg.c("&c\u672a\u77e5\u5b50\u547d\u4ee4\uff0c\u8f93\u5165 /bank help \u67e5\u770b\u5e2e\u52a9\u3002"));
        }
        return true;
    }

    // ------------------------------------------------------------------

    private void help(Player player) {
        player.sendMessage(Msg.c("&8&m--------------------------------"));
        player.sendMessage(Msg.c("&6RealBank &7\u2014\u2014 \u94f6\u884c\u547d\u4ee4"));
        player.sendMessage(Msg.c("&e/bank &7\u6253\u5f00\u94f6\u884c\u754c\u9762"));
        player.sendMessage(Msg.c("&e/bank deposit <\u91d1\u989d> &7\u5b58\u6b3e\uff08\u6309\u5c0f\u65f6\u8ba1\u606f\uff09"));
        player.sendMessage(Msg.c("&e/bank withdraw <\u91d1\u989d> &7\u53d6\u6b3e"));
        player.sendMessage(Msg.c("&e/bank loan <\u91d1\u989d> [\u5c0f\u65f6] &7\u501f\u6b3e\uff0c\u5230\u671f\u81ea\u52a8\u6263\u6b3e"));
        player.sendMessage(Msg.c("&e/bank repay [id] &7\u8fd8\u6e05\u8d37\u6b3e"));
        player.sendMessage(Msg.c("&e/bank loans &7\u6211\u7684\u8d37\u6b3e"));
        player.sendMessage(Msg.c("&e/bank history &7\u4ea4\u6613\u8bb0\u5f55"));
        player.sendMessage(Msg.c("&e/bank info &7\u8d26\u6237\u4fe1\u606f"));
        player.sendMessage(Msg.c("&e/bank rules &7\u94f6\u884c\u89c4\u5219"));
        player.sendMessage(Msg.c("&8&m--------------------------------"));
    }

    private void info(Player player) {
        Account account = plugin.service().account(player);
        double wallet = plugin.service().wallet(player);
        double limit = plugin.service().loanLimit(account);
        double available = plugin.service().availableLimit(account);
        double debt = plugin.service().totalDebt(player.getUniqueId());

        player.sendMessage(Msg.c("&8&m--------------------------------"));
        player.sendMessage(Msg.c("&6\u94f6\u884c\u8d26\u6237 &7" + player.getName()));
        player.sendMessage(Msg.c("&7\u94b1\u5305\uff1a&f" + plugin.service().money(wallet)));
        player.sendMessage(Msg.c("&7\u5b58\u6b3e\uff1a&a" + plugin.service().money(account.getDeposit())
                + " &8(\u5229\u7387 " + plugin.cfg().depositRateText() + "/\u5c0f\u65f6)"));
        player.sendMessage(Msg.c("&7\u53ef\u501f\uff1a&b" + plugin.service().money(available)
                + " &8/ &7\u4e0a\u9650 " + plugin.service().money(limit)));
        player.sendMessage(Msg.c("&7\u672a\u8fd8\u8d37\u6b3e\uff1a&c" + plugin.service().money(debt)));

        List<Loan> open = plugin.service().openLoans(player.getUniqueId());
        if (open.isEmpty()) {
            player.sendMessage(Msg.c("&7\u5f53\u524d\u6ca1\u6709\u672a\u8fd8\u8d37\u6b3e\u3002"));
        } else {
            for (Loan loan : open) {
                player.sendMessage(Msg.c("&8- &b" + loan.getId() + " &7\u5e94\u8fd8 &f"
                        + plugin.service().money(loan.getRemaining())
                        + " &7\u5230\u671f &f" + TimeUtil.dateHour(loan.getDueHour())
                        + " &8(" + TimeUtil.leftText(loan.getDueHour()) + "&8)"));
            }
        }
        player.sendMessage(Msg.c("&8&m--------------------------------"));
    }

    private void admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("realbank.admin") && !sender.isOp()) {
            sender.sendMessage(Msg.PREFIX + Msg.c("&c\u4f60\u6ca1\u6709\u7ba1\u7406\u6743\u9650\u3002"));
            return;
        }
        if (args.length < 4) {
            sender.sendMessage(Msg.PREFIX + Msg.c("&c\u7528\u6cd5\uff1a/bank admin give|take|testcharge <\u73a9\u5bb6> <\u91d1\u989d>"));
            return;
        }
        String mode = args[1].toLowerCase();
        if (mode.equals("testcharge")) {
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
            double amount = AmountParser.parse(args[3]);
            if (amount <= 0D) {
                sender.sendMessage(Msg.PREFIX + Msg.c("&c\u91d1\u989d\u65e0\u6548\u3002"));
                return;
            }
            net.milkbowl.vault.economy.EconomyResponse response = plugin.eco().withdraw(target, amount, true);
            double balance = plugin.eco().balance(target);
            boolean ok = response != null && response.transactionSuccess();
            sender.sendMessage(Msg.PREFIX + Msg.c((ok ? "&a\u6263\u6b3e\u6210\u529f" : "&c\u6263\u6b3e\u5931\u8d25")
                    + " &7\u73a9\u5bb6 &f" + args[2] + " &7\u91d1\u989d &f" + plugin.service().money(amount)
                    + " &7\u4f59\u989d &f" + plugin.service().money(balance)));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(Msg.PREFIX + Msg.c("&c\u73a9\u5bb6\u4e0d\u5728\u7ebf\u3002"));
            return;
        }
        double amount = AmountParser.parse(args[3]);
        if (amount <= 0D) {
            sender.sendMessage(Msg.PREFIX + Msg.c("&c\u91d1\u989d\u65e0\u6548\u3002"));
            return;
        }
        BankService.Result result;
        if (mode.equals("give")) {
            result = plugin.service().adminAdjust(target, amount);
        } else if (mode.equals("take")) {
            result = plugin.service().adminAdjust(target, -amount);
        } else {
            sender.sendMessage(Msg.PREFIX + Msg.c("&c\u53ea\u80fd\u662f give\u3001take \u6216 testcharge\u3002"));
            return;
        }
        sender.sendMessage(Msg.PREFIX + Msg.c((result.isSuccess() ? "&a" : "&c") + result.getMessage()));
    }

    private int defaultTerm() {
        List<Integer> terms = plugin.cfg().loanTermsHours;
        return terms.isEmpty() ? 24 : terms.get(0);
    }

    private void say(Player player, BankService.Result result) {
        player.sendMessage(Msg.PREFIX + Msg.c((result.isSuccess() ? "&a" : "&c") + result.getMessage()));
    }
}
