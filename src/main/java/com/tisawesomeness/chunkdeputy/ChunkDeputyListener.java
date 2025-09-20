package com.tisawesomeness.chunkdeputy;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.popcraft.chunky.api.event.task.GenerationProgressEvent;

public class ChunkDeputyListener implements Listener {

    private final ChunkDeputy plugin;
    public ChunkDeputyListener(ChunkDeputy plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent e) {
        plugin.updateTasks(1);
        plugin.debug("+1");
    }
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        plugin.updateTasks(-1);
        plugin.debug("-1");
    }

    // on each generated chunk
    public void onGenerationProgress(GenerationProgressEvent e) {
        plugin.updateTasks(e.world());
    }

}
