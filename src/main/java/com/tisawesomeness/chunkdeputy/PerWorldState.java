package com.tisawesomeness.chunkdeputy;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class PerWorldState {

    private final ChunkDeputy plugin;
    private final Path storagePath;
    private Set<String> worlds = new HashSet<>();

    public PerWorldState(ChunkDeputy plugin, String fileName) {
        this.plugin = plugin;

        Path dataPath = plugin.getDataFolder().toPath();
        storagePath = dataPath.resolve(fileName + ".properties");
        if (!Files.exists(storagePath)) {
            return;
        }

        try (InputStream is = Files.newInputStream(storagePath)) {
            Properties prop = new Properties();
            prop.load(is);
            prop.keySet().stream()
                    .map(Object::toString)
                    .forEach(k -> worlds.add(k));
        } catch (IOException e) {
            plugin.err(e);
        }
    }

    public boolean isPresent(String world) {
        return worlds.contains(world);
    }
    public boolean hasAny() {
        return !worlds.isEmpty();
    }

    public boolean add(String world) {
        return add(Collections.singletonList(world));
    }
    public boolean add(Collection<String> worlds) {
        Set<String> toWrite = new HashSet<>(this.worlds);
        if (!toWrite.addAll(worlds)) {
            return true;
        }
        return tryWrite(toWrite);
    }

    public boolean remove(String world) {
        return remove(Collections.singletonList(world));
    }
    public boolean remove(Collection<String> worlds) {
        Set<String> toWrite = new HashSet<>(this.worlds);
        if (!toWrite.removeAll(worlds)) {
            return true;
        }
        return tryWrite(toWrite);
    }

    private boolean tryWrite(Set<String> toWrite) {
        try {
            write(toWrite);
            worlds = toWrite;
            return true;
        } catch (IOException e) {
            plugin.err(e);
            return false;
        }
    }
    private void write(Set<String> worlds) throws IOException {
        Properties prop = new Properties();
        for (String world : worlds) {
            prop.put(world, "true");
        }
        try (OutputStream os = Files.newOutputStream(storagePath)) {
            prop.store(os, "Do not modify");
        }
    }

}
