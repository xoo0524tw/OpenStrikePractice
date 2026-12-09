package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.VersionUtil;
import ga.strikepractice.utils.world.ChunkKey;
import ga.strikepractice.utils.world.chunkgenerator.EmptyChunkGeneratorNewer;
import ga.strikepractice.utils.world.chunkgenerator.EmptyChunkGeneratorOlder;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class ArenasManager {

    private final StrikePractice plugin;

    private final ChunkGenerator chunkGenerator;

    private final Set<Arena> arenas = new HashSet<>();

    private final Set<String> kitsWithArenas = new HashSet<>();

    private final ArenaFile arenaFile;

    private BattleKit lastMissingKit;

    public ArenasManager(StrikePractice var1) {
        this.plugin = var1;
        this.arenaFile = new ArenaFile(var1);
        if (VersionUtil.IS_13_PLUS) {
            this.chunkGenerator = new EmptyChunkGeneratorNewer();
            Bukkit.getLogger().info("Using newer empty world generator!");
        } else {
            this.chunkGenerator = new EmptyChunkGeneratorOlder();
            Bukkit.getLogger().info("Using older empty world generator!");
        }
    }

    public void addArena(Arena var1) {
        this.arenas.add(var1);
        this.refreshKitsWithArenas();
    }

    public boolean removeArena(Arena var1) {
        boolean var2 = this.arenas.remove(var1);
        if (var2) {
            this.refreshKitsWithArenas();
        }
        return var2;
    }

    public void initialize() {
        this.plugin.getLogger().info("Creating the arenas world...");
        WorldCreator var1 =
                new WorldCreator(this.plugin.getConfiguration().getString("arenas-world"))
                        .type(WorldType.FLAT)
                        .environment(Environment.NORMAL)
                        .generateStructures(false);
        if (this.plugin.getConfiguration().getBoolean("empty-arenas-world")) {
            this.plugin
                    .getLogger()
                    .warning(
                            "If you get an error like 'No key layers in MapLike...', set 'empty-arenas-world: false' (especially on 1.17+)");
            try {
                var1.generator(this.chunkGenerator);
            } catch (Throwable var7) {
                this.plugin
                        .getLogger()
                        .warning("Couldn't use empty chunk generator to generate arenas world:");
                var7.printStackTrace();
            }
        }
        World var2 = var1.createWorld();
        var2.setAutoSave(true);
        var2.setPVP(true);
        var2.setDifficulty(Difficulty.HARD);
        var2.setSpawnFlags(
                this.plugin.getConfiguration().getBoolean("arenas-world-allow-monsters"),
                this.plugin.getConfiguration().getBoolean("arenas-world-allow-animals"));
        StrikePractice.stackArenasWorld = var2.getName();
        DefaultArena.loadConfiguration(this.plugin);
        this.arenaFile.create();
        this.loadArenas();
        if (this.plugin.getConfiguration().getBoolean("remove-all-drops-on-startup")) {
            this.plugin.getLogger().info("Removing all drops from arenas...");
            for (Item var4 : var2.getEntitiesByClass(Item.class)) {
                var4.remove();
            }
            DefaultArena.removeArenaItems(this.arenas);
        }
        this.plugin.getLogger().info("Stacking arenas world...");
        int var8 = 0;
        int var9 = this.plugin.getConfiguration().getInt("autostack-arenas-on-enable");
        for (int var5 = 0; var5 < var9; var5++) {
            String var6 = var2.getName() + "_" + ++var8;
            this.plugin.getWorldManager().copyWorld(var2, var6);
        }
        if (!this.plugin.getConfiguration().getBoolean("build-fights-in-main-arenas-world")) {
            this.plugin.getLogger().info("Disabling main arenas world for build fights...");
            if (var8 > 0) {
                for (Arena var11 : DefaultArena.getArenasInWorld(var2, true)) {
                    var11.setUsing(true);
                }
            } else {
                Bukkit.getLogger()
                        .warning(
                                "Arenas-stacking is not enabled. Build arenas in main arenas world are used.");
            }
        }
        this.refreshKitsWithArenas();
    }

    public Set<Arena> getArenas() {
        return this.arenas;
    }

    public void loadArenas() {
        this.plugin.getLogger().info("Loading arenas...");
        if (this.arenaFile.getConfig() == null) {
            Bukkit.getLogger()
                    .warning(
                            "StrikePractice >> Could not load arenas because arena file or config was null.");
        } else {
            this.arenas.clear();
            List var1 = this.arenaFile.getConfig().getList("arenas");
            if (var1 != null) {
                for (Object var3 : var1) {
                    if (var3 instanceof Arena) {
                        DefaultArena var4 = (DefaultArena) var3;
                        if (!var4.getName().contains(":")) {
                            this.arenas.add(var4);
                        }
                    }
                }
            }
            this.warnMissingCorners();
            this.warnOverlappingChunks();
            StrikePractice.hasArenasAndKits = !this.arenas.isEmpty() && !this.plugin.kits.isEmpty();
            this.refreshKitsWithArenas();
            this.plugin.getLogger().info("Loaded " + this.arenas.size() + " arenas.");
        }
    }

    private void warnMissingCorners() {
        List var1 =
                this.arenas.stream()
                        .filter(var0 -> !var0.isCopy() && !var0.hasCornersSet())
                        .map(Arena::getName)
                        .collect(Collectors.toList());
        if (!var1.isEmpty()) {
            String var2 = String.join(", ", var1);
            Bukkit.getLogger()
                    .warning(
                            "⚠ StrikePractice >> Arenas missing corners: "
                                    + var2
                                    + ".\nPlease set arena corners so they fully function and to improve performance.\n⚠ WARNING: Arenas without corners might get forcibly DISABLED in future versions!");
        }
    }

    private void warnOverlappingChunks() {
        HashMap var1 = new HashMap();
        for (Arena var3 : this.arenas) {
            if (var3 instanceof DefaultArena) {
                Set var4 = ((DefaultArena) var3).getChunkKeys();
                if (var4 != null && !var4.isEmpty()) {
                    var1.put(var3, var4);
                }
            }
        }
        ArrayList var12 = new ArrayList();
        ArrayList var13 = new ArrayList(var1.keySet());
        for (int var14 = 0; var14 < var13.size(); var14++) {
            for (int var5 = var14 + 1; var5 < var13.size(); var5++) {
                Arena var6 = (Arena) var13.get(var14);
                Arena var7 = (Arena) var13.get(var5);
                Set var8 = (Set) var1.get(var6);
                Set var9 = (Set) var1.get(var7);
                if (var8 != null && var9 != null) {
                    for (ChunkKey var11 : (Iterable<ChunkKey>) (var8)) {
                        if (var9.contains(var11)) {
                            var12.add(var6.getName() + " & " + var7.getName());
                            break;
                        }
                    }
                }
            }
        }
        if (!var12.isEmpty()) {
            String var15 = String.join(", ", var12);
            Bukkit.getLogger()
                    .warning(
                            "⚠ StrikePractice >> Arenas share chunks: "
                                    + var15
                                    + ". Please separate the arenas or adjust corners to avoid tracking mistakes.");
        }
        var1.clear();
        var12.clear();
    }

    public Arena getArena(String var1) {
        return this.arenas.stream()
                .filter(var1x -> var1x.getName().equalsIgnoreCase(var1))
                .findFirst()
                .orElse(null);
    }

    public Arena getRandomArena(String var1) {
        return MapUtil.randomElement(this.getArenasByName(var1));
    }

    public Set<Arena> getArenasByName(String var1) {
        return this.findArenas(var1x -> var1x.withName(var1));
    }

    public Arena getRandomArenaForKit(Player var1, BattleKit var2) {
        return MapUtil.randomElement(this.getArenasForKit(var1, var2));
    }

    public Set<Arena> getArenasForKit(Player var1, BattleKit var2) {
        return this.findArenas(var2x -> var2x.kitForPlayer(var2, var1));
    }

    public Set<Arena> findArenas(Consumer<ArenasFilter.Builder> var1) {
        ArenasFilter.Builder var2 = ArenasFilter.builder();
        var1.accept(var2);
        return this.findArenas(var2);
    }

    public Set<Arena> findArenas(ArenasFilter.Builder var1) {
        return this.findArenas(var1.buildFilter());
    }

    public Set<Arena> findArenas(ArenasFilter var1) {
        if (var1 == null) {
            return Collections.emptySet();
        }
        BattleKit var2 = var1.getKit();
        boolean var3 =
                var2 != null
                        && this.kitsWithArenas.contains(var2.getName().toLowerCase(Locale.ROOT));
        Set var4 =
                this.arenas.stream()
                        .filter(var2x -> var1.matches(var2x, var3))
                        .collect(Collectors.toSet());
        if (var4.isEmpty() && var1.getKit() != null) {
            this.lastMissingKit = var1.getKit();
        }
        if (var1.getDebugPlayer() != null) {
            var1.getDebugPlayer()
                    .sendMessage(
                            ChatColor.GREEN
                                    + "Found "
                                    + var4.size()
                                    + " arenas matching the filter.");
        }
        return var4;
    }

    public void saveArenas() {
        SPDebugger.debug(() -> "Saving arenas");
        if (!this.arenas.isEmpty() || StrikePractice.hasArenasAndKits) {
            ArrayList var1 = new ArrayList();
            for (Arena var3 : this.arenas) {
                if (var3.getCenter() == null && var3.getLoc1() != null && var3.getLoc2() != null) {
                    var3.setCenter(
                            new Location(
                                    var3.getLoc1().getWorld(),
                                    (var3.getLoc1().getBlockX() + var3.getLoc2().getBlockX()) / 2.0,
                                    (var3.getLoc1().getBlockY() + var3.getLoc2().getBlockY() + 5)
                                            / 2.0,
                                    (var3.getLoc1().getBlockZ() + var3.getLoc2().getBlockZ())
                                            / 2.0));
                }
                if (var3.getLoc1() != null
                        && var3.getLoc2() != null
                        && var3.getCenter() != null
                        && var3.getCenter().getWorld() != null
                        && !var3.getName().contains(":")) {
                    var1.add(var3);
                }
            }
            this.arenaFile.getConfig().set("arenas", var1);
            this.arenaFile.save();
        }
    }

    public void refreshKitsWithArenas() {
        this.kitsWithArenas.clear();
        this.arenas.stream()
                .filter(var0 -> var0.getKits() != null)
                .filter(var0 -> !var0.isFFA() && !var0.isEventArena())
                .flatMap(var0 -> var0.getKits().stream())
                .map(var0 -> var0.toLowerCase(Locale.ROOT))
                .forEach(this.kitsWithArenas::add);
    }

    public ArenaFile getArenaFile() {
        return this.arenaFile;
    }

    public ChunkGenerator getChunkGenerator() {
        return this.chunkGenerator;
    }

    public BattleKit getLastMissingKit() {
        return this.lastMissingKit;
    }
}
