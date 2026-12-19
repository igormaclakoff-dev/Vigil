package com.example.vigil.config;

import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

public final class Sounds {
    public enum Kind {
        SUCCESS,
        CLICK,
        ERROR,
        WARNING,
        NOTIFY
    }

    public record Entry(Sound sound, float volume, float pitch) {
    }

    private final boolean enabled;
    private final Map<Kind, Entry> entries;

    private Sounds(boolean enabled, Map<Kind, Entry> entries) {
        this.enabled = enabled;
        this.entries = entries;
    }

    public static Sounds load(FileConfiguration config, Logger logger) {
        boolean enabled = config.getBoolean("sounds.enabled", true);
        Map<Kind, Entry> entries = new EnumMap<>(Kind.class);
        for (Kind kind : Kind.values()) {
            String path = "sounds." + kind.name().toLowerCase(Locale.ROOT);
            Entry fallback = defaults(kind);
            Sound sound = parseSound(config.getString(path + ".sound", fallback.sound().name()),
                    fallback.sound(), logger);
            float volume = (float) config.getDouble(path + ".volume", fallback.volume());
            float pitch = (float) config.getDouble(path + ".pitch", fallback.pitch());
            entries.put(kind, new Entry(sound, volume, pitch));
        }
        return new Sounds(enabled, entries);
    }

    private static Entry defaults(Kind kind) {
        return switch (kind) {
            case SUCCESS -> new Entry(Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7F, 1.5F);
            case CLICK -> new Entry(Sound.UI_BUTTON_CLICK, 0.6F, 1.0F);
            case ERROR -> new Entry(Sound.ENTITY_VILLAGER_NO, 0.6F, 0.8F);
            case WARNING -> new Entry(Sound.BLOCK_NOTE_BLOCK_PLING, 0.6F, 1.2F);
            case NOTIFY -> new Entry(Sound.UI_BUTTON_CLICK, 0.6F, 1.2F);
        };
    }

    private static Sound parseSound(String name, Sound fallback, Logger logger) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        try {
            return Sound.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) {
            logger.warning("Unknown sound '" + name + "', using " + fallback.name());
            return fallback;
        }
    }

    public void play(Player player, Kind kind) {
        if (!enabled || player == null || !player.isOnline()) {
            return;
        }
        Entry entry = entries.get(kind);
        if (entry == null) {
            return;
        }
        player.playSound(player.getLocation(), entry.sound(), entry.volume(), entry.pitch());
    }
}
