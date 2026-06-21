package com.jack.dailyParkour.listeners;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.SessionManager;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;

import java.util.List;

public class RestrictionListener implements Listener {

    private final DailyParkourPlugin plugin;
    private final SessionManager sessionManager;

    public RestrictionListener(DailyParkourPlugin plugin, SessionManager sessionManager) {
        this.plugin = plugin;
        this.sessionManager = sessionManager;
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("restrictions.enabled", true);
    }

    private boolean inRun(Player p) {
        return sessionManager != null && sessionManager.has(p);
    }


    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (!enabled()) return;
        if (!plugin.getConfig().getBoolean("restrictions.blockBreak", true)) return;
        if (!inRun(e.getPlayer())) return;

        e.setCancelled(true);
        e.getPlayer().sendMessage(plugin.msgPrefix() + plugin.msg("block-break-denied"));
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (!enabled()) return;
        if (!plugin.getConfig().getBoolean("restrictions.blockPlace", true)) return;
        if (!inRun(e.getPlayer())) return;

        e.setCancelled(true);
        e.getPlayer().sendMessage(plugin.msgPrefix() + plugin.msg("block-place-denied"));
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (!enabled()) return;
        if (!plugin.getConfig().getBoolean("restrictions.interact", false)) return;
        if (!inRun(e.getPlayer())) return;

        e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        if (!enabled()) return;
        if (!plugin.getConfig().getBoolean("restrictions.dropItems", true)) return;
        if (!inRun(e.getPlayer())) return;

        e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (!enabled()) return;
        if (!plugin.getConfig().getBoolean("restrictions.pickupItems", true)) return;
        if (!(e.getEntity() instanceof Player p)) return;
        if (!inRun(p)) return;

        e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (!enabled()) return;

        // Player attacking something
        if (e.getDamager() instanceof Player damager) {
            if (inRun(damager) && plugin.getConfig().getBoolean("restrictions.damageEntities", true)) {
                e.setCancelled(true);
                return;
            }
        }

        // Player being attacked by player
        if (e.getEntity() instanceof Player victim && e.getDamager() instanceof Player) {
            if (inRun(victim) && plugin.getConfig().getBoolean("restrictions.takeDamageFromPlayers", true)) {
                e.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        if (!enabled()) return;
        if (!plugin.getConfig().getBoolean("restrictions.commandBlock.enabled", true)) return;

        Player p = e.getPlayer();
        if (!inRun(p)) return;

        String msg = e.getMessage().trim().toLowerCase();

        List<String> allowed = plugin.getConfig().getStringList("restrictions.commandBlock.allowed");
        for (String a : allowed) {
            if (a == null) continue;
            String prefix = a.trim().toLowerCase();
            if (prefix.isEmpty()) continue;

            // exact match or prefix match
            if (msg.equals(prefix) || msg.startsWith(prefix + " ")) {
                return;
            }
        }

        e.setCancelled(true);
        p.sendMessage(plugin.msgPrefix() + plugin.msg("command-restricted"));
    }
}
