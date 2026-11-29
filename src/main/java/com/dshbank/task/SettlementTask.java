package com.dshbank.task;

import com.dshbank.BankPlugin;
import com.dshbank.util.TimeUtil;

/**
 * 定时结算：每 check-seconds 检查一次，按小时给存款计息、处理到期贷款。
 */
public class SettlementTask implements Runnable {

    private final BankPlugin plugin;

    public SettlementTask(BankPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        long nowHour = TimeUtil.hour();
        int changed = plugin.service().settleAll(nowHour);
        if (changed > 0) {
            plugin.store().save();
            plugin.getLogger().info("[RealBank] \u5c0f\u65f6\u7ed3\u7b97\u5b8c\u6210\uff0c" + changed + " \u9879\u53d8\u66f4\u3002");
        }
    }
}
