package com.tisawesomeness.chunkdeputy;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.generator.WorldInfo;
import org.bukkit.plugin.java.JavaPlugin;
import org.popcraft.chunky.api.ChunkyAPI;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.*;

public final class ChunkDeputy extends JavaPlugin {

    private static final String MESSAGE_PREFIX = "§7[§eCD§7]§r ";

    private ChunkDeuptyConfig config;
    private ChunkyAPI chunky;

    private PersistentState persistentState;
    private PerWorldState manuallyPausedWorlds;
    private PerWorldState forceGeneratedWorlds;

    private List<String> knownWorlds;
    private Instant cooldownStartTime = Instant.now();

    @Override
    public void onEnable() {
        chunky = Bukkit.getServer().getServicesManager().load(ChunkyAPI.class);
        if (chunky == null) {
            err("Could not find Chunky, disabling!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (chunky.version() != 0) {
            err("Expected Chunky API version 0 but got " + chunky.version() + ", disabling!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        PluginCommand chunkyCommand = getServer().getPluginCommand("chunky");
        if (chunkyCommand == null) {
            err("Could not retrieve /chunky command, disabling!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        config = ChunkDeuptyConfig.create(this);
        loadState();

        // Even if paused by a player, Chunky will restart the task on startup
        // Updating tasks on startup ensures anything paused by a player stays paused
        knownWorlds = getWorlds();
        updateTasks();

        ChunkDeputyListener listener = new ChunkDeputyListener(this);
        getServer().getPluginManager().registerEvents(listener, this);
        chunky.onGenerationProgress(listener::onGenerationProgress);

        long updatePeriod = config.periodicCheckTime().toSeconds() * 20;
        getServer().getScheduler().runTaskTimer(this, () -> {
            updateTasks();
            debug(debugConditions(getWorlds().isEmpty() ? "world" : getWorlds().get(0)));
        }, updatePeriod, updatePeriod);

        getCommand("chunkdeputy").setExecutor(new ChunkDeputyCommand(this));

        // Cannot use command preprocess event because:
        // 1. commands may also come from the console
        // 2. preprocess can't detect additional aliases
        // instead, using a CommandExecutor that delegates to the original command
        CommandExecutor exe = chunkyCommand.getExecutor();
        TabCompleter tab = chunkyCommand.getTabCompleter();
        chunkyCommand.setExecutor(new ChunkyCommandOverride(this, exe, tab));
    }

    public void reload() {
        reloadConfig();
        config = ChunkDeuptyConfig.create(this);
        loadState();
        updateTasks();
    }

    private void loadState() {
        persistentState = new PersistentState(this);
        manuallyPausedWorlds = new PerWorldState(this, "paused_worlds");
        forceGeneratedWorlds = new PerWorldState(this, "forced_worlds");
    }

    @Override
    public void onDisable() {
        getWorlds().forEach(w -> chunky.pauseTask(w));
    }

    public void updateTasks() {
        updateTasks(0);
    }
    public void updateTasks(int playerDelta) {
        checkForNewWorlds();
        getWorlds().forEach(w -> updateTasks(w, playerDelta));
    }
    public void updateTasks(String world) {
        updateTasks(world, 0);
    }
    public void updateTasks(String world, int playerDelta) {
        if (chunky.isRunning(world)) {
            if (!canPregen(world, playerDelta)) {
                cooldownStartTime = Instant.now();
                if (chunky.pauseTask(world)) {
                    log("Pausing task in " + world);
                    debug(debugConditions(world));
                }
            }
        } else {
            if (isGenerationOffCooldown() && canPregen(world, playerDelta)) {
                if (chunky.continueTask(world)) {
                    log("Continuing task in " + world);
                    debug(debugConditions(world));
                }
            }
        }
    }

    private void checkForNewWorlds() {
        List<String> worlds = getWorlds();
        worlds.stream()
                .filter(w -> !knownWorlds.contains(w))
                .forEach(this::updateNewWorld);
        knownWorlds = worlds;
    }
    private void updateNewWorld(String world) {
        boolean updated = false;
        if (persistentState.pauseInNewWorlds() && manualPause(world)) {
            updated = true;
        }
        if (persistentState.forceGenerateInNewWorlds() && forceGenerate(world)) {
            updated = true;
        }
        if (updated) {
            updateTasks(world);
        }
    }

    private boolean canPregen(String world, int playerDelta) {
        if (isManuallyPaused(world)) {
            return false;
        }
        if (forceGeneratedWorlds.isPresent(world)) {
            return true;
        }
        // Allows for corrections in join/leave events
        int playerCount = getServer().getOnlinePlayers().size() + playerDelta;
        if (config.ignoreTPSWhenEmpty() && playerCount <= 0) {
            return true;
        }
        if (-1 < config.maxPlayerCount() && config.maxPlayerCount() < playerCount) {
            return false;
        }
        double tps = getTPS();
        return Double.isNaN(tps) || tps >= config.minTPS();
    }
    // Only works on Paper
    private double getTPS() {
        try {
            Method method = Bukkit.class.getMethod("getTPS");
            double[] tps = (double[]) method.invoke(null);
            return tps[0];
        } catch (ReflectiveOperationException e) {
            return Double.NaN;
        }
    }
    private boolean isGenerationOffCooldown() {
        if (cooldownStartTime == null) {
            return true;
        }
        return cooldownStartTime.plus(config.cooldownTime()).isBefore(Instant.now());
    }

    public String debugConditions(String world) {
        long secs = Instant.now().getEpochSecond() - cooldownStartTime.getEpochSecond();
        return new StringJoiner(", ")
                .add("secs=" + secs)
                .add("paused=" + isManuallyPaused(world))
                .add("online=" + getServer().getOnlinePlayers().size())
                .add("tps=" + ((int) (getTPS() * 1000)) / 1000.0)
                .toString();
    }

    public boolean manualPause() {
        if (!persistentState.setPausedInNewWorlds(true)) {
            return false;
        }
        if (manuallyPausedWorlds.add(getWorlds())) {
            updateTasks();
            return true;
        }
        return false;
    }
    public boolean manualPause(String world) {
        if (manuallyPausedWorlds.add(world)) {
            updateTasks(world);
            return true;
        }
        return false;
    }

    public boolean manualResume() {
        if (!persistentState.setPausedInNewWorlds(false)) {
            return false;
        }
        if (manuallyPausedWorlds.remove(getWorlds())) {
            updateTasks();
            return true;
        }
        return false;
    }
    public boolean manualResume(String world) {
        if (manuallyPausedWorlds.remove(world)) {
            updateTasks(world);
            return true;
        }
        return false;
    }

    public boolean isManuallyPaused(String world) {
        return manuallyPausedWorlds.isPresent(world);
    }

    public boolean forceGenerate() {
        if (!persistentState.setForceGenerateInNewWorlds(true)) {
            return false;
        }
        if (forceGeneratedWorlds.add(getWorlds())) {
            updateTasks();
            return true;
        }
        return false;
    }
    public boolean forceGenerate(String world) {
        if (forceGeneratedWorlds.add(world)) {
            updateTasks();
            return true;
        }
        return false;
    }

    public boolean noForceGenerate() {
        if (!persistentState.setForceGenerateInNewWorlds(false)) {
            return false;
        }
        if (forceGeneratedWorlds.remove(getWorlds())) {
            updateTasks();
            return true;
        }
        return false;
    }
    public boolean noForceGenerate(String world) {
        if (forceGeneratedWorlds.remove(world)) {
            updateTasks();
            return true;
        }
        return false;
    }

    public boolean anyWorldForceGenerates() {
        return persistentState.forceGenerateInNewWorlds() || forceGeneratedWorlds.hasAny();
    }
    public boolean willForceGenerate(String world) {
        return forceGeneratedWorlds.isPresent(world);
    }

    public boolean isRunning(String world) {
        return chunky.isRunning(world);
    }

    public List<String> getWorlds() {
        return getServer().getWorlds().stream()
                .map(WorldInfo::getName)
                .toList();
    }

    /**
     * Sends a message from this plugin to a recipient. Messages start with the plugin's message prefix.
     * @param sendTo the recipient
     * @param msg a message
     */
    public void sendPluginMessage(CommandSender sendTo, String msg) {
        sendTo.sendMessage(MESSAGE_PREFIX + msg);
    }

    public void debug(String msg) {
        if (config.debug()) {
            log("[DBG] " + msg);
        }
    }
    public void log(String msg) {
        getLogger().info(msg);
    }
    public void err(String msg) {
        getLogger().severe(msg);
    }
    public void err(Throwable e) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        for (String line : sw.toString().split("\n")) {
            getLogger().severe(line);
        }
    }

}
