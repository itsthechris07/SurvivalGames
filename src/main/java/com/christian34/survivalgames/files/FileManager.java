package com.christian34.survivalgames.files;

import com.christian34.survivalgames.Debug;
import com.christian34.survivalgames.SurvivalGames;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * The files in the data folder: config.yml (settings), arenas.yml (setup of the arenas), loot.yml (chest loot of
 * Survival Games), games/&lt;arena&gt;.yml (state of a Varo, which runs for days) and the folder maps/ with the worlds of
 * the arenas.
 *
 * @author Christian34
 */
public class FileManager {
    /**
     * files of a running world that must not be copied: its lock and uuid, the chunks kept loaded and the raids
     */
    private static final Set<String> SKIPPED_FILES = Set.of("uid.dat", "session.lock", "chunk_tickets.dat", "raids.dat");
    /**
     * notes for AI assistants that help to configure the plugin (CLAUDE.md only imports AGENTS.md)
     */
    public static final List<String> AGENT_FILES = List.of("AGENTS.md", "CLAUDE.md");
    private ConfigFile configFile;
    private DataFile arenasFile;
    private ResourceFile lootFile;

    public FileManager() {
        load();
    }

    public static File getPluginFolder() {
        return SurvivalGames.getInstance().getDataFolder();
    }

    /**
     * the worlds of the arenas (copied for every game)
     */
    public static File getMapsFolder() {
        return new File(getPluginFolder(), "maps");
    }

    /**
     * the saved Varo games
     */
    public static File getGamesFolder() {
        return new File(getPluginFolder(), "games");
    }

    /**
     * reloads config.yml and loot.yml (the data files are only written by the plugin, it keeps their content in memory)
     */
    public void reloadConfig() {
        this.configFile = new ConfigFile();
        this.lootFile = new ResourceFile("loot.yml", "containers", "upgrades");
        if (configFile.getData().getBoolean("agent-files", true)) writeAgentFiles();
    }

    /**
     * the notes for AI assistants (agent-files) - always the version of the plugin, the files are not meant to be
     * changed
     */
    private static void writeAgentFiles() {
        for (String name : AGENT_FILES) {
            try (InputStream in = SurvivalGames.getInstance().getResource("agents/" + name)) {
                if (in == null) continue;
                byte[] content = in.readAllBytes();
                File file = new File(getPluginFolder(), name);
                if (file.isFile() && Arrays.equals(content, Files.readAllBytes(file.toPath()))) continue;
                Files.write(file.toPath(), content);
            } catch (IOException ex) {
                Debug.warn("Couldn't write " + name + ": " + ex);
            }
        }
    }

    private void load() {
        reloadConfig();
        this.arenasFile = new DataFile("arenas.yml");
        //noinspection ResultOfMethodCallIgnored
        getMapsFolder().mkdirs();
    }

    public ConfigFile getConfigFile() {
        return configFile;
    }

    public DataFile getArenasFile() {
        return arenasFile;
    }

    public ResourceFile getLootFile() {
        return lootFile;
    }

    /**
     * @return true if the file belongs to the running world and must not be copied with it
     */
    public static boolean isSkipped(String fileName) {
        return SKIPPED_FILES.contains(fileName);
    }

    /**
     * copies a folder (a world without the files that belong to the running world)
     */
    public static boolean copyFolder(File source, File destination) {
        try {
            if (source.isDirectory()) {
                if (!destination.isDirectory() && !destination.mkdirs()) return false;
                String[] files = source.list();
                if (files == null) return false;
                for (String file : files) {
                    if (isSkipped(file)) continue;
                    if (!copyFolder(new File(source, file), new File(destination, file))) return false;
                }
            } else {
                Files.copy(source.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException | RuntimeException ex) {
            Debug.warn("Couldn't copy " + source + " to " + destination, ex);
            return false;
        }
    }

    public static void deleteDirectory(File path) {
        File[] files = path.listFiles();
        if (files != null) {
            for (File file : files) {
                deleteDirectory(file);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        path.delete();
    }

    /**
     * a file the plugin writes itself (no defaults)
     */
    public static class DataFile extends PluginFile {

        public DataFile(File file) {
            super(file);
        }

        DataFile(String name) {
            this(new File(getPluginFolder(), name));
        }

    }

}
