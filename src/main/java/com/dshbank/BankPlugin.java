package com.dshbank;

import com.dshbank.bank.BankService;
import com.dshbank.chat.ChatInput;
import com.dshbank.chat.ChatInputListener;
import com.dshbank.command.BankCommand;
import com.dshbank.core.BankConfig;
import com.dshbank.core.EconomyBridge;
import com.dshbank.gui.BankGui;
import com.dshbank.gui.GuiListener;
import com.dshbank.listener.JoinListener;
import com.dshbank.papi.BankPlaceholders;
import com.dshbank.store.BankStore;
import com.dshbank.task.SettlementTask;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * RealBank - 真实银行（存款 / 贷款 / 信用）。
 */
public class BankPlugin extends JavaPlugin {

    private BankConfig cfg;
    private BankStore store;
    private EconomyBridge eco;
    private BankService service;
    private BankGui gui;

    private final Map<UUID, ChatInput> chatInputs = new HashMap<UUID, ChatInput>();

    @Override
    public void onEnable() {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().warning("[RealBank] \u65e0\u6cd5\u521b\u5efa\u6570\u636e\u76ee\u5f55");
        }
        saveDefaultConfig();

        cfg = new BankConfig(getConfig());
        store = new BankStore(this);
        store.load();
        eco = new EconomyBridge(this, "%vault_eco_balance%");
        service = new BankService(cfg, store, eco);
        gui = new BankGui(this);

        if (getCommand("bank") != null) {
            getCommand("bank").setExecutor(new BankCommand(this));
        }

        getServer().getPluginManager().registerEvents(new GuiListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatInputListener(this), this);
        getServer().getPluginManager().registerEvents(new JoinListener(this), this);

        hookEconomy(0);
        registerPlaceholders();

        long interval = Math.max(10, cfg.settleCheckSeconds) * 20L;
        getServer().getScheduler().runTaskTimer(this, new SettlementTask(this), interval, interval);

        // 每 5 分钟兜底保存
        getServer().getScheduler().runTaskTimer(this, new Runnable() {
            @Override
            public void run() {
                if (store.isDirty()) {
                    store.save();
                }
            }
        }, 6000L, 6000L);

        getLogger().info("RealBank v" + getDescription().getVersion() + " \u5df2\u542f\u52a8\uff0cVault \u7ecf\u6d4e\uff1a"
                + (eco.ready() ? "\u5df2\u8fde\u63a5" : "\u7b49\u5f85\u4e2d"));
    }

    @Override
    public void onDisable() {
        if (store != null) {
            store.save();
        }
        getLogger().info("RealBank \u5df2\u5173\u95ed\u3002");
    }

    // ------------------------------------------------------------------

    private void hookEconomy(final int attempt) {
        if (eco.hook()) {
            getLogger().info("[RealBank] \u5df2\u8fde\u63a5 Vault \u7ecf\u6d4e\uff08" + ecoName() + "\uff09");
            return;
        }
        if (attempt >= 20) {
            getLogger().warning("[RealBank] \u672a\u80fd\u8fde\u63a5 Vault \u7ecf\u6d4e\uff1a" + eco.lastError());
            return;
        }
        getServer().getScheduler().runTaskLater(this, new Runnable() {
            @Override
            public void run() {
                hookEconomy(attempt + 1);
            }
        }, 40L);
    }

    private String ecoName() {
        try {
            return "Essentials/Vault";
        } catch (Throwable t) {
            return "unknown";
        }
    }

    private void registerPlaceholders() {
        org.bukkit.plugin.Plugin papi = getServer().getPluginManager().getPlugin("PlaceholderAPI");
        if (papi == null || !papi.isEnabled()) {
            getLogger().info("[RealBank] PlaceholderAPI \u672a\u542f\u7528\uff0c\u8df3\u8fc7\u53d8\u91cf\u6ce8\u518c\uff08\u53ef\u76f4\u63a5\u7528 Vault \u7684 %vault_eco_balance%\uff09\u3002");
            return;
        }
        try {
            new BankPlaceholders(this).register();
            getLogger().info("[RealBank] \u5df2\u6ce8\u518c PlaceholderAPI \u53d8\u91cf %bank_...%");
        } catch (Throwable t) {
            getLogger().warning("[RealBank] \u6ce8\u518c PlaceholderAPI \u53d8\u91cf\u5931\u8d25\uff1a" + t);
        }
    }

    /** /bank reload */
    public void reloadPlugin() {
        reloadConfig();
        this.cfg = new BankConfig(getConfig());
        this.service = new BankService(cfg, store, eco);
        store.save();
    }

    // ------------------------------------------------------------------

    public BankConfig cfg() {
        return cfg;
    }

    public BankStore store() {
        return store;
    }

    public EconomyBridge eco() {
        return eco;
    }

    public BankService service() {
        return service;
    }

    public BankGui gui() {
        return gui;
    }

    public Map<UUID, ChatInput> chatInputs() {
        return chatInputs;
    }
}
