package com.example.vigil.listener;

import com.example.vigil.watch.VanishService;
import com.example.vigil.watch.WatchManager;
import com.example.vigil.watch.WatchManager.StopReason;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class WatchListener implements Listener {
    private final WatchManager watchManager;
    private final VanishService vanishService;

    public WatchListener(WatchManager watchManager, VanishService vanishService) {
        this.watchManager = watchManager;
        this.vanishService = vanishService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        vanishService.handleJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        vanishService.handleQuit(player);
        watchManager.stop(player.getUniqueId(), StopReason.QUIT);
        watchManager.stopByTarget(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        watchManager.handleGameModeChange(event.getPlayer(), event.getNewGameMode());
    }
}
