package com.tisawesomeness.chunkdeputy;

import org.bukkit.configuration.file.FileConfiguration;

import java.time.Duration;

public record ChunkDeuptyConfig(
        int maxPlayerCount,
        Duration cooldownTime,
        Duration periodicCheckTime,
        double minTPS,
        boolean ignoreTPSWhenEmpty,
        boolean debug
) {
    public static ChunkDeuptyConfig create(ChunkDeputy plugin) {
        FileConfiguration conf = plugin.getConfig();
        return new ChunkDeuptyConfig(
                conf.getInt("max-player-count", 0),
                Duration.ofSeconds(conf.getInt("cooldown-time", 60)),
                Duration.ofSeconds(conf.getInt("periodic-check-time", 30)),
                conf.getDouble("min-tps", 0),
                conf.getBoolean("ignore-tps-when-empty", true),
                conf.getBoolean("debug", false)
        );
    }
}
