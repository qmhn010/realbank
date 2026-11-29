package com.dshbank.listener;

import com.dshbank.BankPlugin;
import com.dshbank.model.Account;
import com.dshbank.model.Loan;
import com.dshbank.util.Msg;
import com.dshbank.util.TimeUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.List;

/**
 * 上线提示：补结算离线利息 + 提醒未还 / 到期贷款。
 */
public class JoinListener implements Listener {

    private final BankPlugin plugin;

    public JoinListener(BankPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(final PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTaskLater(plugin, new Runnable() {
            @Override
            public void run() {
                Player player = event.getPlayer();
                if (!player.isOnline()) {
                    return;
                }
                Account account = plugin.service().account(player);
                long nowHour = TimeUtil.hour();
                boolean settled = plugin.service().settleAccount(account, nowHour);
                if (settled) {
                    plugin.store().markDirty();
                    player.sendMessage(Msg.c("&e\u4f60\u4e0d\u5728\u7ebf\u671f\u95f4\u7684\u5b58\u6b3e\u5229\u606f\u5df2\u7ed3\u7b97\uff0c\u5f53\u524d\u5b58\u6b3e &a"
                            + plugin.service().money(account.getDeposit()) + "&e\u3002"));
                }
                List<Loan> open = plugin.service().openLoans(player.getUniqueId());
                if (open.isEmpty()) {
                    return;
                }
                Loan first = open.get(0);
                boolean due = first.isDue(nowHour);
                player.sendMessage(Msg.c((due ? "&c" : "&e") + "\u4f60\u6709 " + open.size() + " \u7b14\u672a\u8fd8\u8d37\u6b3e\uff0c\u6700\u8fd1\u4e00\u7b14"
                        + TimeUtil.dateHour(first.getDueHour()) + " \u5230\u671f\uff08"
                        + TimeUtil.leftText(first.getDueHour()) + "&8\uff09\uff0c\u8bf7\u53ca\u65f6 /bank repay\u3002"));
                if (due) {
                    player.sendMessage(Msg.c("&c\u5df2\u5230\u671f\u7684\u8d37\u6b3e\u4f1a\u5728\u7ed3\u7b97\u65f6\u81ea\u52a8\u4ece\u94b1\u5305\u6263\u6b3e\uff08\u53ef\u6263\u6210\u8d1f\u6570\uff09\u3002"));
                }
            }
        }, 40L);
    }
}
