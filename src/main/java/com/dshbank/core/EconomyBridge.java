package com.dshbank.core;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * 经济桥：优先 Vault（EssentialsX 实现，余额可为负数）。
 * <p>
 * 注意：Essentials 的 Vault 实现会拒绝「余额不足」的扣款，
 * 所以 allowNegative=true 时还会尝试通过 Essentials 的
 * {@code User#takeMoney(BigDecimal)} 直接扣款——它允许把余额扣成负数。
 * 该调用用反射完成，避免编译期依赖 Essentials。
 */
public class EconomyBridge {

    private final JavaPlugin plugin;
    private final String papiVar;
    private volatile Economy economy;
    private volatile String lastError;

    private volatile Object essInstance;
    private volatile Method essGetUser;
    private volatile Method essTakeMoney;
    private volatile boolean essChecked;

    public EconomyBridge(JavaPlugin plugin, String papiVar) {
        this.plugin = plugin;
        this.papiVar = papiVar;
    }

    /** 尝试挂接 Vault；成功返回 true */
    public boolean hook() {
        if (economy != null) {
            return true;
        }
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            lastError = "\u672a\u627e\u5230 Vault \u63d2\u4ef6";
            return false;
        }
        try {
            RegisteredServiceProvider<Economy> rsp =
                    plugin.getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp == null || rsp.getProvider() == null) {
                lastError = "\u7b49\u5f85\u7ecf\u6d4e\u63d0\u4f9b\u8005\u6ce8\u518c\uff08Essentials \u8fd8\u672a\u5c31\u7eea\uff09";
                return false;
            }
            economy = rsp.getProvider();
            lastError = null;
            initEssentials();
            return true;
        } catch (Throwable t) {
            lastError = String.valueOf(t.getMessage());
            return false;
        }
    }

    public boolean ready() {
        return economy != null;
    }

    public String lastError() {
        return lastError;
    }

    /** 读取余额（可为负数） */
    public double balance(OfflinePlayer player) {
        if (economy != null) {
            try {
                return economy.getBalance(player);
            } catch (Throwable t) {
                plugin.getLogger().warning("[RealBank] \u8bfb\u53d6\u4f59\u989d\u5931\u8d25: " + t.getMessage());
                return 0D;
            }
        }
        return papiBalance(player);
    }

    /** 扣款；失败时不会改变余额（由经济实现保证） */
    public EconomyResponse withdraw(OfflinePlayer player, double amount) {
        if (economy == null) {
            return failure("\u7ecf\u6d4e\u7cfb\u7edf\u4e0d\u53ef\u7528");
        }
        return economy.withdrawPlayer(player, amount);
    }

    /**
     * 扣款：
     * 1) 先走 Vault 标准扣款；
     * 2) 失败且 allowNegative=true 时，用 Essentials 的 takeMoney 直接扣（可为负）；
     * 3) 再退化为「加一笔负数」。
     */
    public EconomyResponse withdraw(OfflinePlayer player, double amount, boolean allowNegative) {
        if (economy == null) {
            return failure("\u7ecf\u6d4e\u7cfb\u7edf\u4e0d\u53ef\u7528");
        }
        EconomyResponse response = economy.withdrawPlayer(player, amount);
        if (response != null && response.transactionSuccess()) {
            return response;
        }
        if (allowNegative && amount > 0D) {
            if (forceTake(player, amount)) {
                return new EconomyResponse(amount, balance(player), EconomyResponse.ResponseType.SUCCESS, null);
            }
            try {
                EconomyResponse fallback = economy.depositPlayer(player, -amount);
                if (fallback != null && fallback.transactionSuccess()) {
                    return fallback;
                }
            } catch (Throwable ignored) {
                // 经济实现不支持负数入账
            }
        }
        return response == null ? failure("\u7ecf\u6d4e\u9519\u8bef") : response;
    }

    /** 加款 */
    public EconomyResponse deposit(OfflinePlayer player, double amount) {
        if (economy == null) {
            return failure("\u7ecf\u6d4e\u7cfb\u7edf\u4e0d\u53ef\u7528");
        }
        return economy.depositPlayer(player, amount);
    }

    public String format(double amount) {
        if (economy != null) {
            try {
                String formatted = economy.format(amount);
                if (formatted != null && !formatted.trim().isEmpty()) {
                    return formatted;
                }
            } catch (Throwable ignored) {
                // 回退到自定义格式
            }
        }
        return plugin.getConfig().getString("currency-symbol", "\uff04") + com.dshbank.util.Msg.money(amount);
    }

    // ------------------------------------------------------------------ Essentials 直扣

    /** 通过 Essentials 的 User#takeMoney 直接扣款（允许负余额） */
    private boolean forceTake(OfflinePlayer player, double amount) {
        initEssentials();
        if (essInstance == null || essGetUser == null || essTakeMoney == null) {
            return false;
        }
        try {
            Object user = essGetUser.invoke(essInstance, player.getUniqueId());
            if (user == null) {
                return false;
            }
            essTakeMoney.invoke(user, BigDecimal.valueOf(amount));
            return true;
        } catch (Throwable t) {
            plugin.getLogger().warning("[RealBank] Essentials \u76f4\u63a5\u6263\u6b3e\u5931\u8d25\uff1a" + t);
            return false;
        }
    }

    /** 反射准备 Essentials（getUser(UUID) + takeMoney(BigDecimal)），只尝试一次 */
    private void initEssentials() {
        if (essChecked) {
            return;
        }
        essChecked = true;
        Plugin ess = plugin.getServer().getPluginManager().getPlugin("Essentials");
        if (ess == null) {
            ess = plugin.getServer().getPluginManager().getPlugin("EssentialsX");
        }
        if (ess == null) {
            plugin.getLogger().info("[RealBank] \u672a\u627e\u5230 Essentials\uff0c\u8d1f\u4f59\u989d\u6263\u6b3e\u4e0d\u53ef\u7528\u3002");
            return;
        }
        try {
            Method getUser = null;
            for (Method m : ess.getClass().getMethods()) {
                if (m.getName().equals("getUser") && m.getParameterTypes().length == 1
                        && m.getParameterTypes()[0] == UUID.class) {
                    getUser = m;
                    break;
                }
            }
            if (getUser == null) {
                plugin.getLogger().warning("[RealBank] Essentials getUser(UUID) \u4e0d\u5b58\u5728\uff0c\u8d1f\u4f59\u989d\u6263\u6b3e\u4e0d\u53ef\u7528\u3002");
                return;
            }
            Method takeMoney = Class.forName("com.earth2me.essentials.User")
                    .getMethod("takeMoney", BigDecimal.class);
            this.essInstance = ess;
            this.essGetUser = getUser;
            this.essTakeMoney = takeMoney;
            plugin.getLogger().info("[RealBank] \u5df2\u542f\u7528 Essentials \u76f4\u63a5\u6263\u6b3e\uff08\u652f\u6301\u8d1f\u4f59\u989d\uff09\u3002");
            checkMinMoney();
        } catch (Throwable t) {
            plugin.getLogger().warning("[RealBank] \u51c6\u5907 Essentials \u6263\u6b3e\u63a5\u53e3\u5931\u8d25\uff1a" + t);
        }
    }

    /** 检查 Essentials 的 min-money：不是负数时扣款最低只能到 0 */
    private void checkMinMoney() {
        try {
            Class<?> iSettings = Class.forName("com.earth2me.essentials.ISettings");
            Object settings = essInstance.getClass().getMethod("getSettings").invoke(essInstance);
            Object min = iSettings.getMethod("getMinMoney").invoke(settings);
            double minValue = ((Number) min).doubleValue();
            if (minValue >= 0D) {
                plugin.getLogger().warning("[RealBank] Essentials \u7684 min-money \u4e0d\u662f\u8d1f\u6570\uff08" + min
                        + "\uff09\uff0c\u903e\u671f\u81ea\u52a8\u6263\u6b3e\u6700\u4f4e\u53ea\u80fd\u5230 0\uff1b"
                        + "\u8bf7\u628a Essentials/config.yml \u7684 min-money \u6539\u4e3a -10000000000000\u3002");
            } else {
                plugin.getLogger().info("[RealBank] Essentials \u5141\u8bb8\u8d1f\u4f59\u989d\uff08min-money=" + min + "\uff09\u3002");
            }
        } catch (Throwable t) {
            plugin.getLogger().info("[RealBank] \u65e0\u6cd5\u68c0\u6d4b Essentials min-money\uff1a" + t.getMessage());
        }
    }

    private EconomyResponse failure(String message) {
        return new EconomyResponse(0, 0, EconomyResponse.ResponseType.FAILURE, message);
    }

    /** PAPI 只读兜底 */
    private double papiBalance(OfflinePlayer player) {
        if (!(player.isOnline()) || player.getPlayer() == null) {
            return 0D;
        }
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return 0D;
        }
        try {
            String raw = PapiHelper.read(player.getPlayer(), papiVar);
            if (raw == null) {
                return 0D;
            }
            raw = raw.trim().replace(",", "");
            if (raw.isEmpty() || raw.equalsIgnoreCase("null")) {
                return 0D;
            }
            return Double.parseDouble(raw);
        } catch (Throwable ignored) {
            return 0D;
        }
    }
}
