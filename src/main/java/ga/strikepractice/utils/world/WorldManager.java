package ga.strikepractice.utils.world;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultArena;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.stream.Stream;

public class WorldManager {
    private static final Set<String> IGNORED_FILES =
            Collections.unmodifiableSet(new HashSet<>(Arrays.asList("uid.dat", "session.dat")));

    public void copyDirectory(final Path sourcePath, final Path destinationPath) throws IOException {
        Files.walkFileTree(sourcePath, new SimpleFileVisitor<Path>() {
            public FileVisitResult preVisitDirectory(
                    Path path, BasicFileAttributes basicFileAttributes) throws IOException {
                if (WorldManager.IGNORED_FILES.contains(path.getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                Files.createDirectories(destinationPath.resolve(sourcePath.relativize(path)));
                return FileVisitResult.CONTINUE;
            }

            public FileVisitResult visitFile(
                    Path path, BasicFileAttributes basicFileAttributes) throws IOException {
                if (WorldManager.IGNORED_FILES.contains(path.getFileName().toString())) {
                    return FileVisitResult.CONTINUE;
                }
                Files.copy(path, destinationPath.resolve(sourcePath.relativize(path)),
                        StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    public boolean deleteDirectory(Path path) {
        if (!Files.exists(path)) {
            return true;
        }
        try {
            Stream<Path> stream = Files.walk(path);
            try {
                stream.sorted(Comparator.reverseOrder()).forEach(candidatePath -> {
                    try {
                        Files.delete(candidatePath);
                    } catch (IOException ioException) {
                        StrikePractice.getInstance().getLogger().log(Level.WARNING,
                                "Failed to delete " + candidatePath, ioException);
                    }
                });
            } catch (Throwable failure) {
                if (stream != null) {
                    try {
                        stream.close();
                    } catch (Throwable throwable) {
                        if (throwable != failure) {
                            failure.addSuppressed(throwable);
                        }
                    }
                }
                throw failure;
            }
            if (stream != null) {
                stream.close();
            }
        } catch (IOException ioException) {
            StrikePractice.getInstance().getLogger().log(Level.WARNING, "Failed to walk " + path, ioException);
            return false;
        }
        return !Files.exists(path);
    }

    public void copyWorld(World world, String name) {
        long now = System.currentTimeMillis();
        StrikePractice plugin = StrikePractice.getInstance();
        Path worldContainer = Bukkit.getWorldContainer().toPath();
        Path sourceRegion = worldContainer.resolve(world.getName()).resolve("region");
        Path destinationRegion = worldContainer.resolve(name).resolve("region");
        World loadedWorld = Bukkit.getWorld(name);
        if (loadedWorld != null && !Bukkit.unloadWorld(loadedWorld, false)) {
            plugin.getLogger().warning("Could not unload existing world '"
                    + name + "' (players still inside?); aborting stack.");
        } else {
            Path destinationDirectory = worldContainer.resolve(name);
            if (Files.exists(destinationDirectory)) {
                this.deleteDirectory(destinationDirectory);
            }
            if (Files.exists(sourceRegion)) {
                try {
                    this.copyDirectory(sourceRegion, destinationRegion);
                } catch (IOException copyFailure) {
                    plugin.getLogger().log(Level.WARNING, "Failed to copy region files for '" + world.getName()
                            + "' -> '" + name + "'; continuing without them", copyFailure);
                }
            } else {
                plugin.getLogger().info("No region folder for '" + world.getName()
                        + "' yet; creating '" + name + "' fresh.");
            }
            World copiedWorld = this.createCopiedWorld(name, world, plugin);
            List<Arena> copiedArenas = this.copyArenas(world, copiedWorld, plugin);
            plugin.getLogger().info("Copied " + copiedArenas.size() + " arenas to the new world.");
            plugin.getLogger().info("Copied the worlds and the arenas in " + (System.currentTimeMillis() - now)
                    + " ms.");
        }
    }

    private World createCopiedWorld(String name, World world, StrikePractice plugin) {
        WorldCreator worldCreator = new WorldCreator(name).type(WorldType.FLAT)
                .environment(Environment.NORMAL).generateStructures(false);
        if (plugin.getConfiguration().getBoolean("empty-arenas-world")) {
            worldCreator.generator(plugin.getArenasManager().getChunkGenerator());
        }
        World createdWorld = worldCreator.createWorld();
        createdWorld.setPVP(true);
        createdWorld.setDifficulty(Difficulty.HARD);
        for (String rule : world.getGameRules()) {
            createdWorld.setGameRuleValue(rule, world.getGameRuleValue(rule));
        }
        createdWorld.setSpawnFlags(plugin.getConfiguration().getBoolean("arenas-world-allow-monsters"),
                plugin.getConfiguration().getBoolean("arenas-world-allow-animals"));
        return createdWorld;
    }

    private List<Arena> copyArenas(World sourceWorld, World destinationWorld, StrikePractice plugin) {
        ArrayList<Arena> copies = new ArrayList<>();
        String name = sourceWorld.getName();
        for (Arena arena : new ArrayList<>(plugin.getArenasManager().getArenas())) {
            if (!arena.getName().toLowerCase().contains("brackets")) {
                Location center = arena.getCenter();
                if (center != null && center.getWorld() != null && center.getWorld().getName().equals(name)) {
                    Arena otherArena = DefaultArena.copyArena(arena, destinationWorld,
                            destinationWorld.getName() + ":" + arena.getName());
                    if (otherArena != null) {
                        copies.add(otherArena);
                    }
                }
            }
        }
        for (Arena arena : copies) {
            arena.saveForStrikePractice();
        }
        return copies;
    }
}
