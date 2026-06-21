package com.jack.dailyParkour.commands.tab;

import com.jack.dailyParkour.core.Mode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

public class DailyTabCompleter implements TabCompleter {

    private final String usePerm;

    public DailyTabCompleter(String usePerm) {
        this.usePerm = usePerm;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        // Hide everything if they can't even use the plugin
        if (usePerm != null && !usePerm.isBlank() && !sender.hasPermission(usePerm)) {
            return List.of();
        }

        if (args.length == 1) {
            return startsWith(args[0], List.of("leave", "top"));
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("top")) {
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
