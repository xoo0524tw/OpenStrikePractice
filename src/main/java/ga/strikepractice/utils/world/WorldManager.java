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

    public void copyDirectory(final Path var1, final Path var2) throws IOException {
        Files.walkFileTree(
                var1,
                new SimpleFileVisitor<Path>() {
                    public FileVisitResult preVisitDirectory(Path var1x, BasicFileAttributes var2x)
                            throws IOException {
                        if (WorldManager.IGNORED_FILES.contains(var1x.getFileName().toString())) {
                            return FileVisitResult.SKIP_SUBTREE;
                        }
                        Files.createDirectories(var2.resolve(var1.relativize(var1x)));
                        return FileVisitResult.CONTINUE;
                    }

                    public FileVisitResult visitFile(Path var1x, BasicFileAttributes var2x)
                            throws IOException {
                        if (WorldManager.IGNORED_FILES.contains(var1x.getFileName().toString())) {
                            return FileVisitResult.CONTINUE;
                        }
                        Files.copy(
                                var1x,
                                var2.resolve(var1.relativize(var1x)),
                                StandardCopyOption.REPLACE_EXISTING);
                        return FileVisitResult.CONTINUE;
                    }
                });
    }

    public boolean deleteDirectory(Path var1) {
        if (!Files.exists(var1)) {
            return true;
        }
        try {
            Stream<Path> var2 = Files.walk(var1);
            try {
                var2.sorted(Comparator.reverseOrder())
                        .forEach(
                                var0 -> {
                                    try {
                                        Files.delete(var0);
                                    } catch (IOException var2x) {
                                        StrikePractice.getInstance()
                                                .getLogger()
                                                .log(
                                                        Level.WARNING,
                                                        "Failed to delete " + var0,
                                                        var2x);
                                    }
                                });
            } catch (Throwable var6) {
                if (var2 != null) {
                    try {
                        var2.close();
                    } catch (Throwable var5) {
                        var6.addSuppressed(var5);
                    }
                }
                throw var6;
            }
            if (var2 != null) {
                var2.close();
            }
        } catch (IOException var7) {
            StrikePractice.getInstance()
                    .getLogger()
                    .log(Level.WARNING, "Failed to walk " + var1, var7);
            return false;
        }
        return !Files.exists(var1);
    }

    public void copyWorld(World var1, String var2) {
        long var3 = System.currentTimeMillis();
        StrikePractice var5 = StrikePractice.getInstance();
        Path var6 = Bukkit.getWorldContainer().toPath();
        Path var7 = var6.resolve(var1.getName()).resolve("region");
        Path var8 = var6.resolve(var2).resolve("region");
        World var9 = Bukkit.getWorld(var2);
        if (var9 != null && !Bukkit.unloadWorld(var9, false)) {
            var5.getLogger()
                    .warning(
                            "Could not unload existing world '"
                                    + var2
                                    + "' (players still inside?); aborting stack.");
        } else {
            Path var10 = var6.resolve(var2);
            if (Files.exists(var10)) {
                this.deleteDirectory(var10);
            }
            if (Files.exists(var7)) {
                try {
                    this.copyDirectory(var7, var8);
                } catch (IOException var13) {
                    var5.getLogger()
                            .log(
                                    Level.WARNING,
                                    "Failed to copy region files for '"
                                            + var1.getName()
                                            + "' -> '"
                                            + var2
                                            + "'; continuing without them",
                                    var13);
                }
            } else {
                var5.getLogger()
                        .info(
                                "No region folder for '"
                                        + var1.getName()
                                        + "' yet; creating '"
                                        + var2
                                        + "' fresh.");
            }
            World var11 = this.createCopiedWorld(var2, var1, var5);
            List var12 = this.copyArenas(var1, var11, var5);
            var5.getLogger().info("Copied " + var12.size() + " arenas to the new world.");
            var5.getLogger()
                    .info(
                            "Copied the worlds and the arenas in "
                                    + (System.currentTimeMillis() - var3)
                                    + " ms.");
        }
    }

    private World createCopiedWorld(String var1, World var2, StrikePractice var3) {
        WorldCreator var4 =
                new WorldCreator(var1)
                        .type(WorldType.FLAT)
                        .environment(Environment.NORMAL)
                        .generateStructures(false);
        if (var3.getConfiguration().getBoolean("empty-arenas-world")) {
            var4.generator(var3.getArenasManager().getChunkGenerator());
        }
        World var5 = var4.createWorld();
        var5.setPVP(true);
        var5.setDifficulty(Difficulty.HARD);
        for (String var9 : var2.getGameRules()) {
            var5.setGameRuleValue(var9, var2.getGameRuleValue(var9));
        }
        var5.setSpawnFlags(
                var3.getConfiguration().getBoolean("arenas-world-allow-monsters"),
                var3.getConfiguration().getBoolean("arenas-world-allow-animals"));
        return var5;
    }

    private List<Arena> copyArenas(World var1, World var2, StrikePractice var3) {
        ArrayList var4 = new ArrayList();
        String var5 = var1.getName();
        for (Arena var8 : new ArrayList<>(var3.getArenasManager().getArenas())) {
            if (!var8.getName().toLowerCase().contains("brackets")) {
                Location var9 = var8.getCenter();
                if (var9 != null
                        && var9.getWorld() != null
                        && var9.getWorld().getName().equals(var5)) {
                    Arena var10 =
                            DefaultArena.copyArena(
                                    var8, var2, var2.getName() + ":" + var8.getName());
                    if (var10 != null) {
                        var4.add(var10);
                    }
                }
            }
        }
        for (Arena var12 : (Iterable<Arena>) (var4)) {
            var12.saveForStrikePractice();
        }
        return var4;
    }
}
