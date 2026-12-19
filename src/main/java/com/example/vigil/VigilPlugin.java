package com.example.vigil;

import com.example.vigil.chat.ChatRequestListener;
import com.example.vigil.command.SpecCommand;
import com.example.vigil.command.SpecStopCommand;
import com.example.vigil.command.VigilCommand;
import com.example.vigil.config.Messages;
import com.example.vigil.config.Settings;
import com.example.vigil.config.Sounds;
import com.example.vigil.listener.WatchListener;
import com.example.vigil.watch.GlowService;
import com.example.vigil.watch.VanishService;
import com.example.vigil.watch.WatchManager;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class VigilPlugin extends JavaPlugin {
    private Settings settings;
    private Messages messages;
    private Sounds sounds;
    private GlowService glowService;
    private VanishService vanishService;
    private WatchManager watchManager;
    private BukkitTask sessionTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.messages = new Messages();
        this.messages.load(getConfig(), getLogger());
        this.settings = Settings.load(getConfig(), getLogger());
        this.sounds = Sounds.load(getConfig(), getLogger());
        this.glowService = new GlowService(this);
        this.vanishService = new VanishService(this);
        this.watchManager = new WatchManager(this, glowService, vanishService);
        registerCommands();
        Bukkit.getPluginManager().registerEvents(new WatchListener(watchManager, vanishService), this);
        Bukkit.getPluginManager().registerEvents(new ChatRequestListener(this), this);
        startSessionTask();
        getLogger().info("Enabled: follow radius " + WatchManager.formatRadius(settings.followRadius())
                + ", chat triggers " + settings.chatTriggers().size()
                + ", per-viewer highlight " + (glowService.isPacketGlowAvailable() ? "available" : "unavailable"));
    }

    @Override
    public void onDisable() {
        if (sessionTask != null) {
            sessionTask.cancel();
            sessionTask = null;
        }
        if (watchManager != null) {
            watchManager.stopAll();
        }
    }

    public void reloadAll() {
        reloadConfig();
        messages.load(getConfig(), getLogger());
        settings = Settings.load(getConfig(), getLogger());
        sounds = Sounds.load(getConfig(), getLogger());
        startSessionTask();
    }

    private void startSessionTask() {
        if (sessionTask != null) {
            sessionTask.cancel();
        }
        long interval = settings.followCheckIntervalTicks();
        sessionTask = Bukkit.getScheduler().runTaskTimer(this, watchManager::tick, interval, interval);
    }

    private void registerCommands() {
        SpecCommand spec = new SpecCommand(this, watchManager);
        bind("spec", spec, spec);
        bind("specstop", new SpecStopCommand(this, watchManager), null);
        VigilCommand vigil = new VigilCommand(this);
        bind("vigil", vigil, vigil);
    }

    private void bind(String name, CommandExecutor executor, TabCompleter completer) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().warning("Command '" + name + "' is missing from plugin.yml");
            return;
        }
        command.setExecutor(executor);
        if (completer != null) {
            command.setTabCompleter(completer);
        }
    }

    public Settings settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public Sounds sounds() {
        return sounds;
    }

    public WatchManager watchManager() {
        return watchManager;
    }

    public GlowService glowService() {
        return glowService;
    }

    public VanishService vanishService() {
        return vanishService;
    }
}
