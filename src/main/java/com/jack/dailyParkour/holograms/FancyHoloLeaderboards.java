package com.jack.dailyParkour.holograms;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.LeaderboardEntry;
import com.jack.dailyParkour.core.Mode;
import de.oliver.fancyholograms.api.FancyHologramsPlugin;
import de.oliver.fancyholograms.api.HologramManager;
import de.oliver.fancyholograms.api.data.TextHologramData;
import de.oliver.fancyholograms.api.hologram.Hologram;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FancyHoloLeaderboards {

    private final DailyParkourPlugin plugin;
    private int taskId = -1;

    public FancyHoloLeaderboards(DailyParkourPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("holograms.enabled", true)
                && Bukkit.getPluginManager().isPluginEnabled("FancyHolograms");
    }

    public void start() {
        if (!isEnabled()) return;

        // Ensure holograms exist
        ensureHologram(Mode.PARKOUR);
        ensureHologram(Mode.DROPPER);

        // Initial update
        update(Mode.PARKOUR);
        update(Mode.DROPPER);

        int seconds = Math.max(5, plugin.getConfig().getInt("holograms.updateSeconds", 10));
        taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, () -> {
            if (!isEnabled()) return;
            update(Mode.PARKOUR);
            update(Mode.DROPPER);
        }, 20L * seconds, 20L * seconds);
    }

    public void stop() {
        if (taskId != -1) {
            Bukkit.getScheduler().cancelTask(taskId);
            taskId = -1;
        }
    }

    public void update(Mode mode) {
        if (!isEnabled()) return;

        String name = holoName(mode);
        Hologram holo = FancyHologramsPlugin.get().getHologramManager().getHologram(name).orElse(null);
        if (holo == null) return;

        String dateKey = plugin.getDailyManager().currentDateKey();

        List<LeaderboardEntry> top;
        try {
            top = plugin.getDailyDao().getTop(dateKey, mode, 10);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        List<String> lines = new ArrayList<>();
        lines.add(plugin.color("&6&lDaily " + (mode == Mode.PARKOUR ? "Parkour" : "Dropper") + " Top"));
        lines.add(plugin.color("&7Date: &f" + dateKey));
        lines.add(plugin.color("&8----------------"));

        if (top.isEmpty()) {
            lines.add(plugin.color("&7No completions yet!"));
        } else {
            int pos = 1;
            for (LeaderboardEntry e : top) {
                String playerName = "Unknown";
                try {
                    String n = Bukkit.getOfflinePlayer(UUID.fromString(e.uuid)).getName();
                    if (n != null && !n.isBlank()) playerName = n;
                } catch (Exception ignored) {}

                double seconds = e.timeMs / 1000.0;

                if (mode == Mode.DROPPER && e.attempts != null) {
                    lines.add(plugin.color("&e#" + pos + " &f" + playerName + " &a" + seconds + "s &7(" + e.attempts + " fails)"));
                } else {
                    lines.add(plugin.color("&e#" + pos + " &f" + playerName + " &a" + seconds + "s"));
                }
                pos++;
            }
        }

        // Apply lines (Text hologram)
        if (holo.getData() instanceof TextHologramData textData) {
            textData.setText(lines);
            holo.forceUpdate();
            holo.queueUpdate();
        }
    }

    public void move(Mode mode) {
        if (!isEnabled()) return;

        String name = holoName(mode);
        var manager = FancyHologramsPlugin.get().getHologramManager();

        // if it doesn't exist yet, create it
        ensureHologram(mode);

        Hologram holo = manager.getHologram(name).orElse(null);
        if (holo == null) return;

        Location loc = holoLocation(mode);
        if (loc == null) return;

        // move the hologram
        holo.getData().setLocation(loc);
        holo.forceUpdate();
        holo.queueUpdate();

        // also update text
        update(mode);
    }


    private void ensureHologram(Mode mode) {
        HologramManager manager = FancyHologramsPlugin.get().getHologramManager();
        String name = holoName(mode);

        if (manager.getHologram(name).isPresent()) return;

        Location loc = holoLocation(mode);
        if (loc == null) {
            plugin.getLogger().warning("Hologram location missing/invalid for " + mode);
            return;
        }

        TextHologramData data = new TextHologramData(name, loc);
        data.setPersistent(true);

        Hologram holo = manager.create(data);
        manager.addHologram(holo);
    }

    private String holoName(Mode mode) {
        String path = (mode == Mode.PARKOUR) ? "holograms.parkour.name" : "holograms.dropper.name";
        return plugin.getConfig().getString(path, mode == Mode.PARKOUR ? "daily_parkour_top" : "daily_dropper_top");
    }

    private Location holoLocation(Mode mode) {
        String base = (mode == Mode.PARKOUR) ? "holograms.parkour" : "holograms.dropper";
        String worldName = plugin.getConfig().getString(base + ".world", "world");
        World w = Bukkit.getWorld(worldName);
        if (w == null) return null;

        double x = plugin.getConfig().getDouble(base + ".x");
        double y = plugin.getConfig().getDouble(base + ".y");
        double z = plugin.getConfig().getDouble(base + ".z");
        return new Location(w, x, y, z);
    }
}
