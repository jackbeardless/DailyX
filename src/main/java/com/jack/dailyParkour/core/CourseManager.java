package com.jack.dailyParkour.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import com.jack.dailyParkour.admin.CourseEditorSession;
import org.bukkit.configuration.file.FileConfiguration;
import java.util.ArrayList;
import java.util.List;

import java.io.IOException;

import java.io.File;
import java.util.*;

public class CourseManager {
    private final JavaPlugin plugin;
    private final Map<String, Course> courses = new HashMap<>();

    public CourseManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        courses.clear();
        File file = new File(plugin.getDataFolder(), "courses.yml");
        if (!file.exists()) {
            plugin.saveResource("courses.yml", false);
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("courses");
        if (root == null) return;

        for (String id : root.getKeys(false)) {
            ConfigurationSection c = root.getConfigurationSection(id);
            if (c == null) continue;

            Mode mode = Mode.valueOf(c.getString("type", "PARKOUR").toUpperCase());
            String world = c.getString("world", "world");

            Location start = parseLocation(world, c.getString("start"));
            Location finish = parseLocation(world, c.getString("finish"));

            List<Location> checkpoints = new ArrayList<>();
            if (c.isList("checkpoints")) {
                for (String s : c.getStringList("checkpoints")) {
                    checkpoints.add(parseLocation(world, s));
                }
            }

            Integer attempts = c.contains("attempts") ? c.getInt("attempts") : null;
            // -------- SEASONS (optional) --------
            List<String> seasons = null;
            if (c.isList("seasons")) {
                seasons = c.getStringList("seasons");
            }

            // -------- PER-COURSE PARKOUR FAIL HEIGHT (optional) --------
            Integer parkourFailY = c.contains("failY") ? c.getInt("failY") : null;

            // -------- DROPPER FINISH Y (optional) --------
            Integer dropperFinishY = c.contains("finishY") ? c.getInt("finishY") : null;

            if (seasons == null) seasons = List.of();

            courses.put(id, new Course(
                    id,
                    mode,
                    world,
                    start,
                    checkpoints,
                    finish,
                    attempts,
                    seasons,
                    parkourFailY,
                    dropperFinishY
            ));

        }
    }

    public Course get(String id) {
        return courses.get(id);
    }

    public Course randomCourse(Mode mode, Random rng) {
        List<Course> pool = listCourses(mode);
        if (pool.isEmpty()) return null;
        return pool.get(rng.nextInt(pool.size()));
    }


    public java.util.List<Course> listCourses(Mode mode) {
        String active = plugin.getConfig().getString("seasons.active", "all");
        boolean allowUnseasoned = plugin.getConfig().getBoolean("seasons.allowUnseasoned", true);

        boolean all = (active == null) || active.isBlank() || active.equalsIgnoreCase("all");

        java.util.List<Course> out = new java.util.ArrayList<>();
        for (Course c : courses.values()) {
            if (c.mode() != mode) continue;

            // if active=all, allow everything
            if (all) {
                out.add(c);
                continue;
            }

            java.util.List<String> seasons = c.seasons();

            // no seasons defined on course
            if (seasons == null || seasons.isEmpty()) {
                if (allowUnseasoned) out.add(c);
                continue;
            }

            // match season tag (case-insensitive)
            for (String s : seasons) {
                if (s != null && s.equalsIgnoreCase(active)) {
                    out.add(c);
                    break;
                }
            }
        }
        return out;
    }



    private Location parseLocation(String worldName, String s) {
        var world = Bukkit.getWorld(worldName);
        if (world == null) {
            // world not loaded yet; still create a location with null world (we’ll fail gracefully later)
            return new Location(null, 0, 0, 0);
        }
        if (s == null) return new Location(world, 0.5, 80, 0.5);

        String[] parts = s.split(",");
        double x = Double.parseDouble(parts[0].trim());
        double y = Double.parseDouble(parts[1].trim());
        double z = Double.parseDouble(parts[2].trim());
        float yaw = parts.length >= 4 ? Float.parseFloat(parts[3].trim()) : 0f;
        float pitch = parts.length >= 5 ? Float.parseFloat(parts[4].trim()) : 0f;
        return new Location(world, x, y, z, yaw, pitch);
    }

    private String formatLoc(Location l) {
        // start supports yaw/pitch for nicer facing
        return String.format(
                "%.3f,%.3f,%.3f,%.1f,%.1f",
                l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch()
        );
    }

    private String formatBlockLoc(Location l) {
        // checkpoint/finish are block coords for pressure plates
        return l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ();
    }


    public void saveFromEditor(CourseEditorSession s) {
        File file = new File(plugin.getDataFolder(), "courses.yml");
        FileConfiguration yaml = YamlConfiguration.loadConfiguration(file);

        String base = "courses." + s.id;

        yaml.set(base + ".type", s.mode.name());
        yaml.set(base + ".world", s.start != null && s.start.getWorld() != null ? s.start.getWorld().getName() : "world");

        if (s.start != null) {
            yaml.set(base + ".start", formatLoc(s.start));
        }

        if (s.finish != null) {
            yaml.set(base + ".finish", formatBlockLoc(s.finish));
        }

        // Parkour checkpoints
        if (s.mode == Mode.PARKOUR) {
            List<String> cps = new ArrayList<>();
            for (Location l : s.checkpoints) {
                cps.add(formatBlockLoc(l));
            }
            yaml.set(base + ".checkpoints", cps);
            yaml.set(base + ".attempts", null); // make sure not left behind from old dropper

            yaml.set(base + ".failY", s.parkourFailY);
        }

        // Dropper attempts (optional)
        if (s.mode == Mode.DROPPER) {
            if (s.dropperAttempts != null) {
                yaml.set(base + ".attempts", s.dropperAttempts);
            } else {
                yaml.set(base + ".attempts", null);
            }
            yaml.set(base + ".finishY", s.dropperFinishY);
            yaml.set(base + ".checkpoints", null); // make sure not left behind from old parkour
            yaml.set(base + ".failY", null);
        }

        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save courses.yml");
            e.printStackTrace();
            return;
        }

        // Reload courses into memory so it's usable instantly
        load();
    }

}
