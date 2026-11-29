package com.dshbank.core;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.entity.Player;

/**
 * 独立类：只有 PlaceholderAPI 存在时才会被加载。
 * 这样服务器没装 PAPI 时不会出现 NoClassDefFoundError。
 */
final class PapiHelper {

    private PapiHelper() {
    }

    static String read(Player player, String variable) {
        try {
            return PlaceholderAPI.setPlaceholders(player, variable);
        } catch (Throwable t) {
            return null;
        }
    }
}
