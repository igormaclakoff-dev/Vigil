package com.example.vigil.config;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

public final class Settings {
    private final boolean followEnabled;
    private final double followRadius;
    private final long followCheckIntervalTicks;
    private final long followCooldownTicks;
    private final boolean highlightEnabled;
    private final ChatColor highlightColor;
    private final boolean vanishEnabled;
    private final boolean returnToPreviousLocation;
    private final boolean stopOnGamemodeChange;
    private final boolean chatEnabled;
    private final long chatCooldownMillis;
    private final boolean chatIgnoreStaff;
    private final List<String> chatTriggers;

    private Settings(boolean followEnabled, double followRadius, long followCheckIntervalTicks,
                     long followCooldownTicks, boolean highlightEnabled, ChatColor highlightColor,
                     boolean vanishEnabled, boolean returnToPreviousLocation, boolean stopOnGamemodeChange,
                     boolean chatEnabled, long chatCooldownMillis, boolean chatIgnoreStaff,
                     List<String> chatTriggers) {
        this.followEnabled = followEnabled;
        this.followRadius = followRadius;
        this.followCheckIntervalTicks = followCheckIntervalTicks;
        this.followCooldownTicks = followCooldownTicks;
        this.highlightEnabled = highlightEnabled;
        this.highlightColor = highlightColor;
        this.vanishEnabled = vanishEnabled;
        this.returnToPreviousLocation = returnToPreviousLocation;
        this.stopOnGamemodeChange = stopOnGamemodeChange;
        this.chatEnabled = chatEnabled;
        this.chatCooldownMillis = chatCooldownMillis;
        this.chatIgnoreStaff = chatIgnoreStaff;
        this.chatTriggers = Collections.unmodifiableList(chatTriggers);
    }

    public static Settings load(FileConfiguration config, Logger logger) {
        boolean followEnabled = config.getBoolean("follow.enabled", true);
        double radius = config.getDouble("follow.radius", 40.0D);
        if (!(radius > 0.0D)) {
            logger.warning("follow.radius must be > 0, using 40");
            radius = 40.0D;
        }
        long interval = Math.max(1L, config.getLong("follow.check-interval-ticks", 5L));
        long cooldown = Math.max(0L, config.getLong("follow.cooldown-ticks", 20L));

        boolean highlightEnabled = config.getBoolean("highlight.enabled", true);
        ChatColor color = parseColor(config.getString("highlight.color", "red"), logger);

        boolean vanish = config.getBoolean("session.vanish", true);
        boolean returnTo = config.getBoolean("session.return-to-previous-location", true);
        boolean stopOnGm = config.getBoolean("session.stop-on-gamemode-change", true);

        boolean chatEnabled = config.getBoolean("chat.enabled", true);
        long chatCooldown = Math.max(0L, config.getLong("chat.cooldown-seconds", 30L)) * 1000L;
        boolean ignoreStaff = config.getBoolean("chat.ignore-staff", true);

        List<String> triggers = new ArrayList<>();
        for (String trigger : config.getStringList("chat.triggers")) {
            if (trigger != null && !trigger.isBlank()) {
                triggers.add(trigger.trim().toLowerCase(Locale.ROOT));
            }
        }

        return new Settings(followEnabled, radius, interval, cooldown, highlightEnabled, color,
                vanish, returnTo, stopOnGm, chatEnabled, chatCooldown, ignoreStaff, triggers);
    }

    private static ChatColor parseColor(String raw, Logger logger) {
        if (raw == null) {
            return ChatColor.RED;
        }
        String value = raw.trim();
        if (value.isEmpty() || value.equalsIgnoreCase("default") || value.equalsIgnoreCase("none")) {
            return null;
        }
        try {
            ChatColor color = ChatColor.valueOf(value.toUpperCase(Locale.ROOT).replace('-', '_'));
            if (color.isColor()) {
                return color;
            }
        } catch (IllegalArgumentException ignored) {
        }
        logger.warning("Unknown highlight.color '" + raw + "', using red");
        return ChatColor.RED;
    }

    public boolean followEnabled() {
        return followEnabled;
    }

    public double followRadius() {
        return followRadius;
    }

    public long followCheckIntervalTicks() {
        return followCheckIntervalTicks;
    }

    public long followCooldownTicks() {
        return followCooldownTicks;
    }

    public boolean highlightEnabled() {
        return highlightEnabled;
    }

    public ChatColor highlightColor() {
        return highlightColor;
    }

    public boolean vanishEnabled() {
        return vanishEnabled;
    }

    public boolean returnToPreviousLocation() {
        return returnToPreviousLocation;
    }

    public boolean stopOnGamemodeChange() {
        return stopOnGamemodeChange;
    }

    public boolean chatEnabled() {
        return chatEnabled;
    }

    public long chatCooldownMillis() {
        return chatCooldownMillis;
    }

    public boolean chatIgnoreStaff() {
        return chatIgnoreStaff;
    }

    public List<String> chatTriggers() {
        return chatTriggers;
    }
}
