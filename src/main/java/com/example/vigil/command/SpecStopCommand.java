package com.example.vigil.command;

import com.example.vigil.VigilPlugin;
import com.example.vigil.config.Sounds;
import com.example.vigil.watch.WatchManager;
import com.example.vigil.watch.WatchManager.StopReason;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SpecStopCommand implements CommandExecutor {
    private static final String PERMISSION = "vigil.spec";

    private final VigilPlugin plugin;
    private final WatchManager watchManager;

    public SpecStopCommand(VigilPlugin plugin, WatchManager watchManager) {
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
        if (!watchManager.isWatching(viewer.getUniqueId())) {
            plugin.messages().send(viewer, "no-watch");
            plugin.sounds().play(viewer, Sounds.Kind.ERROR);
            return true;
        }
        watchManager.stop(viewer.getUniqueId(), StopReason.MANUAL);
        return true;
    }
}
