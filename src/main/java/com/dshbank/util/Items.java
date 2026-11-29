package com.dshbank.util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.UUID;

/**
 * 物品构建工具（兼容 1.8 / 1.12 材质名差异）
 */
public final class Items {

    private Items() {
    }

    /** 按优先级取材质（跨版本兼容），全部失败返回石头 */
    public static Material mat(String... names) {
        for (String name : names) {
            if (name == null) continue;
            try {
                return Material.valueOf(name);
            } catch (IllegalArgumentException ignored) {
                // 换下一个名字
            }
        }
        return Material.STONE;
    }

    public static ItemStack of(Material m, String name, String... lore) {
        return of(m, 0, 1, name, lore);
    }

    public static ItemStack of(Material m, int data, int amount, String name, String... lore) {
        ItemStack item = new ItemStack(m, Math.max(1, Math.min(64, amount)), (short) Math.max(0, data));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (name != null) meta.setDisplayName(Msg.c(name));
            if (lore != null && lore.length > 0) {
                List<String> list = Msg.lore(lore);
                meta.setLore(list);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public static ItemStack pane(short color, String name, String... lore) {
        return of(mat("STAINED_GLASS_PANE"), color, 1, name, lore);
    }

    /** 玩家头颅（1.8 与 1.12 均可用） */
    public static ItemStack head(String ownerName, String name, String... lore) {
        ItemStack item = of(mat("SKULL_ITEM"), 3, 1, name, lore);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof SkullMeta && ownerName != null) {
            ((SkullMeta) meta).setOwner(ownerName);
            item.setItemMeta(meta);
        }
        return item;
    }

    /** 空槽占位（黑色玻璃板） */
    public static ItemStack filler() {
        return pane((short) 15, " ");
    }

    /** UUID 到玩家名（只用于展示，未知时用 UUID 前 8 位） */
    public static String nameOf(UUID uuid, String fallback) {
        return fallback == null || fallback.isEmpty() ? uuid.toString().substring(0, 8) : fallback;
    }
}
