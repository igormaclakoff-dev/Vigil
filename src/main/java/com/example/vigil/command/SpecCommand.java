package com.example.vigil.command;

import com.example.vigil.VigilPlugin;
import com.example.vigil.config.Sounds;
import com.example.vigil.watch.WatchManager;
import com.example.vigil.watch.WatchManager.StopReason;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SpecCommand implements TabExecutor {
    private static final String PERMISSION = "vigil.spec";
    private static final String BYPASS_PERMISSION = "vigil.bypass";
    private static final String EXEMPT_PERMISSION = "vigil.exempt";

    private final VigilPlugin plugin;
    private final WatchManager watchManager;

    public SpecCommand(VigilPlugin plugin, WatchManager watchManager) {
        this.plugin = plugin;
        this.watchManager = watchManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player viewer)) {
            plugin.messages().send(sender, "player-only");
            return true;
        }
        if (!viewer.hasPermission(PERMISSION)) {
            plugin.messages().send(viewer, "no-permission");
            plugin.sounds().play(viewer, Sounds.Kind.ERROR);
            return true;
        }
        if (args.length == 0) {
            plugin.messages().send(viewer, "usage-spec");
            plugin.sounds().play(viewer, Sounds.Kind.CLICK);
            return true;
        }
        String first = args[0];
        switch (first.toLowerCase(Locale.ROOT)) {
            case "stop", "стоп" -> {
                if (!watchManager.isWatching(viewer.getUniqueId())) {
                    plugin.messages().send(viewer, "no-watch");
                    plugin.sounds().play(viewer, Sounds.Kind.ERROR);
                } else {
                    watchManager.stop(viewer.getUniqueId(), StopReason.MANUAL);
                }
            }
            case "follow", "следование" -> watchManager.toggleFollow(viewer);
            case "help", "помощь", "?" -> {
                plugin.messages().send(viewer, "usage-spec");
                plugin.sounds().play(viewer, Sounds.Kind.CLICK);
            }
            default -> {
                Player target = findPlayer(first);
                if (target == null) {
                    plugin.messages().send(viewer, "target-not-found", "target", first);
                    plugin.sounds().play(viewer, Sounds.Kind.ERROR);
                } else {
                    watchManager.start(viewer, target);
                }
            }
        }
        return true;
    }

    private static Player findPlayer(String name) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getName().equalsIgnoreCase(name)) {
                return online;
            }
        }
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player viewer) || !viewer.hasPermission(PERMISSION)) {
            return List.of();
        }
        if (args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> candidates = new ArrayList<>();
        candidates.add("follow");
        candidates.add("stop");
        boolean bypass = viewer.hasPermission(BYPASS_PERMISSION);
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(viewer)) {
                continue;
            }
            if (!bypass && online.hasPermission(EXEMPT_PERMISSION)) {
                continue;
            }
            candidates.add(online.getName());
        }
        List<String> result = new ArrayList<>();
        for (String candidate : candidates) {
            if (candidate.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                result.add(candidate);
            }
        }
        return result;
    }
}
