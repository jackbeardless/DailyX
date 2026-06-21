package com.jack.dailyParkour.listeners;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.InventoryManager;
import com.jack.dailyParkour.core.SessionManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class DailyExitItemListener implements Listener {

    private final DailyParkourPlugin plugin;
    private final SessionManager sessionManager;
    private final InventoryManager inv;

    public DailyExitItemListener(DailyParkourPlugin plugin, SessionManager sessionManager, InventoryManager inv) {
        this.plugin = plugin;
        this.sessionManager = sessionManager;
        this.inv = inv;
    }

    @EventHandler
    public void onUse(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (!sessionManager.has(p)) return;

        // Always check the main hand directly — e.getItem() varies by which hand
        // triggered the event and would miss the barrier when the event fires for
        // the off-hand.
        if (!inv.isExitItem(p.getInventory().getItemInMainHand())) return;

        // Cancel immediately so the block is never placed regardless of click type
        e.setCancelled(true);
        p.performCommand("daily leave");
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!sessionManager.has(p)) return;

        // prevent moving the exit item
        if (inv.isExitItem(e.getCurrentItem()) || inv.isExitItem(e.getCursor())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        Player p = e.getPlayer();
        if (!sessionManager.has(p)) return;

        if (inv.isExitItem(e.getItemDrop().getItemStack())) {
            e.setCancelled(true);
        }
    }
}
