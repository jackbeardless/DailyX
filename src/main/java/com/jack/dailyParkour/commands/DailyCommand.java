package com.jack.dailyParkour.commands;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.BossBarManager;
import com.jack.dailyParkour.core.LeaderboardEntry;
import com.jack.dailyParkour.core.Mode;
import com.jack.dailyParkour.core.SessionManager;
import com.jack.dailyParkour.gui.DailyMenu;
import com.jack.dailyParkour.listeners.PlateListener;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class DailyCommand implements CommandExecutor {
    private final DailyParkourPlugin plugin;
    private final SessionManager sessionManager;
    private final BossBarManager bossBarManager;

    public DailyCommand(DailyParkourPlugin plugin, SessionManager sessionManager, BossBarManager bossBarManager) {
        this.plugin = plugin;
        this.sessionManager = sessionManager;
        this.bossBarManager = bossBarManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (args.length == 0) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("This command can only be used by players.");
                return true;
            }
            if (plugin.getConfig().getBoolean("gui.enabled", true)) {
                DailyMenu.open(plugin, p);
                return true;
            }
            p.sendMessage(plugin.msgPrefix() + plugin.msg("daily-usage"));
            return true;
        }

        if (args.length >= 2 && args[0].equalsIgnoreCase("top")) {
            Mode mode = args[1].equalsIgnoreCase("dropper") ? Mode.DROPPER : Mode.PARKOUR;
            showLeaderboard(sender, mode);
            return true;
        }

        if (args[0].equalsIgnoreCase("leave")) {
            if (!(sender instanceof Player p)) return true;

            bossBarManager.remove(p);

            if (!sessionManager.has(p)) {
                p.sendMessage(plugin.msgPrefix() + plugin.msg("not-in-run"));
                return true;
            }

            sessionManager.end(p);
            bossBarManager.remove(p);
            plugin.getInventoryManager().restore(p);
            p.sendMessage(plugin.msgPrefix() + plugin.msg("left-run"));
            if (plugin.getHubLocation() != null) p.teleport(plugin.getHubLocation());
            return true;
        }

        sender.sendMessage(plugin.msgPrefix() + plugin.msg("unknown-subcommand"));
        return true;
    }

    private void showLeaderboard(CommandSender sender, Mode mode) {
        try {
            List<LeaderboardEntry> top = plugin.getDailyDao().getTop(
                    plugin.getDailyManager().currentDateKey(), mode, 10);

            String header = plugin.msg("leaderboard-header");
            String title  = mode == Mode.PARKOUR ? plugin.msg("leaderboard-title-parkour")
                                                 : plugin.msg("leaderboard-title-dropper");
            sender.sendMessage(header);
            sender.sendMessage(title);
            sender.sendMessage(header);

            if (top.isEmpty()) {
                sender.sendMessage(plugin.msg("leaderboard-empty"));
                sender.sendMessage(header);
                return;
            }

            List<String> medals = plugin.msgList("leaderboard-medals");
            int pos = 1;
            for (LeaderboardEntry e : top) {
                String name;
                try {
                    name = Bukkit.getOfflinePlayer(UUID.fromString(e.uuid)).getName();
                    if (name == null || name.isBlank()) name = "Unknown";
                } catch (Exception ex) {
                    name = "Unknown";
                }

                String medal   = pos <= medals.size() ? medals.get(pos - 1)
                                                      : plugin.msg("leaderboard-rank", "rank", pos);
                String timeStr = PlateListener.formatTime(e.timeMs);

                if (mode == Mode.DROPPER && e.attempts != null) {
                    sender.sendMessage(plugin.msg("leaderboard-entry-dropper",
                            "medal", medal, "name", name, "time", timeStr, "fails", e.attempts));
                } else {
                    sender.sendMessage(plugin.msg("leaderboard-entry",
                            "medal", medal, "name", name, "time", timeStr));
                }
                pos++;
            }

            sender.sendMessage(header);

        } catch (Exception ex) {
            ex.printStackTrace();
            sender.sendMessage(plugin.msgPrefix() + plugin.msg("leaderboard-error"));
        }
    }
}
