package com.example.vigil.watch;

import com.example.vigil.VigilPlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.logging.Level;

public final class GlowService {
    private static final String TEAM_NAME = "vigil_glow";
    private static final byte GLOWING_FLAG = 0x40;

    private final VigilPlugin plugin;
    private final PacketGlow packetGlow;
    private boolean failureLogged;

    public GlowService(VigilPlugin plugin) {
        this.plugin = plugin;
        PacketGlow resolved = null;
        try {
            resolved = new PacketGlow();
        } catch (Throwable error) {
            plugin.getLogger().warning("Per-viewer glow packets are unavailable on this server (" + error
                    + "); highlight is disabled");
        }
        this.packetGlow = resolved;
    }

    public boolean isPacketGlowAvailable() {
        return packetGlow != null;
    }

    public void apply(Player viewer, Player target, WatchSession session) {
        if (!plugin.settings().highlightEnabled()) {
            return;
        }
        applyTeamColor(viewer, target, session);
        sendGlow(viewer, target, true);
    }

    public void refresh(Player viewer, Player target, WatchSession session) {
        if (!plugin.settings().highlightEnabled() || packetGlow == null) {
            return;
        }
        sendGlow(viewer, target, true);
    }

    public void clear(Player viewer, Player target, WatchSession session) {
        if (viewer != null && viewer.isOnline() && target != null && target.isOnline()) {
            sendGlow(viewer, target, false);
        }
        restoreScoreboard(viewer, session);
    }

    private void sendGlow(Player viewer, Player target, boolean glowing) {
        if (packetGlow == null) {
            return;
        }
        try {
            packetGlow.send(viewer, target, glowing);
        } catch (Throwable error) {
            if (!failureLogged) {
                failureLogged = true;
                plugin.getLogger().log(Level.WARNING, "Failed to send glow packet", error);
            }
        }
    }

    private void applyTeamColor(Player viewer, Player target, WatchSession session) {
        ChatColor color = plugin.settings().highlightColor();
        if (color == null) {
            return;
        }
        Scoreboard board = session.isScoreboardReplaced() ? session.activeScoreboard() : null;
        if (board == null) {
            board = Bukkit.getScoreboardManager().getNewScoreboard();
            session.setPreviousScoreboard(viewer.getScoreboard());
            session.setActiveScoreboard(board);
            session.setScoreboardReplaced(true);
            viewer.setScoreboard(board);
        }
        Team team = board.getTeam(TEAM_NAME);
        if (team == null) {
            team = board.registerNewTeam(TEAM_NAME);
        }
        team.setColor(color);
        String entry = target.getName();
        String previousEntry = session.teamEntry();
        if (previousEntry != null && !previousEntry.equals(entry)) {
            team.removeEntry(previousEntry);
        }
        team.addEntry(entry);
        session.setTeamEntry(entry);
    }

    private void restoreScoreboard(Player viewer, WatchSession session) {
        if (viewer != null && viewer.isOnline() && session.isScoreboardReplaced()) {
            Scoreboard previous = session.previousScoreboard();
            viewer.setScoreboard(previous != null ? previous : Bukkit.getScoreboardManager().getMainScoreboard());
        }
        session.setScoreboardReplaced(false);
        session.setPreviousScoreboard(null);
        session.setActiveScoreboard(null);
        session.setTeamEntry(null);
    }

    private static final class PacketGlow {
        private final Method getHandle;
        private final Field connectionField;
        private final Method sendMethod;
        private final Constructor<?> packetConstructor;
        private final Method getEntityData;
        private final Object sharedFlagsAccessor;
        private final Method entityDataGet;
        private final Method dataValueCreate;

        PacketGlow() throws ReflectiveOperationException {
            Class<?> craftPlayer = Class.forName("org.bukkit.craftbukkit.entity.CraftPlayer");
            Class<?> serverPlayer = Class.forName("net.minecraft.server.level.ServerPlayer");
            Class<?> entityClass = Class.forName("net.minecraft.world.entity.Entity");
            Class<?> accessorClass = Class.forName("net.minecraft.network.syncher.EntityDataAccessor");
            Class<?> synchedDataClass = Class.forName("net.minecraft.network.syncher.SynchedEntityData");
            Class<?> dataValueClass = Class.forName("net.minecraft.network.syncher.SynchedEntityData$DataValue");
            Class<?> packetClass = Class.forName("net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket");
            Class<?> packetInterface = Class.forName("net.minecraft.network.protocol.Packet");

            this.getHandle = craftPlayer.getMethod("getHandle");
            this.connectionField = serverPlayer.getField("connection");
            this.sendMethod = connectionField.getType().getMethod("send", packetInterface);
            this.packetConstructor = packetClass.getConstructor(int.class, List.class);
            this.getEntityData = entityClass.getMethod("getEntityData");
            Field flagsField = entityClass.getDeclaredField("DATA_SHARED_FLAGS_ID");
            flagsField.setAccessible(true);
            this.sharedFlagsAccessor = flagsField.get(null);
            this.entityDataGet = synchedDataClass.getMethod("get", accessorClass);
            this.dataValueCreate = dataValueClass.getMethod("create", accessorClass, Object.class);
        }

        void send(Player viewer, Player target, boolean glowing) throws Exception {
            Object viewerHandle = getHandle.invoke(viewer);
            Object targetHandle = getHandle.invoke(target);
            Object connection = connectionField.get(viewerHandle);
            if (connection == null) {
                return;
            }
            Object entityData = getEntityData.invoke(targetHandle);
            byte flags = (Byte) entityDataGet.invoke(entityData, sharedFlagsAccessor);
            byte updated = glowing ? (byte) (flags | GLOWING_FLAG) : (byte) (flags & ~GLOWING_FLAG);
            Object dataValue = dataValueCreate.invoke(null, sharedFlagsAccessor, updated);
            Object packet = packetConstructor.newInstance(target.getEntityId(), List.of(dataValue));
            sendMethod.invoke(connection, packet);
        }
    }
}
