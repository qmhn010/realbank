package com.dshbank.chat;

import com.dshbank.BankPlugin;
import com.dshbank.bank.BankService;
import com.dshbank.model.Account;
import com.dshbank.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

/**
 * 聊天栏金额输入（异步事件，切回主线程处理）。
 */
public class ChatInputListener implements Listener {

    private final BankPlugin plugin;

    public ChatInputListener(BankPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        final Player player = event.getPlayer();
        final ChatInput input = plugin.chatInputs().get(player.getUniqueId());
        if (input == null) {
            return;
        }
        if (input.expired()) {
            plugin.chatInputs().remove(player.getUniqueId());
            return;
        }

        event.setCancelled(true);
        final String message = event.getMessage();
        plugin.getServer().getScheduler().runTask(plugin, new Runnable() {
            @Override
            public void run() {
                handle(player, input, message);
            }
        });
    }

    private void handle(Player player, ChatInput input, String message) {
        plugin.chatInputs().remove(player.getUniqueId());
        if (!player.isOnline()) {
            return;
        }

        String raw = message == null ? "" : message.trim();
        if (raw.equalsIgnoreCase("cancel") || raw.equals("\u53d6\u6d88")) {
            player.sendMessage(Msg.c("&7\u5df2\u53d6\u6d88\u8f93\u5165\u3002"));
            return;
        }

        switch (input.getAction()) {
            case DEPOSIT: {
                double amount;
                if (AmountParser.isAll(raw)) {
                    amount = plugin.service().wallet(player);
                } else {
                    amount = AmountParser.parse(raw);
                }
                if (amount <= 0D) {
                    player.sendMessage(Msg.c("&c\u91d1\u989d\u65e0\u6548\uff0c\u8bf7\u8f93\u5165\u6b63\u6570\uff0c\u4f8b\u5982 1000\u3002"));
                    plugin.gui().openDeposit(player);
                    return;
                }
                BankService.Result result = plugin.service().deposit(player, amount);
                player.sendMessage(Msg.c((result.isSuccess() ? "&a" : "&c") + result.getMessage()));
                plugin.gui().openDeposit(player);
                break;
            }
            case WITHDRAW: {
                double amount;
                if (AmountParser.isAll(raw)) {
                    amount = plugin.service().account(player).getDeposit();
                } else {
                    amount = AmountParser.parse(raw);
                }
                if (amount <= 0D) {
                    player.sendMessage(Msg.c("&c\u91d1\u989d\u65e0\u6548\uff0c\u8bf7\u8f93\u5165\u6b63\u6570\uff0c\u4f8b\u5982 1000\u3002"));
                    plugin.gui().openWithdraw(player);
                    return;
                }
                BankService.Result result = plugin.service().withdraw(player, amount);
                player.sendMessage(Msg.c((result.isSuccess() ? "&a" : "&c") + result.getMessage()));
                plugin.gui().openWithdraw(player);
                break;
            }
            case LOAN_AMOUNT: {
                double amount = AmountParser.parse(raw);
                if (amount <= 0D) {
                    player.sendMessage(Msg.c("&c\u91d1\u989d\u65e0\u6548\uff0c\u8bf7\u8f93\u5165\u6b63\u6570\uff0c\u4f8b\u5982 1000\u3002"));
                    plugin.gui().openLoan(player);
                    return;
                }
                Account account = plugin.service().account(player);
                double available = plugin.service().availableLimit(account);
                if (amount > available) {
                    player.sendMessage(Msg.c("&c\u8d85\u51fa\u53ef\u7528\u989d\u5ea6 " + plugin.service().money(available) + "\u3002"));
                    plugin.gui().openLoan(player);
                    return;
                }
                plugin.gui().openLoanTerm(player, amount);
                break;
            }
            default:
                break;
        }
    }
}
