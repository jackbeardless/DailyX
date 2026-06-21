package com.jack.dailyParkour.commands;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.*;
import com.jack.dailyParkour.db.DailyDao;
import org.bukkit.Location;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.sql.SQLException;

public class DailyParkourCommand implements CommandExecutor {
    private final DailyParkourPlugin plugin;
    private final DailyManager dailyManager;
    private final SessionManager sessionManager;
    private final DailyDao dao;

    public DailyParkourCommand(DailyParkourPlugin plugin, DailyManager dailyManager, SessionManager sessionManager, DailyDao dao) {
        this.plugin = plugin;
        this.dailyManager = dailyManager;
        this.sessionManager = sessionManager;
        this.dao = dao;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;

        if (!p.hasPermission("dailyparkour.use")) {
            p.sendMessage(plugin.msgPrefix() + plugin.msg("no-permission"));
            return true;
        }

        if (args.length == 0 || !args[0].equalsIgnoreCase("join")) {
            p.sendMessage(plugin.msgPrefix() + plugin.msg("parkour-usage"));
            return true;
        }

        if (sessionManager.has(p)) {
            p.sendMessage(plugin.msgPrefix() + plugin.msg("already-in-run"));
            return true;
        }

        String dateKey = dailyManager.currentDateKey();
        String uuid = p.getUniqueId().toString();

        try {
            if (dao.hasCompleted(dateKey, Mode.PARKOUR, uuid)) {
                p.sendMessage(plugin.msgPrefix() + plugin.msg("parkour-already-completed"));
                return true;
            }

            Course course = dailyManager.getOrAssignCourse(dateKey, Mode.PARKOUR, uuid);
            if (course == null || course.start().getWorld() == null) {
                p.sendMessage(plugin.msgPrefix() + plugin.msg("parkour-no-courses"));
                return true;
            }

            // Teleport first (handles cross-world). Then start session next tick.
            p.teleport(course.start());

            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!p.isOnline() || sessionManager.has(p)) return;

                Session session = new Session(Mode.PARKOUR, course);
                sessionManager.start(p, session);
                plugin.getInventoryManager().applyDailyLayout(p);
                plugin.getBossBarManager().show(p, session);

                plugin.sendTitle(p, "parkour-start", "course", course.id());
                p.sendMessage(plugin.msgPrefix() + plugin.msg("parkour-started", "course", course.id()));
            });

            return true;

        } catch (SQLException ex) {
            ex.printStackTrace();
            p.sendMessage(plugin.msgPrefix() + plugin.msg("db-error"));
            return true;
        }
    }

    @SuppressWarnings("unused")
    private void teleportHub(Player p) {
        Location hub = plugin.getHubLocation();
        if (hub != null) p.teleport(hub);
    }
}
