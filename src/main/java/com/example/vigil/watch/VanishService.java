package com.example.vigil.watch;

import com.example.vigil.VigilPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public final class VanishService {
    public static final String SEE_VANISHED_PERMISSION = "vigil.seevanished";

    private final VigilPlugin plugin;

    public VanishService(VigilPlugin plugin) {
        this.plugin = plugin;
    }

    public void vanish(Player watcher, WatchSession session) {
        if (!plugin.settings().vanishEnabled()) {
            return;
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(watcher)) {
                continue;
            }
            hideFrom(viewer, watcher, session);
        }
    }

    public void unvanish(Player watcher, WatchSession session) {
        for (UUID viewerId : session.hiddenFrom()) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer == null || !viewer.isOnline()) {
                continue;
            }
            viewer.showPlayer(plugin, watcher);
            viewer.listPlayer(watcher);
        }
        session.hiddenFrom().clear();
    }

    public void handleJoin(Player joiner) {
        if (!plugin.settings().vanishEnabled()) {
            return;
        }
        if (joiner.hasPermission(SEE_VANISHED_PERMISSION)) {
            return;
        }
        for (WatchSession session : plugin.watchManager().sessions()) {
            Player watcher = Bukkit.getPlayer(session.spectatorId());
            if (watcher == null || !watcher.isOnline()) {
                continue;
            }
            hideFrom(joiner, watcher, session);
        }
    }

    public void handleQuit(Player quitter) {
        for (WatchSession session : plugin.watchManager().sessions()) {
            session.hiddenFrom().remove(quitter.getUniqueId());
        }
    }

    private void hideFrom(Player viewer, Player watcher, WatchSession session) {
        if (viewer.hasPermission(SEE_VANISHED_PERMISSION)) {
            return;
        }
        if (!session.hiddenFrom().add(viewer.getUniqueId())) {
            return;
        }
        viewer.hidePlayer(plugin, watcher);
        viewer.unlistPlayer(watcher);
    }
}
