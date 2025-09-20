package com.tisawesomeness.chunkdeputy;

import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChunkDeputyCommand implements CommandExecutor, TabCompleter {

    private static final String RELOADED = "Reloaded!";
    private static final String FORCE_GENERATE = "Chunky will now generate regardless of players/TPS";
    private static final String FORCE_GENERATE_ERR = "An error occurred trying to force Chunky generation, see console for details";
    private static final String NO_FORCE_GENERATE = "Chunky generation will now depend on players/TPS";
    private static final String NO_FORCE_GENERATE_ERR = "An error occurred trying to undo forced Chunky generation, see console for details";

    private final ChunkDeputy plugin;
    public ChunkDeputyCommand(ChunkDeputy plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }
        if (args[0].equalsIgnoreCase("status")) {
            statusSubcommand(sender);
            return true;
        }
        if (args[0].equalsIgnoreCase("force")) {
            forceSubcommand(sender, args);
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            reloadSubcommand(sender);
            return true;
        }
        help(sender);
        return true;
    }

    private void help(CommandSender sender) {
        plugin.sendPluginMessage(sender, "/cd help");
        plugin.sendPluginMessage(sender, "/cd status");
        plugin.sendPluginMessage(sender, "/cd force [<world>]");
        plugin.sendPluginMessage(sender, "/cd reload");
    }

    private void statusSubcommand(CommandSender sender) {
        for (String world : plugin.getWorlds()) {
            String msg = String.format("%s | %s %s", world, getStatus(world), getForcedStatus(world));
            plugin.sendPluginMessage(sender, msg);
        }
    }
    private String getStatus(String world) {
        if (plugin.isManuallyPaused(world)) {
            return "PAUSED";
        }
        if (plugin.isRunning(world)) {
            return "RUNNING";
        }
        return "INACTIVE";
    }
    private String getForcedStatus(String world) {
        return plugin.willForceGenerate(world) ? "(forced generation)" : "(dynamic generation)";
    }

    private void forceSubcommand(CommandSender sender, String[] args) {
        if (args.length > 1) {
            World w = plugin.getServer().getWorld(Util.joinedWithoutFirstArg(args));
            if (w == null) {
                return;
            }
            String world = w.getName();
            if (plugin.willForceGenerate(world)) {
                if (plugin.noForceGenerate(world)) {
                    plugin.sendPluginMessage(sender, NO_FORCE_GENERATE);
                } else {
                    plugin.sendPluginMessage(sender, NO_FORCE_GENERATE_ERR);
                }
            } else {
                if (plugin.forceGenerate(world)) {
                    plugin.sendPluginMessage(sender, FORCE_GENERATE);
                } else {
                    plugin.sendPluginMessage(sender, FORCE_GENERATE_ERR);
                }
            }
            return;
        }

        if (plugin.anyWorldForceGenerates()) {
            if (plugin.noForceGenerate()) {
                plugin.sendPluginMessage(sender, NO_FORCE_GENERATE);
            } else {
                plugin.sendPluginMessage(sender, NO_FORCE_GENERATE_ERR);
            }
        } else {
            if (plugin.forceGenerate()) {
                plugin.sendPluginMessage(sender, FORCE_GENERATE);
            } else {
                plugin.sendPluginMessage(sender, FORCE_GENERATE_ERR);
            }
        }
    }

    private void reloadSubcommand(CommandSender sender) {
        plugin.reload();
        plugin.sendPluginMessage(sender, RELOADED);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> commandNames = List.of("help", "status", "force", "reload");
            return StringUtil.copyPartialMatches(args[0], commandNames, new ArrayList<>());
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("force")) {
            return StringUtil.copyPartialMatches(args[1], plugin.getWorlds(), new ArrayList<>());
        }
        return Collections.emptyList();
    }

}
