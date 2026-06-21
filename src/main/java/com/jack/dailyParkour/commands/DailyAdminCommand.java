package com.jack.dailyParkour.commands;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.admin.CourseEditorSession;
import com.jack.dailyParkour.core.Mode;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import com.jack.dailyParkour.core.*;

public class DailyAdminCommand implements CommandExecutor {

    private final DailyParkourPlugin plugin;
    private final Map<UUID, CourseEditorSession> editing = new HashMap<>();

    public DailyAdminCommand(DailyParkourPlugin plugin) {
        this.plugin = plugin;
    }

    private CourseEditorSession session(Player p) {
        return editing.get(p.getUniqueId());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player p)) return true;
        if (!p.hasPermission("dailyparkour.admin")) {
            p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.no-permission"));
            return true;
        }

        if (args.length == 0) {
            plugin.msgList("admin.help").forEach(p::sendMessage);
            return true;
        }

        switch (args[0].toLowerCase()) {

            case "create" -> {
                if (args.length < 3) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.create-usage"));
                    return true;
                }

                Mode mode = args[1].equalsIgnoreCase("dropper") ? Mode.DROPPER : Mode.PARKOUR;
                String id = args[2];

                editing.put(p.getUniqueId(), new CourseEditorSession(mode, id));
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.create-started", "id", id, "mode", mode));
            }
            case "setfaily" -> {
                CourseEditorSession s = session(p);
                if (s == null) return msg(p);

                if (s.mode != Mode.PARKOUR) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setfaily-not-parkour"));
                    return true;
                }

                if (args.length < 2) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setfaily-usage"));
                    return true;
                }

                int y;
                try {
                    y = Integer.parseInt(args[1]);
                } catch (NumberFormatException ex) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setfaily-invalid"));
                    return true;
                }

                s.parkourFailY = y;
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setfaily", "y", y));
                return true;
            }
            case "edit" -> {
                if (args.length < 2) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.edit-usage"));
                    return true;
                }

                String id = args[1];
                Course existing = plugin.getCourseManager().get(id);
                if (existing == null) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.edit-not-found", "id", id));
                    return true;
                }

                CourseEditorSession s = new CourseEditorSession(existing.mode(), existing.id());

                // start/finish
                s.start = existing.start();
                s.finish = existing.finish();

                // parkour checkpoints
                if (existing.mode() == Mode.PARKOUR) {
                    if (existing.checkpoints() != null) {
                        s.checkpoints.addAll(existing.checkpoints());
                    }
                    s.parkourFailY = existing.parkourFailY(); // per-course failY if set
                }

                // dropper fields
                if (existing.mode() == Mode.DROPPER) {
                    s.dropperAttempts = existing.dropperAttempts();
                    s.dropperFinishY = existing.dropperFinishY();
                }

                editing.put(p.getUniqueId(), s);

                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.edit-started", "id", id, "mode", existing.mode().name()));
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.edit-hint"));
                return true;
            }

            case "reload" -> {
                plugin.reloadConfig();
                plugin.getCourseManager().load();
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.reload"));
            }

            case "clearchk", "clearcheckpoints" -> {
                CourseEditorSession s = session(p);
                if (s == null) return msg(p);

                if (s.mode != Mode.PARKOUR) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.clearchk-not-parkour"));
                    return true;
                }

                s.checkpoints.clear();
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.clearchk"));
                return true;
            }

            case "clear" -> {
                // Usage:
                //   /dailyadmin clear <player|me> [parkour|dropper]
                // Without a mode arg both modes are cleared.
                // "me" resolves to the executing admin's own name.
                if (args.length < 2) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.clear-usage"));
                    return true;
                }

                String name = args[1].equalsIgnoreCase("me") ? p.getName() : args[1];

                // Prefer online lookup; fall back to offline (deprecated but unavoidable by name)
                org.bukkit.entity.Player online = org.bukkit.Bukkit.getPlayerExact(name);
                org.bukkit.OfflinePlayer target;
                if (online != null) {
                    target = online;
                } else {
                    @SuppressWarnings("deprecation")
                    org.bukkit.OfflinePlayer off = org.bukkit.Bukkit.getOfflinePlayer(name);
                    target = off;
                }

                if (target.getUniqueId() == null) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.clear-unknown-player", "player", name));
                    return true;
                }

                String dateKey = plugin.getDailyManager().currentDateKey();
                String uuid = target.getUniqueId().toString();

                // Optional mode filter
                Mode modeFilter = null;
                if (args.length >= 3) {
                    if (args[2].equalsIgnoreCase("parkour")) {
                        modeFilter = Mode.PARKOUR;
                    } else if (args[2].equalsIgnoreCase("dropper")) {
                        modeFilter = Mode.DROPPER;
                    } else {
                        p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.clear-unknown-mode", "mode", args[2]));
                        return true;
                    }
                }

                try {
                    int deleted;
                    String modeLabel;
                    if (modeFilter != null) {
                        deleted = plugin.getDailyDao().clearTodayMode(dateKey, modeFilter, uuid);
                        modeLabel = modeFilter.name().toLowerCase();
                    } else {
                        deleted = plugin.getDailyDao().clearToday(dateKey, uuid);
                        modeLabel = "all modes";
                    }

                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.clear-success",
                            "player", name, "mode", modeLabel, "date", dateKey, "rows", deleted));

                    // If the target is currently in a session, kick them out
                    if (online != null && plugin.getSessionManager().has(online)) {
                        plugin.getSessionManager().end(online);
                        plugin.getBossBarManager().remove(online);
                        plugin.getInventoryManager().restore(online);
                        if (plugin.getHubLocation() != null) online.teleport(plugin.getHubLocation());
                        online.sendMessage(plugin.msgPrefix() + plugin.msg("admin.clear-target-notified"));
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.clear-db-error"));
                }

                return true;
            }


            case "setholopos" -> {
                if (args.length < 2) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setholopos-usage"));
                    return true;
                }

                Mode mode = args[1].equalsIgnoreCase("dropper") ? Mode.DROPPER : Mode.PARKOUR;

                Location loc = p.getLocation();
                String base = (mode == Mode.PARKOUR) ? "holograms.parkour" : "holograms.dropper";

                plugin.getConfig().set(base + ".world", loc.getWorld().getName());
                plugin.getConfig().set(base + ".x", loc.getX());
                plugin.getConfig().set(base + ".y", loc.getY());
                plugin.getConfig().set(base + ".z", loc.getZ());

                plugin.saveConfigSafely();

                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setholopos"));

                if (plugin.getHoloBoards() != null) {
                    plugin.getHoloBoards().move(mode);
                }

                return true;
            }


            case "setstart" -> {
                CourseEditorSession s = session(p);
                if (s == null) return msg(p);

                s.start = p.getLocation();
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setstart"));
            }

            case "addcheckpoint" -> {
                CourseEditorSession s = session(p);
                if (s == null) return msg(p);
                if (s.mode != Mode.PARKOUR) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.addcheckpoint-not-parkour"));
                    return true;
                }

                s.checkpoints.add(p.getLocation());
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.addcheckpoint", "count", s.checkpoints.size()));
            }

            case "setfinish" -> {
                CourseEditorSession s = session(p);
                if (s == null) return msg(p);

                s.finish = p.getLocation();
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setfinish"));
            }

            case "setattempts" -> {
                CourseEditorSession s = session(p);
                if (s == null) return msg(p);

                if (s.mode != Mode.DROPPER) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setattempts-not-dropper"));
                    return true;
                }
                if (args.length < 2) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setattempts-usage"));
                    return true;
                }
                try {
                    s.dropperAttempts = Integer.parseInt(args[1]);
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setattempts", "attempts", s.dropperAttempts));
                } catch (NumberFormatException ex) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setattempts-invalid"));
                }
            }

            case "setfinishy" -> {
                CourseEditorSession s = session(p);
                if (s == null) return msg(p);

                if (s.mode != Mode.DROPPER) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setfinishy-not-dropper"));
                    return true;
                }
                if (args.length < 2) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setfinishy-usage"));
                    return true;
                }
                try {
                    s.dropperFinishY = Integer.parseInt(args[1]);
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setfinishy", "y", s.dropperFinishY));
                } catch (NumberFormatException ex) {
                    p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.setfinishy-invalid"));
                }
            }

            case "cancel" -> {
                editing.remove(p.getUniqueId());
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.cancel"));
            }

            case "save" -> {
                CourseEditorSession s = session(p);
                if (s == null) return msg(p);

                plugin.getCourseManager().saveFromEditor(s);
                editing.remove(p.getUniqueId());
                p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.save", "id", s.id));

                if (s.mode == Mode.PARKOUR && s.parkourFailY != null) {
                    p.sendMessage(plugin.msg("admin.save-faily", "y", s.parkourFailY));
                }
                if (s.mode == Mode.DROPPER && s.dropperFinishY != null) {
                    p.sendMessage(plugin.msg("admin.save-finishy", "y", s.dropperFinishY));
                }
                if (s.mode == Mode.DROPPER && s.dropperAttempts != null) {
                    p.sendMessage(plugin.msg("admin.save-attempts", "attempts", s.dropperAttempts));
                }
            }
        }

        return true;
    }

    private boolean msg(Player p) {
        p.sendMessage(plugin.msgPrefix() + plugin.msg("admin.not-editing"));
        return true;
    }
}
