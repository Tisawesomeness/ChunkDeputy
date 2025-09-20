package com.tisawesomeness.chunkdeputy;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class PersistentState {

    private static final String PAUSED_IN_NEW_WORLDS = "paused-in-new-worlds";
    private static final String FORCE_GENERATE_IN_NEW_WORLDS = "force-generate-in-new-worlds";

    private final ChunkDeputy plugin;
    private final Path storagePath;
    private boolean pausedInNewWorlds = false;
    private boolean forceGenerateInNewWorlds = false;

    public PersistentState(ChunkDeputy plugin) {
        this.plugin = plugin;

        Path dataPath = plugin.getDataFolder().toPath();
        storagePath = dataPath.resolve("chunk_deputy.properties");
        if (!Files.exists(storagePath)) {
            return;
        }

        try (InputStream is = Files.newInputStream(storagePath)) {
            Properties prop = new Properties();
            prop.load(is);
            pausedInNewWorlds = get(prop, PAUSED_IN_NEW_WORLDS);
            forceGenerateInNewWorlds = get(prop, FORCE_GENERATE_IN_NEW_WORLDS);
        } catch (IOException e) {
            plugin.err(e);
        }
    }
    private boolean get(Properties prop, String key) {
        Object obj = prop.get(key);
        if (obj == null) {
            return false;
        }
        return obj.toString().equals("true");
    }

    public boolean pauseInNewWorlds() {
        return pausedInNewWorlds;
    }
    public boolean setPausedInNewWorlds(boolean pausedInNewWorlds) {
        if (pausedInNewWorlds == this.pausedInNewWorlds) {
            return true;
        }
        this.pausedInNewWorlds = pausedInNewWorlds;
        return tryWrite();
    }

    public boolean forceGenerateInNewWorlds() {
        return forceGenerateInNewWorlds;
    }
    public boolean setForceGenerateInNewWorlds(boolean forceGenerateInNewWorlds) {
        if (forceGenerateInNewWorlds == this.forceGenerateInNewWorlds) {
            return true;
        }
        this.forceGenerateInNewWorlds = forceGenerateInNewWorlds;
        return tryWrite();
    }

    private boolean tryWrite() {
        try {
            write();
            return true;
        } catch (IOException e) {
            plugin.err(e);
            return false;
        }
    }
    private void write() throws IOException {
        Properties prop = new Properties();
        prop.put(PAUSED_IN_NEW_WORLDS, String.valueOf(pausedInNewWorlds));
        prop.put(FORCE_GENERATE_IN_NEW_WORLDS, String.valueOf(forceGenerateInNewWorlds));
        try (OutputStream os = Files.newOutputStream(storagePath)) {
            prop.store(os, "Do not modify");
        }
    }

}
