package com.example.vigil.watch;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class WatchSession {
    private final UUID spectatorId;
    private final GameMode previousGameMode;
    private final Location previousLocation;
    private final Set<UUID> hiddenFrom = new HashSet<>();
    private UUID targetId;
    private String targetName;
    private boolean followEnabled;
    private long lastFollowTeleport;
    private Scoreboard previousScoreboard;
    private Scoreboard activeScoreboard;
    private boolean scoreboardReplaced;
    private String teamEntry;

    public WatchSession(UUID spectatorId, UUID targetId, String targetName, GameMode previousGameMode,
                        Location previousLocation, boolean followEnabled) {
        this.spectatorId = spectatorId;
        this.targetId = targetId;
        this.targetName = targetName;
        this.previousGameMode = previousGameMode;
        this.previousLocation = previousLocation;
        this.followEnabled = followEnabled;
    }

    public UUID spectatorId() {
        return spectatorId;
    }

    public UUID targetId() {
        return targetId;
    }

    public void setTargetId(UUID targetId) {
        this.targetId = targetId;
    }

    public String targetName() {
        return targetName;
    }

    public void setTargetName(String targetName) {
        this.targetName = targetName;
    }

    public GameMode previousGameMode() {
        return previousGameMode;
    }

    public Location previousLocation() {
        return previousLocation;
    }

    public boolean isFollowEnabled() {
        return followEnabled;
    }

    public void setFollowEnabled(boolean followEnabled) {
        this.followEnabled = followEnabled;
    }

    public long lastFollowTeleport() {
        return lastFollowTeleport;
    }

    public void setLastFollowTeleport(long lastFollowTeleport) {
        this.lastFollowTeleport = lastFollowTeleport;
    }

    public Set<UUID> hiddenFrom() {
        return hiddenFrom;
    }

    public Scoreboard previousScoreboard() {
        return previousScoreboard;
    }

    public void setPreviousScoreboard(Scoreboard previousScoreboard) {
        this.previousScoreboard = previousScoreboard;
    }

    public Scoreboard activeScoreboard() {
        return activeScoreboard;
    }

    public void setActiveScoreboard(Scoreboard activeScoreboard) {
        this.activeScoreboard = activeScoreboard;
    }

    public boolean isScoreboardReplaced() {
        return scoreboardReplaced;
    }

    public void setScoreboardReplaced(boolean scoreboardReplaced) {
        this.scoreboardReplaced = scoreboardReplaced;
    }

    public String teamEntry() {
        return teamEntry;
    }

    public void setTeamEntry(String teamEntry) {
        this.teamEntry = teamEntry;
    }
}
