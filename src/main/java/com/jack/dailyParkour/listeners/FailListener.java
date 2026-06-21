package com.jack.dailyParkour.listeners;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.BossBarManager;
import com.jack.dailyParkour.core.Mode;
import com.jack.dailyParkour.core.Session;
import com.jack.dailyParkour.core.SessionManager;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FailListener implements Listener {
    private final DailyParkourPlugin plugin;
    private final SessionManager sessionManager;
    private final BossBarManager bossBarManager;
    private final int parkourFailY;
    private final int defaultDropperAttempts;
    // Only used for PARKOUR mode — dropper uses position-based dedup in DropperLandingListener
    private final Map<UUID, Long> lastParkourFailMs = new HashMap<>();

    public FailListener(
            DailyParkourPlugin plugin,
            SessionManager sessionManager,
            BossBarManager bossBarManager,
            int parkourFailY,
            int defaultDropperAttempts
    ) {
        this.plugin = plugin;
        this.sessionManager = sessionManager;
        this.bossBarManager = bossBarManager;
        this.parkourFailY = parkourFailY;
        this.defaultDropperAttempts = defaultDropperAttempts;
    }

    @EventHandler(ignoreCancelled = true)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        if (sessionManager.has(p)) {
            sessionManager.end(p);
            bossBarManager.remove(p);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Session s = sessionManager.get(p);
        if (s == null) return;

        if (s.mode == Mode.DROPPER) {
            int max = (s.course.dropperAttempts() != null) ? s.course.dropperAttempts() : defaultDropperAttempts;
            int left = max - s.attemptsUsed;

            if (left <= 0) {
                if (plugin.getHubLocation() != null) e.setRespawnLocation(plugin.getHubLocation());
                sessionManager.end(p);
                bossBarManager.remove(p);
                return;
            }

            e.setRespawnLocation(s.course.start());
            bossBarManager.update(p, s);
            return;
        }

        // PARKOUR: respawn at checkpoint or start
        Location respawn = s.course.start();
        if (s.checkpointIndex >= 0 && s.checkpointIndex < s.course.checkpoints().size()) {
            respawn = s.course.checkpoints().get(s.checkpointIndex);
        }
        e.setRespawnLocation(respawn);
        bossBarManager.update(p, s);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        Session s = sessionManager.get(p);
        if (s == null) return;

        if (s.mode != Mode.PARKOUR) return;

        if (e.getFrom().getBlockY() == e.getTo().getBlockY()) return;

        int y = e.getTo().getBlockY();

        int effectiveFailY = (s.course.parkourFailY() != null)
                ? s.course.parkourFailY()
                : parkourFailY;

        if (y <= effectiveFailY) {
            handleFail(p, s, "§cFailed! Resetting...");
        }
    }

    public void forceFail(Player p, String message) {
        Session s = sessionManager.get(p);
        if (s == null) return;
        handleFail(p, s, message);
    }

    @EventHandler(ignoreCancelled = true)
    public void onVoidDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Session s = sessionManager.get(p);
        if (s == null) return;

        if (e.getCause() == EntityDamageEvent.DamageCause.VOID) {
            e.setCancelled(true);
            handleFail(p, s, "§cFell into the void!");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Session s = sessionManager.get(p);
        if (s == null) return;

        if (s.mode == Mode.DROPPER && e.getCause() == EntityDamageEvent.DamageCause.FALL) {
            e.setCancelled(true);
        }
        if (s.mode == Mode.DROPPER && e.getCause() == EntityDamageEvent.DamageCause.FLY_INTO_WALL) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        Session s = sessionManager.get(p);
        if (s == null) return;

        e.setKeepInventory(true);
        e.setKeepLevel(true);
        e.getDrops().clear();

        s.attemptsUsed++;

        if (s.mode == Mode.DROPPER) {
            int max = (s.course.dropperAttempts() != null) ? s.course.dropperAttempts() : defaultDropperAttempts;
            int left = max - s.attemptsUsed;

            if (left <= 0) {
                plugin.sendTitle(p, "dropper-death-out");
                p.sendMessage(plugin.msgPrefix() + plugin.msg("dropper-out-of-attempts"));
            } else {
                plugin.sendTitle(p, "dropper-death-attempts", "left", left, "max", max);
                p.sendMessage(plugin.msgPrefix() + plugin.msg("dropper-attempts-remaining", "left", left, "max", max));
            }
        } else {
            p.sendMessage(plugin.msgPrefix() + plugin.msg("parkour-falls", "falls", s.attemptsUsed));
        }

        bossBarManager.update(p, s);
    }

    private void handleFail(Player p, Session s, String message) {
        // Parkour uses a time-based cooldown to prevent rapid double-triggers
        // from falling while multiple move events fire at the same Y.
        // Dropper skip this — DropperLandingListener already provides
        // position-based dedup, and the time-based cooldown would suppress valid
        // second falls on short courses.
        if (s.mode == Mode.PARKOUR) {
            long now = System.currentTimeMillis();
            Long last = lastParkourFailMs.get(p.getUniqueId());
            if (last != null && (now - last) < 800) return;
            lastParkourFailMs.put(p.getUniqueId(), now);
        }

        s.attemptsUsed++;

        if (s.mode == Mode.DROPPER) {
            int max = (s.course.dropperAttempts() != null) ? s.course.dropperAttempts() : defaultDropperAttempts;
            int left = max - s.attemptsUsed;

            if (left <= 0) {
                plugin.sendTitle(p, "dropper-out");
                p.sendMessage(plugin.msgPrefix() + plugin.msg("dropper-out-of-attempts"));
                endRun(p);
                return;
            }

            plugin.sendTitle(p, "dropper-missed", "left", left, "max", max);
            p.sendMessage(plugin.msgPrefix() + plugin.msg("dropper-attempts-remaining", "left", left, "max", max));
            p.teleport(s.course.start());
            bossBarManager.update(p, s);
            return;
        }

        // PARKOUR: action bar + chat, then respawn at checkpoint
        actionBar(p, plugin.msg("parkour-fail-actionbar", "falls", s.attemptsUsed));
        p.sendMessage(plugin.msgPrefix() + plugin.msg("parkour-falls", "falls", s.attemptsUsed));
        p.teleport(s.respawnLocation());
        bossBarManager.update(p, s);
    }

    private void endRun(Player p) {
        sessionManager.end(p);
        bossBarManager.remove(p);
        plugin.getInventoryManager().restore(p);
        if (plugin.getHubLocation() != null) p.teleport(plugin.getHubLocation());
    }

    private void actionBar(Player p, String msg) {
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(msg));
    }
}
