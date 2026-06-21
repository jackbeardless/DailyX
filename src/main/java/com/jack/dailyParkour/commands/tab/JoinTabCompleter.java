package com.jack.dailyParkour.commands.tab;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;

public class JoinTabCompleter implements TabCompleter {

    private final String usePerm;

    public JoinTabCompleter(String usePerm) {
        this.usePerm = usePerm;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        if (usePerm != null && !usePerm.isBlank() && !sender.hasPermission(usePerm)) {
            return List.of();
        }

        if (args.length == 1) {
            String t = args[0] == null ? "" : args[0].toLowerCase();
            return "join".startsWith(t) ? List.of("join") : List.of();
        }

        return List.of();
    }
}
