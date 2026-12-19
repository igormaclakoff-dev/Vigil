package com.example.vigil.watch;

import com.example.vigil.VigilPlugin;
import com.example.vigil.config.Messages;
import com.example.vigil.config.Settings;
import com.example.vigil.config.Sounds;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class WatchManager {
    public enum StopReason {
        MANUAL,
        TARGET_LEFT,
        GAMEMODE_CHANGED,
        QUIT,
        DISABLE
    }

    private static final String EXEMPT_PERMISSION = "vigil.exempt";
    private static final String BYPASS_PERMISSION = "vigil.bypass";

    private final VigilPlugin plugin;
    private final GlowService glow;
    private final VanishService vanish;
    private final Map<UUID, WatchSession> sessions = new HashMap<>();
    private final Set<UUID> selfTransition = new HashSet<>();

    public WatchManager(VigilPlugin plugin, GlowService glow, VanishService vanish) {
        this.plugin = plugin;
        this.glow = glow;
        this.vanish = vanish;
    }

    public static String formatRadius(double radius) {
        if (radius == Math.rint(radius)) {
            return Long.toString((long) radius);
        }
        return String.format(Locale.ROOT, "%.1f", radius);
    }

    public Collection<WatchSession> sessions() {
        return new ArrayList<>(sessions.values());
    }

    public WatchSession session(UUID spectatorId) {
        return sessions.get(spectatorId);
    }

    public boolean isWatching(UUID spectatorId) {
        return sessions.containsKey(spectatorId);
    }

    public boolean start(Player spectator, Player target) {
        Messages messages = plugin.messages();
        if (spectator.getUniqueId().equals(target.getUniqueId())) {
            messages.send(spectator, "cannot-watch-self");
            plugin.sounds().play(spectator, Sounds.Kind.ERROR);
            return false;
        }
        if (target.hasPermission(EXEMPT_PERMISSION) && !spectator.hasPermission(BYPASS_PERMISSION)) {
            messages.send(spectator, "target-exempt");
            plugin.sounds().play(spectator, Sounds.Kind.ERROR);
            return false;
        }
        WatchSession existing = sessions.get(spectator.getUniqueId());
        if (existing != null) {
            switchTarget(spectator, existing, target);
            return true;
        }

        Settings settings = plugin.settings();
        WatchSession session = new WatchSession(spectator.getUniqueId(), target.getUniqueId(), target.getName(),
                spectator.getGameMode(), spectator.getLocation().clone(), settings.followEnabled());
        sessions.put(spectator.getUniqueId(), session);

        vanish.vanish(spectator, session);
        if (spectator.getGameMode() != GameMode.SPECTATOR) {
            selfTransition.add(spectator.getUniqueId());
            try {
                spectator.setGameMode(GameMode.SPECTATOR);
            } finally {
                selfTransition.remove(spectator.getUniqueId());
            }
        }
        glow.apply(spectator, target, session);
        teleportToTarget(spectator, target);
        messages.send(spectator, "watching-start", "target", target.getName(), "follow_state", followState(session));
        plugin.sounds().play(spectator, Sounds.Kind.SUCCESS);
        return true;
    }

    private void switchTarget(Player spectator, WatchSession session, Player target) {
        Player oldTarget = Bukkit.getPlayer(session.targetId());
        glow.clear(spectator, oldTarget, session);
        session.setTargetId(target.getUniqueId());
        session.setTargetName(target.getName());
        session.setLastFollowTeleport(0L);
        glow.apply(spectator, target, session);
        teleportToTarget(spectator, target);
        plugin.messages().send(spectator, "watching-switch", "target", target.getName());
        plugin.sounds().play(spectator, Sounds.Kind.SUCCESS);
    }

    private void teleportToTarget(Player spectator, Player target) {
        Location destination = target.getLocation().clone();
        spectator.teleportAsync(destination).thenRun(() -> {
            if (!plugin.isEnabled()) {
                return;
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!spectator.isOnline()) {
                    return;
                }
                WatchSession current = sessions.get(spectator.getUniqueId());
                if (current == null) {
                    return;
                }
                Player currentTarget = Bukkit.getPlayer(current.targetId());
                if (currentTarget == null || !currentTarget.isOnline()) {
                    return;
                }
                glow.refresh(spectator, currentTarget, current);
            });
        });
    }

    public void toggleFollow(Player spectator) {
        WatchSession session = sessions.get(spectator.getUniqueId());
        if (session == null) {
            plugin.messages().send(spectator, "no-watch");
            plugin.sounds().play(spectator, Sounds.Kind.ERROR);
            return;
        }
        session.setFollowEnabled(!session.isFollowEnabled());
        session.setLastFollowTeleport(0L);
        if (session.isFollowEnabled()) {
            plugin.messages().send(spectator, "follow-on", "radius", formatRadius(plugin.settings().followRadius()));
            plugin.sounds().play(spectator, Sounds.Kind.SUCCESS);
        } else {
            plugin.messages().send(spectator, "follow-off");
            plugin.sounds().play(spectator, Sounds.Kind.CLICK);
        }
    }

    public void stop(UUID spectatorId, StopReason reason) {
        WatchSession session = sessions.remove(spectatorId);
        if (session == null) {
            return;
        }
        Player spectator = Bukkit.getPlayer(spectatorId);
        Player target = Bukkit.getPlayer(session.targetId());
        boolean online = spectator != null && spectator.isOnline();

        if (online) {
            if (reason != StopReason.QUIT) {
                glow.clear(spectator, target, session);
            }
            vanish.unvanish(spectator, session);

            boolean restoreMode = reason != StopReason.GAMEMODE_CHANGED;
            if (restoreMode && spectator.getGameMode() == GameMode.SPECTATOR && session.previousGameMode() != null) {
                selfTransition.add(spectatorId);
                try {
                    spectator.setGameMode(session.previousGameMode());
                } finally {
                    selfTransition.remove(spectatorId);
                }
            }
            if ((reason == StopReason.MANUAL || reason == StopReason.TARGET_LEFT)
                    && plugin.settings().returnToPreviousLocation() && session.previousLocation() != null) {
                spectator.teleportAsync(session.previousLocation());
            }
            switch (reason) {
                case MANUAL -> {
                    plugin.messages().send(spectator, "watching-stop");
                    plugin.sounds().play(spectator, Sounds.Kind.CLICK);
                }
                case TARGET_LEFT -> {
                    plugin.messages().send(spectator, "target-left", "target", session.targetName());
                    plugin.sounds().play(spectator, Sounds.Kind.WARNING);
                }
                case GAMEMODE_CHANGED -> {
                    plugin.messages().send(spectator, "gamemode-changed");
                    plugin.sounds().play(spectator, Sounds.Kind.WARNING);
                }
                default -> {
                }
            }
        }
    }

    public void stopByTarget(UUID targetId) {
        for (WatchSession session : new ArrayList<>(sessions.values())) {
            if (session.targetId().equals(targetId)) {
                stop(session.spectatorId(), StopReason.TARGET_LEFT);
            }
        }
    }

    public void stopAll() {
        for (UUID spectatorId : new ArrayList<>(sessions.keySet())) {
            stop(spectatorId, StopReason.DISABLE);
        }
    }

    public void handleGameModeChange(Player player, GameMode newMode) {
        if (selfTransition.contains(player.getUniqueId())) {
            return;
        }
        if (!sessions.containsKey(player.getUniqueId())) {
            return;
        }
        if (newMode == GameMode.SPECTATOR || !plugin.settings().stopOnGamemodeChange()) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> stop(player.getUniqueId(), StopReason.GAMEMODE_CHANGED));
    }

    public void tick() {
        if (sessions.isEmpty()) {
            return;
        }
        Settings settings = plugin.settings();
        double radius = settings.followRadius();
        double radiusSquared = radius * radius;
        long now = System.currentTimeMillis();

        for (WatchSession session : new ArrayList<>(sessions.values())) {
            Player spectator = Bukkit.getPlayer(session.spectatorId());
            if (spectator == null || !spectator.isOnline()) {
                sessions.remove(session.spectatorId());
                continue;
            }
            Player target = Bukkit.getPlayer(session.targetId());
            if (target == null || !target.isOnline()) {
                stop(session.spectatorId(), StopReason.TARGET_LEFT);
                continue;
            }
            if (settings.highlightEnabled()) {
                glow.refresh(spectator, target, session);
            }
            if (!session.isFollowEnabled() || !settings.followEnabled()) {
                continue;
            }
            if (spectator.getGameMode() != GameMode.SPECTATOR) {
                continue;
            }
            boolean sameWorld = spectator.getWorld().equals(target.getWorld());
            if (sameWorld && spectator.getLocation().distanceSquared(target.getLocation()) <= radiusSquared) {
                continue;
            }
            if (now - session.lastFollowTeleport() < settings.followCooldownTicks() * 50L) {
                continue;
            }
            session.setLastFollowTeleport(now);
            spectator.teleportAsync(target.getLocation());
            spectator.sendActionBar(plugin.messages().component("follow-teleported", "target", target.getName()));
        }
    }

    private String followState(WatchSession session) {
        return plugin.messages().raw(session.isFollowEnabled() ? "state-on" : "state-off");
    }
}
