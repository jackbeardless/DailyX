package com.jack.dailyParkour.gui;

import com.jack.dailyParkour.DailyParkourPlugin;
import com.jack.dailyParkour.core.Mode;
import com.jack.dailyParkour.core.Session;
import com.jack.dailyParkour.listeners.PlateListener;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DailyMenu {

    public static final int SIZE = 27;

    // ── Slot layout (3 rows × 9) ──────────────────────────────────────────────
    //  Row 0 (0-8):  black glass border
    //  Row 1 (9-17): [B][G][PARKOUR][G][INFO][C][DROPPER][C][B]
    //  Row 2 (18-26):[B][B][TOP_P][B][LEAVE][B][TOP_D][B][B]
    //
    //  G = lime accent glass  C = cyan accent glass  B = black glass
    public static final int SLOT_PARKOUR    = 11;
    public static final int SLOT_DROPPER    = 15;
    public static final int SLOT_INFO       = 13;
    public static final int SLOT_LEAVE      = 22;
    public static final int SLOT_TOP_PARKOUR = 20;
    public static final int SLOT_TOP_DROPPER = 24;

    public static String title(DailyParkourPlugin plugin) {
        return plugin.color(plugin.getConfig().getString("gui.title", "&b&lDaily Challenges"));
    }

    public static void open(DailyParkourPlugin plugin, Player p) {
        Inventory inv = Bukkit.createInventory(null, SIZE, title(plugin));

        // ── Background ─────────────────────────────────────────────────────────
        ItemStack black = glass(Material.BLACK_STAINED_GLASS_PANE,  plugin.color("&0 "));
        ItemStack lime  = glass(Material.LIME_STAINED_GLASS_PANE,   plugin.color("&a "));
        ItemStack cyan  = glass(Material.CYAN_STAINED_GLASS_PANE,   plugin.color("&b "));

        for (int i = 0; i < SIZE; i++) inv.setItem(i, black);

        // Lime accents flanking the parkour button (slots 10, 12)
        inv.setItem(10, lime);
        inv.setItem(12, lime);

        // Cyan accents flanking the dropper button (slots 14, 16)
        inv.setItem(14, cyan);
        inv.setItem(16, cyan);

        // ── Main buttons ───────────────────────────────────────────────────────
        inv.setItem(SLOT_PARKOUR, buildModeItem(plugin, p, Mode.PARKOUR));
        inv.setItem(SLOT_DROPPER, buildModeItem(plugin, p, Mode.DROPPER));

        // ── Centre info item ───────────────────────────────────────────────────
        inv.setItem(SLOT_INFO, buildInfoItem(plugin));

        // ── Leaderboard shortcuts ──────────────────────────────────────────────
        inv.setItem(SLOT_TOP_PARKOUR, item(Material.GOLD_INGOT,
                plugin.color("&6&lTop Parkour"),
                List.of(
                        plugin.color("&7Today's fastest completions"),
                        plugin.color("&8Click to view Top 10")
                ), false));

        inv.setItem(SLOT_TOP_DROPPER, item(Material.DIAMOND,
                plugin.color("&b&lTop Dropper"),
                List.of(
                        plugin.color("&7Today's fastest completions"),
                        plugin.color("&8Click to view Top 10")
                ), false));

        // ── Leave button ───────────────────────────────────────────────────────
        Session s = plugin.getSessionManager().get(p);
        if (s != null) {
            inv.setItem(SLOT_LEAVE, item(Material.BARRIER,
                    plugin.color("&c&lLeave Challenge"),
                    List.of(
                            plugin.color("&7Currently in: &f" + niceMode(s.mode)),
                            plugin.color("&7Course: &f" + s.course.id()),
                            plugin.color("&8Click to leave")
                    ), false));
        } else {
            inv.setItem(SLOT_LEAVE, item(Material.BARRIER,
                    plugin.color("&c&lLeave Challenge"),
                    List.of(
                            plugin.color("&8Not currently in a run"),
                            plugin.color("&8Click to leave anyway")
                    ), false));
        }

        p.openInventory(inv);
    }

    // ── Mode button ────────────────────────────────────────────────────────────

    private static ItemStack buildModeItem(DailyParkourPlugin plugin, Player p, Mode mode) {
        String dateKey = plugin.getDailyManager().currentDateKey();
        String uuid = p.getUniqueId().toString();

        boolean completed = false;
        Optional<String> assigned = Optional.empty();
        String dbError = null;

        try {
            completed = plugin.getDailyDao().hasCompleted(dateKey, mode, uuid);
            assigned  = plugin.getDailyDao().getAssignedCourse(dateKey, mode, uuid);
        } catch (SQLException ex) {
            dbError = ex.getClass().getSimpleName();
        }

        boolean parkour = mode == Mode.PARKOUR;

        Material mat;
        String title;
        if (parkour) {
            mat   = completed ? Material.EMERALD_BLOCK : Material.LIME_CONCRETE;
            title = completed ? "&a&l✔ Daily Parkour &a(Done)" : "&a&lDaily Parkour";
        } else {
            mat   = completed ? Material.DIAMOND_BLOCK : Material.CYAN_CONCRETE;
            title = completed ? "&b&l✔ Daily Dropper &b(Done)" : "&b&lDaily Dropper";
        }

        List<String> lore = new ArrayList<>();

        // Status line
        if (dbError != null) {
            lore.add(plugin.color("&cDB Error: &7" + dbError));
        } else if (completed) {
            lore.add(plugin.color("&aStatus: &fCompleted today §8✔"));
        } else {
            lore.add(plugin.color("&eStatus: &fNot yet completed"));
        }

        // Assigned course
        if (dbError == null) {
            if (assigned.isPresent() && assigned.get() != null && !assigned.get().isBlank()) {
                lore.add(plugin.color("&7Course: &f" + assigned.get()));
            } else {
                lore.add(plugin.color("&7Course: &8(assigned on join)"));
            }
        }

        // Attempts info
        if (parkour) {
            lore.add(plugin.color("&7Attempts: &fUnlimited"));
        } else {
            int def = plugin.getConfig().getInt("dropper.defaultAttempts", 5);
            lore.add(plugin.color("&7Attempts: &f" + def + " §8(per course default)"));
        }

        lore.add(plugin.color("&8 "));
        addMiniTop(plugin, lore, mode, dateKey);
        lore.add(plugin.color("&8 "));

        if (completed) {
            lore.add(plugin.color("&8Click to view leaderboard"));
        } else {
            lore.add(plugin.color(parkour ? "&aClick to start →" : "&bClick to start →"));
        }

        return item(mat, plugin.color(title), lore, completed);
    }

    // ── Info item (centre slot) ────────────────────────────────────────────────

    private static ItemStack buildInfoItem(DailyParkourPlugin plugin) {
        java.time.Duration d = plugin.getDailyManager().timeUntilNextReset();
        long total = Math.max(0, d.getSeconds());
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long s = total % 60;

        String resetLine = String.format("&f%dh %02dm %02ds", h, m, s);

        return item(Material.CLOCK,
                plugin.color("&e&lDaily Reset"),
                List.of(
                        plugin.color("&7Resets in: " + resetLine),
                        plugin.color("&8New courses assigned each day")
                ), false);
    }

    // ── Mini top-3 in lore ─────────────────────────────────────────────────────

    private static void addMiniTop(DailyParkourPlugin plugin, List<String> lore, Mode mode, String dateKey) {
        lore.add(plugin.color("&e&lTop Today:"));
        try {
            List<com.jack.dailyParkour.core.LeaderboardEntry> top =
                    plugin.getDailyDao().getTop(dateKey, mode, 3);

            if (top.isEmpty()) {
                lore.add(plugin.color("  &8No completions yet — be first!"));
                return;
            }

            String[] medals = {"&6①", "&7②", "&7③"};
            int pos = 0;
            for (com.jack.dailyParkour.core.LeaderboardEntry e : top) {
                String name = "Unknown";
                try {
                    String n = Bukkit.getOfflinePlayer(java.util.UUID.fromString(e.uuid)).getName();
                    if (n != null && !n.isBlank()) name = n;
                } catch (Exception ignored) {}

                String timeStr = PlateListener.formatTime(e.timeMs);
                String medal = pos < medals.length ? medals[pos] : "&7" + (pos + 1) + ".";

                if (mode == Mode.DROPPER && e.attempts != null) {
                    lore.add(plugin.color("  " + medal + " &f" + name + " &a" + timeStr + " &8(" + e.attempts + " fails)"));
                } else {
                    lore.add(plugin.color("  " + medal + " &f" + name + " &a" + timeStr));
                }
                pos++;
            }
        } catch (Exception ex) {
            lore.add(plugin.color("  &c- Error loading top"));
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private static ItemStack glass(Material mat, String name) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            it.setItemMeta(meta);
        }
        return it;
    }

    private static ItemStack item(Material mat, String name, List<String> lore, boolean glow) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null) meta.setLore(lore);
            if (glow) meta.setEnchantmentGlintOverride(true);
            it.setItemMeta(meta);
        }
        return it;
    }

    private static String niceMode(Mode mode) {
        return mode == Mode.PARKOUR ? "Parkour" : "Dropper";
    }
}
