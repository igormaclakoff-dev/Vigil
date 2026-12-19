package com.example.vigil.chat;

import com.example.vigil.VigilPlugin;
import com.example.vigil.config.Settings;
import com.example.vigil.config.Sounds;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatRequestListener implements Listener {
    private static final String NOTIFY_PERMISSION = "vigil.notify";
    private static final String STAFF_PERMISSION = "vigil.spec";
    private static final String REQUEST_PERMISSION = "vigil.request";

    private final VigilPlugin plugin;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public ChatRequestListener(VigilPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        Settings settings = plugin.settings();
        if (!settings.chatEnabled()) {
            return;
        }
        Player requester = event.getPlayer();
        if (!requester.hasPermission(REQUEST_PERMISSION)) {
            return;
        }
        if (settings.chatIgnoreStaff() && requester.hasPermission(STAFF_PERMISSION)) {
            return;
        }
        String text = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (!ChatTriggerMatcher.matches(text, settings.chatTriggers())) {
            return;
        }
        long now = System.currentTimeMillis();
        Long previous = cooldowns.get(requester.getUniqueId());
        if (previous != null && now - previous < settings.chatCooldownMillis()) {
            return;
        }
        cooldowns.put(requester.getUniqueId(), now);
        String name = requester.getName();
        Bukkit.getScheduler().runTask(plugin, () -> notifyStaff(name));
    }

    private void notifyStaff(String requesterName) {
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (!staff.hasPermission(NOTIFY_PERMISSION)) {
                continue;
            }
            if (staff.getName().equalsIgnoreCase(requesterName)) {
                continue;
            }
            staff.sendMessage(plugin.messages().prefixed("chat-request", "player", requesterName));
            plugin.sounds().play(staff, Sounds.Kind.NOTIFY);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }
}
