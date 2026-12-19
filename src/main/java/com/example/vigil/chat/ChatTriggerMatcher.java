package com.example.vigil.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatTriggerMatcher {
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}_]+");
    private static final Pattern NOISE = Pattern.compile("[^\\p{L}\\p{N} ]+");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private ChatTriggerMatcher() {
    }

    public static boolean matches(String message, List<String> triggers) {
        if (message == null || message.isEmpty() || triggers.isEmpty()) {
            return false;
        }
        String lower = message.toLowerCase(Locale.ROOT);
        List<String> words = words(lower);
        String normalized = " " + SPACES.matcher(NOISE.matcher(lower).replaceAll(" ")).replaceAll(" ").trim() + " ";
        for (String rawTrigger : triggers) {
            String trigger = SPACES.matcher(rawTrigger.trim().toLowerCase(Locale.ROOT)).replaceAll(" ");
            if (trigger.isEmpty()) {
                continue;
            }
            if (trigger.indexOf(' ') >= 0) {
                if (normalized.contains(" " + trigger + " ")) {
                    return true;
                }
            } else if (trigger.endsWith("*")) {
                String prefix = trigger.substring(0, trigger.length() - 1);
                if (prefix.isEmpty()) {
                    continue;
                }
                for (String word : words) {
                    if (word.startsWith(prefix)) {
                        return true;
                    }
                }
            } else {
                for (String word : words) {
                    if (word.equals(trigger)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static List<String> words(String lower) {
        List<String> result = new ArrayList<>();
        Matcher matcher = WORD.matcher(lower);
        while (matcher.find()) {
            result.add(matcher.group());
        }
        return result;
    }
}
