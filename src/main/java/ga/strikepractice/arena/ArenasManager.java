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

    public ArenasManager(StrikePractice plugin) {
        this.plugin = plugin;
        this.arenaFile = new ArenaFile(plugin);
        if (VersionUtil.IS_13_PLUS) {
            this.chunkGenerator = new EmptyChunkGeneratorNewer();
            Bukkit.getLogger().info("Using newer empty world generator!");
        } else {
            this.chunkGenerator = new EmptyChunkGeneratorOlder();
            Bukkit.getLogger().info("Using older empty world generator!");
        }
    }

    public void addArena(Arena arena) {
        this.arenas.add(arena);
        this.refreshKitsWithArenas();
    }

    public boolean removeArena(Arena arena) {
        boolean removed = this.arenas.remove(arena);
        if (removed) {
            this.refreshKitsWithArenas();
        }
        return removed;
    }

    public void initialize() {
        this.plugin.getLogger().info("Creating the arenas world...");
        WorldCreator worldCreator = new WorldCreator(this.plugin.getConfiguration().getString("arenas-world"))
                .type(WorldType.FLAT).environment(Environment.NORMAL).generateStructures(false);
        if (this.plugin.getConfiguration().getBoolean("empty-arenas-world")) {
            this.plugin.getLogger().warning(
                    "If you get an error like 'No key layers in MapLike...', set 'empty-arenas-world: false' (especially on 1.17+)");
            try {
                worldCreator.generator(this.chunkGenerator);
            } catch (Throwable failure) {
                this.plugin.getLogger().warning("Couldn't use empty chunk generator to generate arenas world:");
                failure.printStackTrace();
            }
        }
        World world = worldCreator.createWorld();
        world.setAutoSave(true);
        world.setPVP(true);
        world.setDifficulty(Difficulty.HARD);
        world.setSpawnFlags(this.plugin.getConfiguration().getBoolean("arenas-world-allow-monsters"),
                this.plugin.getConfiguration().getBoolean("arenas-world-allow-animals"));
        StrikePractice.stackArenasWorld = world.getName();
        DefaultArena.loadConfiguration(this.plugin);
        this.arenaFile.create();
        this.loadArenas();
        if (this.plugin.getConfiguration().getBoolean("remove-all-drops-on-startup")) {
            this.plugin.getLogger().info("Removing all drops from arenas...");
            for (Item item : world.getEntitiesByClass(Item.class)) {
                item.remove();
            }
            DefaultArena.removeArenaItems(this.arenas);
        }
        this.plugin.getLogger().info("Stacking arenas world...");
        int count = 0;
        int autostackArenasOnEnable = this.plugin.getConfiguration().getInt("autostack-arenas-on-enable");
        for (int index = 0; index < autostackArenasOnEnable; index++) {
            String copyName = world.getName() + "_" + ++count;
            this.plugin.getWorldManager().copyWorld(world, copyName);
        }
        if (!this.plugin.getConfiguration().getBoolean("build-fights-in-main-arenas-world")) {
            this.plugin.getLogger().info("Disabling main arenas world for build fights...");
            if (count > 0) {
                for (Arena arena : DefaultArena.getArenasInWorld(world, true)) {
                    arena.setUsing(true);
                }
            } else {
                Bukkit.getLogger()
                        .warning("Arenas-stacking is not enabled. Build arenas in main arenas world are used.");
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
                    .warning("StrikePractice >> Could not load arenas because arena file or config was null.");
        } else {
            this.arenas.clear();
            List<?> configuredArenas = this.arenaFile.getConfig().getList("arenas");
            if (configuredArenas != null) {
                for (Object configuredArena : configuredArenas) {
                    if (configuredArena instanceof Arena) {
                        DefaultArena defaultArena = (DefaultArena) configuredArena;
                        if (!defaultArena.getName().contains(":")) {
                            this.arenas.add(defaultArena);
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
        List<String> missingCorners = this.arenas.stream().filter(arena -> !arena.isCopy() && !arena.hasCornersSet())
                .map(Arena::getName).collect(Collectors.toList());
        if (missingCorners.isEmpty()) {
            return;
        }

        String arenaNames = String.join(", ", missingCorners);
        Bukkit.getLogger().warning("⚠ StrikePractice >> Arenas missing corners: " + arenaNames
                + ".\nPlease set arena corners so they fully function and to improve performance.\n⚠ WARNING: Arenas without corners might get forcibly DISABLED in future versions!");
    }

    private void warnOverlappingChunks() {
        HashMap<Arena, Set<ChunkKey>> chunksByArena = new HashMap<>();
        for (Arena arena : this.arenas) {
            if (arena instanceof DefaultArena) {
                Set<ChunkKey> chunks = ((DefaultArena) arena).getChunkKeys();
                if (chunks != null && !chunks.isEmpty()) {
                    chunksByArena.put(arena, chunks);
                }
            }
        }
        ArrayList<String> overlaps = new ArrayList<>();
        ArrayList<Arena> arenas = new ArrayList<>(chunksByArena.keySet());
        for (int index = 0; index < arenas.size(); index++) {
            for (int i = index + 1; i < arenas.size(); i++) {
                Arena arena = arenas.get(index);
                Arena otherArena = arenas.get(i);
                Set<ChunkKey> members = chunksByArena.get(arena);
                Set<ChunkKey> otherChunks = chunksByArena.get(otherArena);
                if (members != null && otherChunks != null) {
                    for (ChunkKey chunkKey : members) {
                        if (otherChunks.contains(chunkKey)) {
                            overlaps.add(arena.getName() + " & " + otherArena.getName());
                            break;
                        }
                    }
                }
            }
        }
        if (!overlaps.isEmpty()) {
            String arenaNames = String.join(", ", overlaps);
            Bukkit.getLogger().warning("⚠ StrikePractice >> Arenas share chunks: " + arenaNames
                    + ". Please separate the arenas or adjust corners to avoid tracking mistakes.");
        }
        chunksByArena.clear();
        overlaps.clear();
    }

    public Arena getArena(String arenaName) {
        return this.arenas.stream().filter(arena -> arena.getName().equalsIgnoreCase(arenaName))
                .findFirst().orElse(null);
    }

    public Arena getRandomArena(String arenaName) {
        return MapUtil.randomElement(this.getArenasByName(arenaName));
    }

    public Set<Arena> getArenasByName(String arenaName) {
        return this.findArenas(builder -> builder.withName(arenaName));
    }

    public Arena getRandomArenaForKit(Player player, BattleKit kit) {
        return MapUtil.randomElement(this.getArenasForKit(player, kit));
    }

    public Set<Arena> getArenasForKit(Player player, BattleKit kit) {
        return this.findArenas(builder -> builder.kitForPlayer(kit, player));
    }

    public Set<Arena> findArenas(Consumer<ArenasFilter.Builder> consumer) {
        ArenasFilter.Builder builder = ArenasFilter.builder();
        consumer.accept(builder);
        return this.findArenas(builder);
    }

    public Set<Arena> findArenas(ArenasFilter.Builder builder) {
        return this.findArenas(builder.buildFilter());
    }

    public Set<Arena> findArenas(ArenasFilter arenasFilter) {
        if (arenasFilter == null) {
            return Collections.emptySet();
        }
        BattleKit kit = arenasFilter.getKit();
        boolean hasKitArenas = kit != null && this.kitsWithArenas.contains(kit.getName().toLowerCase(Locale.ROOT));
        Set<Arena> members = this.arenas.stream().filter(arena -> arenasFilter.matches(arena, hasKitArenas))
                .collect(Collectors.toSet());
        if (members.isEmpty() && arenasFilter.getKit() != null) {
            this.lastMissingKit = arenasFilter.getKit();
        }
        if (arenasFilter.getDebugPlayer() != null) {
            arenasFilter.getDebugPlayer().sendMessage(ChatColor.GREEN + "Found " + members.size()
                    + " arenas matching the filter.");
        }
        return members;
    }

    public void saveArenas() {
        SPDebugger.debug(() -> "Saving arenas");
        if (!(!this.arenas.isEmpty() || StrikePractice.hasArenasAndKits)) {
            return;
        }

        ArrayList<Arena> serializedArenas = new ArrayList<>();
        for (Arena arena : this.arenas) {
            if (arena.getCenter() == null && arena.getLoc1() != null && arena.getLoc2() != null) {
                arena.setCenter(new Location(arena.getLoc1().getWorld(),
                        (arena.getLoc1().getBlockX() + arena.getLoc2().getBlockX()) / 2.0,
                        (arena.getLoc1().getBlockY() + arena.getLoc2().getBlockY() + 5) / 2.0,
                        (arena.getLoc1().getBlockZ() + arena.getLoc2().getBlockZ()) / 2.0));
            }
            if (arena.getLoc1() != null && arena.getLoc2() != null && arena.getCenter() != null
                    && arena.getCenter().getWorld() != null && !arena.getName().contains(":")) {
                serializedArenas.add(arena);
            }
        }
        this.arenaFile.getConfig().set("arenas", serializedArenas);
        this.arenaFile.save();
    }

    public void refreshKitsWithArenas() {
        this.kitsWithArenas.clear();
        this.arenas.stream().filter(arena -> arena.getKits() != null)
                .filter(candidateArena -> !candidateArena.isFFA() && !candidateArena.isEventArena())
                .flatMap(otherArena -> otherArena.getKits().stream())
                .map(kitName -> kitName.toLowerCase(Locale.ROOT)).forEach(this.kitsWithArenas::add);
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
