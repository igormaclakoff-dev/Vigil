package com.example.vigil.command;

import com.example.vigil.VigilPlugin;
import com.example.vigil.config.Sounds;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class VigilCommand implements TabExecutor {
    private static final String PERMISSION = "vigil.reload";

    private final VigilPlugin plugin;

    public VigilCommand(VigilPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission(PERMISSION)) {
                plugin.messages().send(sender, "no-permission");
                if (sender instanceof Player viewer) {
                    plugin.sounds().play(viewer, Sounds.Kind.ERROR);
                }
                return true;
            }
            plugin.reloadAll();
            plugin.messages().send(sender, "reloaded");
            if (sender instanceof Player viewer) {
                plugin.sounds().play(viewer, Sounds.Kind.SUCCESS);
            }
            return true;
        }
        plugin.messages().send(sender, "usage-vigil");
        if (sender instanceof Player viewer) {
            plugin.sounds().play(viewer, Sounds.Kind.CLICK);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !sender.hasPermission(PERMISSION)) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        if ("reload".startsWith(prefix)) {
            result.add("reload");
        }
        return result;
    }
}
