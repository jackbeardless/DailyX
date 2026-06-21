package com.jack.dailyParkour.listeners;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.BossBarManager;
import com.jack.dailyParkour.core.Mode;
import com.jack.dailyParkour.core.Session;
import com.jack.dailyParkour.core.SessionManager;
import com.jack.dailyParkour.core.DailyManager;
import com.jack.dailyParkour.db.DailyDao;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import java.sql.SQLException;

public class PlateListener implements Listener {
    private final DailyParkourPlugin plugin;
    private final SessionManager sessionManager;
    private final DailyManager dailyManager;
    private final DailyDao dao;
    private final BossBarManager bossBarManager;

    public PlateListener(
            DailyParkourPlugin plugin,
            SessionManager sessionManager,
            DailyManager dailyManager,
            DailyDao dao,
            BossBarManager bossBarManager
    ) {
        this.plugin = plugin;
        this.sessionManager = sessionManager;
        this.dailyManager = dailyManager;
        this.dao = dao;
        this.bossBarManager = bossBarManager;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPhysical(PlayerInteractEvent e) {
        if (e.getAction() != Action.PHYSICAL) return;

        Player p = e.getPlayer();
        Session s = sessionManager.get(p);
        if (s == null) return;

        Block b = e.getClickedBlock();
        if (b == null) return;

        Location plate = b.getLocation();

        // Finish?
        if (sameBlock(plate, s.course.finish())) {
            complete(p, s);
            return;
        }

        // Checkpoint?
        if (s.mode == Mode.PARKOUR) {
            for (int i = 0; i < s.course.checkpoints().size(); i++) {
                if (sameBlock(plate, s.course.checkpoints().get(i))) {
                    if (i > s.checkpointIndex) {
                        s.checkpointIndex = i;
                        actionBar(p, plugin.msg("checkpoint-actionbar",
                                "current", i + 1, "total", s.course.checkpoints().size()));
                    }
                    return;
                }
            }
        }
    }

    public void forceComplete(Player p) {
        Session s = sessionManager.get(p);
        if (s == null) return;
        complete(p, s);
    }

    private void complete(Player p, Session s) {
        String dateKey = dailyManager.currentDateKey();
        String uuid = p.getUniqueId().toString();
        long timeMs = System.currentTimeMillis() - s.startEpochMs;

        try {
            if (dao.hasCompleted(dateKey, s.mode, uuid)) {
                p.sendMessage(plugin.msgPrefix() + plugin.msg("run-already-completed", "mode", s.mode.name().toLowerCase()));
            } else {
                Integer attemptsUsed = (s.mode == Mode.DROPPER) ? s.attemptsUsed : null;
                dao.upsertCompletion(dateKey, s.mode, uuid, s.course.id(), timeMs, attemptsUsed);
                plugin.rewardPlayer(p, s.mode);
                if (plugin.getHoloBoards() != null) {
                    plugin.getHoloBoards().update(s.mode);
                }

                String timeStr = formatTime(timeMs);
                plugin.sendTitle(p, "completed", "time", timeStr);
                p.sendMessage(plugin.msgPrefix() + plugin.msg("completed", "time", timeStr));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            p.sendMessage(plugin.msgPrefix() + plugin.msg("db-error-save"));
        }

        plugin.getInventoryManager().restore(p);
        sessionManager.end(p);
        bossBarManager.remove(p);
        if (plugin.getHubLocation() != null) p.teleport(plugin.getHubLocation());
    }

    private boolean sameBlock(Location a, Location b) {
        if (a == null || b == null) return false;
        if (a.getWorld() == null || b.getWorld() == null) return false;
        if (!a.getWorld().getName().equals(b.getWorld().getName())) return false;
        return a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }

    public static String formatTime(long ms) {
        long mins = ms / 60000;
        long secs = (ms % 60000) / 1000;
        long cents = (ms % 1000) / 10;
        if (mins > 0) {
            return mins + "m " + String.format("%02d.%02ds", secs, cents);
        }
        return String.format("%d.%02ds", secs, cents);
    }

    private void actionBar(Player p, String msg) {
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(msg));
    }
}
