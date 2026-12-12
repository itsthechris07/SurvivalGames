package com.christian34.survivalgames.game;

import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Zip files of a Varo: its world (world/...) and its saved game (game.yml).
 *
 * @author Christian34
 */
public final class Backups {
    private static final String WORLD_ENTRIES = "world/";
    private static final String GAME_ENTRY = "game.yml";

    private Backups() {
    }

    /**
     * @param world the folder of the world
     * @param game  the saved game (games/&lt;arena&gt;.yml)
     */
    static void zip(File world, File game, File target) throws IOException {
        // a backup without the world would replace it with a new one when it is restored
        if (!world.isDirectory()) throw new IOException("The folder of the world doesn't exist: " + world);
        File temp = new File(target.getParentFile(), target.getName() + ".tmp");
        try (OutputStream out = Files.newOutputStream(temp.toPath()); ZipOutputStream zip = new ZipOutputStream(out)) {
            Path root = world.toPath();
            List<Path> files;
            try (Stream<Path> walk = Files.walk(root)) {
                files = walk.filter(Files::isRegularFile).toList();
            }
            for (Path file : files) {
                // locked by the server while the world is loaded
                if (file.getFileName().toString().equals("session.lock")) continue;
                add(zip, WORLD_ENTRIES + root.relativize(file).toString().replace('\\', '/'), file);
            }
            if (game.isFile()) add(zip, GAME_ENTRY, game.toPath());
        }
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    private static void add(ZipOutputStream zip, String name, Path file) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        Files.copy(file, zip);
        zip.closeEntry();
    }

    /**
     * @return true if the backup contains the world (on 1.21.11 it was missing up to version 1.5.1)
     */
    public static boolean hasWorld(File backup) {
        if (!backup.isFile()) return false;
        try (ZipFile zip = new ZipFile(backup)) {
            return zip.stream().anyMatch(entry -> !entry.isDirectory() && entry.getName().startsWith(WORLD_ENTRIES));
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * unpacks a backup: world/... into the (empty) folder of the world, game.yml to the saved game
     */
    static void unzip(File backup, File world, File game) throws IOException {
        unzip(backup, world, game, name -> true);
    }

    /**
     * unpacks the files of the world (path inside the world) that the filter accepts into the folder of the world,
     * game.yml to the saved game (null: not at all)
     */
    public static void unzip(File backup, File world, @Nullable File game, Predicate<String> filter) throws IOException {
        Path root = world.toPath().toAbsolutePath().normalize();
        try (ZipFile zip = new ZipFile(backup)) {
            for (ZipEntry entry : Collections.list(zip.entries())) {
                if (entry.isDirectory()) continue;
                Path target;
                String name = entry.getName();
                if (name.equals(GAME_ENTRY)) {
                    if (game == null) continue;
                    target = game.toPath();
                } else if (name.startsWith(WORLD_ENTRIES) && filter.test(name.substring(WORLD_ENTRIES.length()))) {
                    target = root.resolve(name.substring(WORLD_ENTRIES.length())).normalize();
                    // a zip file from somewhere else must not write outside of the world
                    if (!target.startsWith(root)) throw new IOException("Invalid entry " + entry.getName());
                } else {
                    continue;
                }
                if (target.getParent() != null) Files.createDirectories(target.getParent());
                try (InputStream in = zip.getInputStream(entry)) {
                    Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        Files.createDirectories(root);
    }

    /**
     * @return the backups in the folder, the newest one first
     */
    static List<File> list(File folder) {
        File[] backups = folder.listFiles(file -> file.isFile() && file.getName().endsWith(".zip"));
        if (backups == null) return List.of();
        Arrays.sort(backups, Comparator.comparingLong(File::lastModified).reversed());
        return List.of(backups);
    }

    /**
     * deletes the oldest backups, the newest ones are kept
     */
    static void prune(File folder, int keep) {
        List<File> backups = list(folder);
        for (int i = keep; i < backups.size(); i++) {
            if (!backups.get(i).delete()) backups.get(i).deleteOnExit();
        }
    }

}
