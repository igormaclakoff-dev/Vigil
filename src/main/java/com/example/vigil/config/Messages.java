package com.example.vigil.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Messages {
    private static final Pattern LEGACY_HEX = Pattern.compile("(?i)&#([0-9a-f]{6})");

    private final MiniMessage mini = MiniMessage.miniMessage();
    private final Map<String, String> raw = new HashMap<>();

    public void load(FileConfiguration config, Logger logger) {
        raw.clear();
        ConfigurationSection section = config.getConfigurationSection("messages");
        if (section == null) {
            logger.warning("Section 'messages' is missing in config.yml");
            return;
        }
        for (String key : section.getKeys(false)) {
            String value = config.getString("messages." + key);
            if (value != null) {
                raw.put(key, normalizeHex(value));
            }
        }
    }

    private static String normalizeHex(String text) {
        Matcher matcher = LEGACY_HEX.matcher(text);
        StringBuilder out = new StringBuilder(text.length() + 16);
        while (matcher.find()) {
            matcher.appendReplacement(out, "<#" + matcher.group(1) + ">");
        }
        matcher.appendTail(out);
        return out.toString();
    }

    public String raw(String key) {
        return raw.getOrDefault(key, "<#f87171>missing message: " + key);
    }

    public Component parse(String template, String... placeholders) {
        String text = template;
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace("<" + placeholders[i] + ">", placeholders[i + 1]);
        }
        return mini.deserialize(text);
    }

    public Component component(String key, String... placeholders) {
        return parse(raw(key), placeholders);
    }

    public Component prefixed(String key, String... placeholders) {
        return parse(raw("prefix") + raw(key), placeholders);
    }

    public void send(CommandSender recipient, String key, String... placeholders) {
        recipient.sendMessage(prefixed(key, placeholders));
    }
}
