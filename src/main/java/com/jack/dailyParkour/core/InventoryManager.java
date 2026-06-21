package com.jack.dailyParkour.core;

import com.jack.dailyParkour.DailyParkourPlugin;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class InventoryManager {
    public static final int EXIT_SLOT = 8; // hotbar last slot
    private final DailyParkourPlugin plugin;
    private final Map<UUID, InventoryState> saved = new HashMap<>();

    public InventoryManager(DailyParkourPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean hasSaved(Player p) {
        return saved.containsKey(p.getUniqueId());
    }

    public void applyDailyLayout(Player p) {
        // Save once
        saved.putIfAbsent(p.getUniqueId(), new InventoryState(
                p.getInventory().getContents(),
                p.getInventory().getArmorContents(),
                p.getInventory().getItemInOffHand(),
                p.getInventory().getHeldItemSlot(),
                p.getGameMode()
        ));

        // Clear and give exit item
        p.getInventory().clear();
        p.getInventory().setArmorContents(null);
        p.getInventory().setItemInOffHand(null);

        ItemStack exit = new ItemStack(Material.BARRIER);
        ItemMeta meta = exit.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(plugin.color("&cExit Daily"));
            meta.setLore(List.of(plugin.color("&7Click to leave the daily challenge")));
            exit.setItemMeta(meta);
        }
        p.getInventory().setItem(EXIT_SLOT, exit);
        p.getInventory().setHeldItemSlot(0);
        p.updateInventory();
    }

    public void restore(Player p) {
        InventoryState st = saved.remove(p.getUniqueId());
        if (st == null) return;

        p.getInventory().setContents(st.contents);
        p.getInventory().setArmorContents(st.armor);
        p.getInventory().setItemInOffHand(st.offhand);
        p.getInventory().setHeldItemSlot(Math.max(0, Math.min(8, st.heldSlot)));
        p.setGameMode(st.gamemode);
        p.updateInventory();
    }

    public boolean isExitItem(ItemStack it) {
        if (it == null || it.getType() != Material.BARRIER) return false;
        if (!it.hasItemMeta()) return false;
        var meta = it.getItemMeta();
        return meta != null && meta.hasDisplayName() && meta.getDisplayName().contains("Exit Daily");
    }
}
