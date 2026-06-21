package com.jack.dailyParkour.core;

import com.jack.dailyParkour.DailyParkourPlugin;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BossBarManager {
    private final DailyParkourPlugin plugin;
    private final boolean enabled;
    private final int defaultDropperAttempts;

    private final Map<UUID, BossBar> bars = new HashMap<>();

    public BossBarManager(DailyParkourPlugin plugin, boolean enabled, int defaultDropperAttempts) {
        this.plugin = plugin;
        this.enabled = enabled;
        this.defaultDropperAttempts = defaultDropperAttempts;
    }

    public void show(Player p, Session s) {
        if (!enabled) return;

        BossBar bar = bars.get(p.getUniqueId());
        if (bar == null) {
            bar = Bukkit.createBossBar("", BarColor.GREEN, BarStyle.SEGMENTED_10);
            bar.addPlayer(p);
            bars.put(p.getUniqueId(), bar);
        } else {
            if (!bar.getPlayers().contains(p)) bar.addPlayer(p);
        }
        update(p, s);
        bar.setVisible(true);
    }

    public void update(Player p, Session s) {
        if (!enabled) return;
        BossBar bar = bars.get(p.getUniqueId());
        if (bar == null) return;

        if (s.mode == Mode.DROPPER) {
            int max = (s.course.dropperAttempts() != null) ? s.course.dropperAttempts() : defaultDropperAttempts;
            int used = s.attemptsUsed;
            int left = Math.max(0, max - used);
            double progress = max <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, left / (double) max));

            // Colour shifts green → yellow → red as attempts are spent
            BarColor color;
            if (progress > 0.6) {
                color = BarColor.GREEN;
            } else if (progress > 0.3) {
                color = BarColor.YELLOW;
            } else {
                color = BarColor.RED;
            }
            bar.setColor(color);
            bar.setStyle(BarStyle.SEGMENTED_10);
            bar.setProgress(progress);
            bar.setTitle(plugin.msgPrefix()
                    + "§fDropper §8| §eAttempts: §f" + left + " §8/ §f" + max
                    + "   §8(Used: §e" + used + "§8)");
        } else {
            // Parkour — unlimited, track fails
            bar.setColor(BarColor.BLUE);
            bar.setStyle(BarStyle.SOLID);
            bar.setProgress(1.0);
            bar.setTitle(plugin.msgPrefix()
                    + "§fParkour §8| §eAttempts: §f∞"
                    + "   §8(Fails: §e" + s.attemptsUsed + "§8)");
        }
    }

    public void remove(Player p) {
        BossBar bar = bars.remove(p.getUniqueId());
        if (bar != null) {
            bar.removeAll();
            bar.setVisible(false);
        }
    }
}
