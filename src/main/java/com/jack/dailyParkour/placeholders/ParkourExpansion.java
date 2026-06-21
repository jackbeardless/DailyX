package com.jack.dailyParkour.placeholders;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.LeaderboardEntry;
import com.jack.dailyParkour.core.Mode;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.sql.SQLException;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ParkourExpansion extends PlaceholderExpansion {

    private final DailyParkourPlugin plugin;

    private final Map<Mode, List<LeaderboardEntry>> leaderboardCache = new HashMap<>();
    private long lastCacheUpdate = 0;

    public ParkourExpansion(DailyParkourPlugin plugin) {
        this.plugin = plugin;
    }

    @Override public @NotNull String getIdentifier() { return "dailyparkour"; }
    @Override public @NotNull String getAuthor()     { return "Jack"; }
    @Override public @NotNull String getVersion()    { return "1.0.0"; }
    @Override public boolean persist()               { return true; }
    @Override public String getRequiredPlugin()      { return "DailyParkour"; }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";

        updateLeaderboardCache();

        String uuid    = player.getUniqueId().toString();
        String dateKey = plugin.getDailyManager().currentDateKey();

        // %dailyparkour_reset_time%
        if (params.equalsIgnoreCase("reset_time")) {
            ZonedDateTime now  = ZonedDateTime.now(plugin.getDailyManager().getZoneId());
            ZonedDateTime next = now.with(plugin.getDailyManager().getResetTime());
            if (now.isAfter(next)) next = next.plusDays(1);
            Duration d = Duration.between(now, next);
            return String.format("%dh %dm", d.toHours(), d.toMinutesPart());
        }

        // %dailyparkour_completed_PARKOUR%  /  %dailyparkour_completed_DROPPER%
        if (params.startsWith("completed_")) {
            try {
                Mode mode = Mode.valueOf(params.replace("completed_", "").toUpperCase());
                boolean done = plugin.getDailyDao().hasCompleted(dateKey, mode, uuid);
                return done ? "&aCompleted" : "&cNot Completed";
            } catch (Exception e) { return "No"; }
        }

        // %dailyparkour_my_time_PARKOUR%  /  _DROPPER
        if (params.startsWith("my_time_")) {
            try {
                Mode mode = Mode.valueOf(params.replace("my_time_", "").toUpperCase());
                return leaderboardCache.getOrDefault(mode, Collections.emptyList()).stream()
                        .filter(e -> e.uuid.equals(uuid))
                        .map(e -> formatTime(e.timeMs))
                        .findFirst().orElse("---");
            } catch (Exception e) { return "---"; }
        }

        // %dailyparkour_my_position_PARKOUR%  /  _DROPPER
        // Returns the viewing player's rank today ("1", "5", …) or "---" if unranked.
        if (params.startsWith("my_position_")) {
            try {
                Mode mode = Mode.valueOf(params.replace("my_position_", "").toUpperCase());
                List<LeaderboardEntry> list = leaderboardCache.getOrDefault(mode, Collections.emptyList());
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i).uuid.equals(uuid)) return String.valueOf(i + 1);
                }
                return "---";
            } catch (Exception e) { return "---"; }
        }

        // %dailyparkour_top_uuid_PARKOUR_1%
        if (params.startsWith("top_uuid_")) {
            return getEntry(params.replace("top_uuid_", ""), "uuid");
        }

        // %dailyparkour_top_name_PARKOUR_1%
        if (params.startsWith("top_name_")) {
            return getEntry(params.replace("top_name_", ""), "name");
        }

        // %dailyparkour_top_time_PARKOUR_1%
        if (params.startsWith("top_time_")) {
            return getEntry(params.replace("top_time_", ""), "time");
        }

        // %dailyparkour_top_fails_DROPPER_1%  (dropper attempts/fails)
        if (params.startsWith("top_fails_")) {
            return getEntry(params.replace("top_fails_", ""), "fails");
        }

        return null;
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private String getEntry(String params, String field) {
        try {
            // params format: "PARKOUR_1" or "DROPPER_3"
            int lastUnderscore = params.lastIndexOf('_');
            Mode mode = Mode.valueOf(params.substring(0, lastUnderscore).toUpperCase());
            int pos   = Integer.parseInt(params.substring(lastUnderscore + 1)) - 1;

            List<LeaderboardEntry> entries = leaderboardCache.get(mode);
            if (entries == null || pos >= entries.size()) return "---";

            LeaderboardEntry e = entries.get(pos);

            return switch (field) {
                case "uuid"  -> e.uuid;
                case "name"  -> {
                    try {
                        String n = Bukkit.getOfflinePlayer(java.util.UUID.fromString(e.uuid)).getName();
                        yield (n != null && !n.isBlank()) ? n : "Unknown";
                    } catch (Exception ex) { yield "Unknown"; }
                }
                case "time"  -> formatTime(e.timeMs);
                case "fails" -> e.attempts != null ? String.valueOf(e.attempts) : "-";
                default      -> "---";
            };
        } catch (Exception e) {
            return "---";
        }
    }

    private void updateLeaderboardCache() {
        if (System.currentTimeMillis() - lastCacheUpdate < 30_000) return;
        lastCacheUpdate = System.currentTimeMillis();

        String key = plugin.getDailyManager().currentDateKey();
        for (Mode mode : Mode.values()) {
            try {
                leaderboardCache.put(mode, plugin.getDailyDao().getTop(key, mode, 10));
            } catch (SQLException e) {
                plugin.getLogger().warning("Failed to refresh PAPI leaderboard cache for " + mode);
            }
        }
    }

    private String formatTime(long ms) {
        if (ms <= 0) return "---";
        long mins  = ms / 60000;
        long secs  = (ms % 60000) / 1000;
        long cents = (ms % 1000) / 10;
        if (mins > 0) return String.format("%dm %02d.%02ds", mins, secs, cents);
        return String.format("%d.%02ds", secs, cents);
    }
}
