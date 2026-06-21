package com.jack.dailyParkour.commands.tab;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

public class DailyAdminTabCompleter implements TabCompleter {

    private final String adminPerm;

    public DailyAdminTabCompleter(String adminPerm) {
        this.adminPerm = adminPerm;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        // Critical: if they don't have admin permission, return EMPTY (they see nothing)
        if (adminPerm != null && !adminPerm.isBlank() && !sender.hasPermission(adminPerm)) {
            return List.of();
        }

        if (args.length == 1) {
            return startsWith(args[0], List.of(
                    "reload",
                    "create",
                    "setstart",
                    "addcheckpoint",
                    "setfinish",
                    "save",
                    "cancel",
                    "setattempts",
                    "setholopos"
            ));
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("clear")) {
            String t = args[1].toLowerCase();
            java.util.List<String> out = new java.util.ArrayList<>();
            for (org.bukkit.entity.Player pl : org.bukkit.Bukkit.getOnlinePlayers()) {
                if (pl.getName().toLowerCase().startsWith(t)) out.add(pl.getName());
            }
            return out;
        }


        if (args.length == 2 && args[0].equalsIgnoreCase("setholopos")) {
            return startsWith(args[1], List.of("parkour", "dropper"));
        }

        return List.of();
    }

    private List<String> startsWith(String token, List<String> opts) {
        String t = token == null ? "" : token.toLowerCase();
        List<String> out = new ArrayList<>();
        for (String o : opts) {
            if (o.startsWith(t)) out.add(o);
        }
        return out;
    }
}
