package com.jack.dailyParkour;

import com.jack.dailyParkour.commands.DailyAdminCommand;
import com.jack.dailyParkour.commands.DailyCommand;
import com.jack.dailyParkour.commands.DailyDropperCommand;
import com.jack.dailyParkour.commands.DailyParkourCommand;
import com.jack.dailyParkour.core.*;
import com.jack.dailyParkour.db.DailyDao;
import com.jack.dailyParkour.db.Database;
import com.jack.dailyParkour.listeners.*;
import com.jack.dailyParkour.placeholders.ParkourExpansion;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

public class DailyParkourPlugin extends JavaPlugin {

    private Database database;
    private DailyDao dailyDao;

    private CourseManager courseManager;
    private DailyManager dailyManager;
    private SessionManager sessionManager;
    private com.jack.dailyParkour.core.BossBarManager bossBarManager;
    private com.jack.dailyParkour.holograms.FancyHoloLeaderboards holoBoards;
    private InventoryManager inventoryManager;

    private Location hubLocation;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResourceIfMissing("courses.yml");

        // Load courses
        courseManager = new CourseManager(this);
        courseManager.load();

        // Check if PAPI is installed
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new ParkourExpansion(this).register(); // 'this' is your DailyParkourPlugin instance
        }
        // DB
        database = new Database(this);
        try {
            database.init();
        } catch (Exception e) {
            getLogger().severe("Failed to initialize database. Disabling plugin.");
            e.printStackTrace();
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        dailyDao = new DailyDao(database);

        // Daily settings
        FileConfiguration cfg = getConfig();
        ZoneId zoneId = ZoneId.of(cfg.getString("reset.timezone", "Europe/London"));
        LocalTime resetTime = LocalTime.parse(cfg.getString("reset.time", "04:00"));
        dailyManager = new DailyManager(zoneId, resetTime, courseManager, dailyDao);

        // Session + Bossbar managers (MUST exist before listeners/commands)
        sessionManager = new SessionManager();
        inventoryManager = new InventoryManager(this);
        int defaultAttempts = getConfig().getInt("dropper.defaultAttempts", 5);
        boolean bbEnabled = getConfig().getBoolean("bossbar.enabled", true);
        int parkourFailY = getConfig().getInt("parkour.failY", 20);

        bossBarManager = new BossBarManager(this, bbEnabled, defaultAttempts);

        holoBoards = new com.jack.dailyParkour.holograms.FancyHoloLeaderboards(this);
        holoBoards.start();


        // Hub
        hubLocation = loadHub(cfg);

        // Commands
        getCommand("dailyparkour").setExecutor(new DailyParkourCommand(this, dailyManager, sessionManager, dailyDao));
        getCommand("dailydropper").setExecutor(new DailyDropperCommand(this, dailyManager, sessionManager, dailyDao));
        getCommand("daily").setExecutor(new DailyCommand(this, sessionManager, bossBarManager));
        getCommand("dailyadmin").setExecutor(new DailyAdminCommand(this));
        // Tab completion
        getCommand("daily").setTabCompleter(new com.jack.dailyParkour.commands.tab.DailyTabCompleter("dailyparkour.use"));
        getCommand("dailyparkour").setTabCompleter(new com.jack.dailyParkour.commands.tab.JoinTabCompleter("dailyparkour.use"));
        getCommand("dailydropper").setTabCompleter(new com.jack.dailyParkour.commands.tab.JoinTabCompleter("dailyparkour.use"));
        getCommand("dailyadmin").setTabCompleter(new com.jack.dailyParkour.commands.tab.DailyAdminTabCompleter("dailyparkour.admin"));


        // Listeners
        PlateListener plateListener = new PlateListener(this, sessionManager, dailyManager, dailyDao, bossBarManager);
        FailListener failListener = new FailListener(this, sessionManager, bossBarManager, parkourFailY, defaultAttempts);

        Bukkit.getPluginManager().registerEvents(new RestrictionListener(this, sessionManager), this);
        Bukkit.getPluginManager().registerEvents(plateListener, this);
        Bukkit.getPluginManager().registerEvents(failListener, this);
        Bukkit.getPluginManager().registerEvents(new SessionCleanupListener(this, sessionManager, bossBarManager), this);

// Dropper win/fail detection
        Bukkit.getPluginManager().registerEvents(new DropperLandingListener(sessionManager, plateListener, failListener), this);

// GUI + exit item
        Bukkit.getPluginManager().registerEvents(new com.jack.dailyParkour.gui.DailyMenuListener(this), this);
        Bukkit.getPluginManager().registerEvents(new DailyExitItemListener(this, sessionManager, inventoryManager), this);


        getLogger().info("Enabled. Current daily key = " + dailyManager.currentDateKey());
    }


    @Override
    public void onDisable() {
        // remove bossbars from all online players
        for (org.bukkit.entity.Player p : Bukkit.getOnlinePlayers()) {
            bossBarManager.remove(p);
        }
        if (holoBoards != null) holoBoards.stop();

    }

    public Location getHubLocation() {
        return hubLocation;
    }

    public com.jack.dailyParkour.core.BossBarManager getBossBarManager() {
        return bossBarManager;
    }

    public com.jack.dailyParkour.holograms.FancyHoloLeaderboards getHoloBoards() {
        return holoBoards;
    }

    public String msgPrefix() {
        return color(getConfig().getString("messages.prefix", "&8[&b&l★ Daily&8]&r "));
    }

    /** Fetch a message from config, apply color codes, and substitute {key} placeholders.
     *  Replacements are pairs: msg("key", "placeholder", value, ...) */
    public String msg(String key, Object... replacements) {
        return processText(getConfig().getString("messages." + key, "§c[Missing: " + key + "]"), replacements);
    }

    /** Fetch a string list from config with color codes applied — used for multi-line messages. */
    public java.util.List<String> msgList(String key) {
        return getConfig().getStringList("messages." + key)
                .stream().map(this::color)
                .collect(java.util.stream.Collectors.toList());
    }

    /** Send a configurable title screen. Key maps to a titles.* entry in config.yml. */
    public void sendTitle(Player p, String key, Object... replacements) {
        String base     = "titles." + key;
        String title    = processText(getConfig().getString(base + ".title",    ""), replacements);
        String subtitle = processText(getConfig().getString(base + ".subtitle", ""), replacements);
        int fadeIn  = getConfig().getInt(base + ".fade-in",  10);
        int stay    = getConfig().getInt(base + ".stay",     40);
        int fadeOut = getConfig().getInt(base + ".fade-out", 10);
        p.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
    }

    private String processText(String raw, Object[] replacements) {
        String result = color(raw);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            result = result.replace("{" + replacements[i] + "}", String.valueOf(replacements[i + 1]));
        }
        return result;
    }

    public String color(String s) {
        return s == null ? "" : s.replace("&", "§");
    }

    public DailyDao getDailyDao() {
        return dailyDao;
    }

    public void saveConfigSafely() {
        saveConfig();
        reloadConfig();
    }


    public InventoryManager getInventoryManager() {
        return inventoryManager;
    }



    public DailyManager getDailyManager() {
        return dailyManager;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }


    public CourseManager getCourseManager() {
        return courseManager;
    }

    public void rewardPlayer(Player p, Mode mode) {
        String path = "rewards." + mode.name().toLowerCase();
        List<String> cmds = getConfig().getStringList(path);

        if (cmds == null || cmds.isEmpty()) return;

        for (String cmd : cmds) {
            String parsed = cmd.replace("%player%", p.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }
    }


    private Location loadHub(FileConfiguration cfg) {
        if (!cfg.getBoolean("hub.enabled", true)) return null;
        var w = Bukkit.getWorld(cfg.getString("hub.world", "world"));
        if (w == null) return null;

        return new Location(
                w,
                cfg.getDouble("hub.x", 0.5),
                cfg.getDouble("hub.y", 80),
                cfg.getDouble("hub.z", 0.5),
                (float) cfg.getDouble("hub.yaw", 0),
                (float) cfg.getDouble("hub.pitch", 0)
        );
    }

    private void saveResourceIfMissing(String name) {
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        File f = new File(getDataFolder(), name);
        if (!f.exists()) saveResource(name, false);
    }
}
