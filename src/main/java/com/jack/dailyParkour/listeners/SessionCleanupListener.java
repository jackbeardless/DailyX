package com.jack.dailyParkour.listeners;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.BossBarManager;
import com.jack.dailyParkour.core.SessionManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class SessionCleanupListener implements Listener {

    private final DailyParkourPlugin plugin;
    private final SessionManager sessionManager;
    private final BossBarManager bossBarManager;

    public SessionCleanupListener(DailyParkourPlugin plugin, SessionManager sessionManager, BossBarManager bossBarManager) {
        this.plugin = plugin;
        this.sessionManager = sessionManager;
        this.bossBarManager = bossBarManager;
    }

    private void cleanup(Player p) {
        if (!sessionManager.has(p)) return;

        sessionManager.end(p);
        bossBarManager.remove(p);

        plugin.getInventoryManager().restore(p);
    }


    // relog
    @EventHandler
    public void onQuit(PlayerQuitEvent e) {

        cleanup(e.getPlayer());
    }

    // kicked
    @EventHandler
    public void onKick(PlayerKickEvent e) {
        cleanup(e.getPlayer());
    }

    // switching worlds (important for hubs / warps)
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        cleanup(e.getPlayer());
    }
}
