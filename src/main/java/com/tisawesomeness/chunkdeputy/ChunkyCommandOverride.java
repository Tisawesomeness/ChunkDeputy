package com.tisawesomeness.chunkdeputy;

import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;

public class ChunkyCommandOverride implements CommandExecutor, TabCompleter {

    private static final String MANUAL_PAUSE_MSG = "Detected manual pause, will not generate until `/chunky continue [<world>]` is run";
    private static final String PAUSE_ERROR_MSG = "Could not pause dynamic chunk generation, see console for details";
    private static final String MANUAL_RESUME_MSG = "Dynamic chunk generation resumed";
    private static final String RESUME_ERROR_MSG = "Could not resume dynamic chunk generation, see console for details";

    private final ChunkDeputy plugin;
    private final CommandExecutor exe;
    private final TabCompleter tab;

    public ChunkyCommandOverride(ChunkDeputy plugin, CommandExecutor exe, TabCompleter tab) {
        this.plugin = plugin;
        this.exe = exe;
        this.tab = tab;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        intercept(sender, args);
        return exe.onCommand(sender, command, label, args);
    }

    private void intercept(CommandSender sender, String[] args) {
        if (args.length == 0) {
            return;
        }
        if (args[0].equalsIgnoreCase("pause")) {
            pauseSubcommand(sender, args);
            return;
        }
        if (args[0].equalsIgnoreCase("continue")) {
            continueSubcommand(sender, args);
        }
    }

    private void pauseSubcommand(CommandSender sender, String[] args) {
        if (args.length > 1) {
            World w = plugin.getServer().getWorld(Util.joinedWithoutFirstArg(args));
            if (w == null) {
                return;
            }
            String world = w.getName();
            if (plugin.isManuallyPaused(world)) {
                return;
            }
            if (plugin.manualPause(world)) {
                plugin.sendPluginMessage(sender, MANUAL_PAUSE_MSG);
                plugin.log("Detected manual pause");
            } else {
                plugin.sendPluginMessage(sender, PAUSE_ERROR_MSG);
            }
            return;
        }

        if (plugin.manualPause()) {
            plugin.sendPluginMessage(sender, MANUAL_PAUSE_MSG);
            plugin.log("Detected manual pause");
        } else {
            plugin.sendPluginMessage(sender, PAUSE_ERROR_MSG);
        }
    }

    private void continueSubcommand(CommandSender sender, String[] args) {
        if (args.length > 1) {
            World w = plugin.getServer().getWorld(Util.joinedWithoutFirstArg(args));
            if (w == null) {
                return;
            }
            String world = w.getName();
            if (!plugin.isManuallyPaused(world)) {
                plugin.log("not manually paused");
                return;
            }
            if (plugin.manualResume(world)) {
                plugin.sendPluginMessage(sender, MANUAL_RESUME_MSG);
                plugin.log("Dynamic chunk generation resumed");
            } else {
                plugin.sendPluginMessage(sender, RESUME_ERROR_MSG);
            }
            return;
        }

        if (plugin.manualResume()) {
            plugin.sendPluginMessage(sender, MANUAL_RESUME_MSG);
            plugin.log("Dynamic chunk generation resumed");
        } else {
            plugin.sendPluginMessage(sender, RESUME_ERROR_MSG);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        // If the CommandExecutor is also a TabCompleter, getTabCompleter() returns null for some reason
        if (tab != null) {
            return tab.onTabComplete(sender, command, label, args);
        }
        if (exe instanceof TabCompleter exeTab) {
            return exeTab.onTabComplete(sender, command, label, args);
        }
        return null;
    }

}
