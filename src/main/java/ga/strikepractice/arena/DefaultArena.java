package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.reset.ArenaResetSystem;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.fights.other.FFAFight;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemFlagUtil;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.world.ChunkKey;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Explosive;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Vehicle;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@SerializableAs("Arena")
public class DefaultArena implements Arena, ConfigurationSerializable {
    private static final String[] EVENT_ARENA_SUFFIXES = new String[] {"brackets", "sumoevent", "koth"};

    private static final String RESET_ERROR_MSG =
            ChatColor.RED + "Failed to reset an arena. Check console for the error!";
    public static int maxBlockChangesPerTick = 2;
    public static boolean rollbackAlerts;
    private int customMaxChangesPerTick;
    private Location loc1;
    private Location loc2;
    private Location center;
    private Location corner1;
    private Location corner2;
    private String name;
    private String displayName;
    private ItemStack icon;
    private boolean build;
    private boolean ffa;
    private boolean enabled = true;
    private boolean copy;

    private List<String> kits = new ArrayList<>();

    private transient boolean using;
    private transient boolean rollingBack;
    private transient Fight currentFight;

    private transient Set<ChunkKey> chunks = new HashSet<>();

    private transient Arena parent;

    private final transient boolean removeDropsOnFightStart =
            StrikePractice.getInstance().getConfiguration().getBoolean("remove-drops-on-fight-start", true);

    public DefaultArena(String name) {
        this.name = name;
    }

    public DefaultArena(Map<String, Object> arenaData) {
        if ((arenaData != null) && (!arenaData.isEmpty())) {
            if (arenaData.containsKey("name") && arenaData.get("name") instanceof String) {
                this.name = (String) arenaData.get("name");
            }
            if (arenaData.containsKey("display-name") && arenaData.get("display-name") instanceof String) {
                this.displayName = CommonUtil.translateColors((String) arenaData.get("display-name"));
            }
            if (arenaData.containsKey("loc1") && arenaData.get("loc1") instanceof SerializableLocation) {
                this.loc1 = ((SerializableLocation) arenaData.get("loc1")).toLocation();
            }
            if (arenaData.containsKey("loc2") && arenaData.get("loc2") instanceof SerializableLocation) {
                this.loc2 = ((SerializableLocation) arenaData.get("loc2")).toLocation();
            }
            if (arenaData.containsKey("corner1") && arenaData.get("corner1") instanceof SerializableLocation) {
                this.corner1 = ((SerializableLocation) arenaData.get("corner1")).toLocation();
            }
            if (arenaData.containsKey("corner2") && arenaData.get("corner2") instanceof SerializableLocation) {
                this.corner2 = ((SerializableLocation) arenaData.get("corner2")).toLocation();
            }
            if (arenaData.containsKey("center") && arenaData.get("center") instanceof SerializableLocation) {
                this.center = ((SerializableLocation) arenaData.get("center")).toLocation();
            }
            if (arenaData.containsKey("build") && arenaData.get("build") instanceof Boolean) {
                this.build = (Boolean) arenaData.get("build");
            }
            if (arenaData.containsKey("ffa") && arenaData.get("ffa") instanceof Boolean) {
                this.ffa = (Boolean) arenaData.get("ffa");
            }
            if (arenaData.containsKey("enabled") && arenaData.get("enabled") instanceof Boolean) {
                this.enabled = (Boolean) arenaData.get("enabled");
            }
            if (arenaData.containsKey("kits") && arenaData.get("kits") instanceof List) {
                for (Object kitNameValue : (List) arenaData.get("kits")) {
                    if (kitNameValue instanceof String) {
                        String lowerCase = ((String) kitNameValue).toLowerCase();
                        if (!this.kits.contains(lowerCase)) {
                            this.kits.add(lowerCase);
                        }
                    }
                }
            }
            if (arenaData.get("icon") instanceof ItemStack) {
                this.icon = (ItemStack) arenaData.get("icon");
                ItemFlagUtil.hideAllFlags(this.icon);
            }
            if (this.displayName == null) {
                this.displayName = ChatColor.YELLOW + this.name.replaceAll("[0-9]", "");
                if (ChatColor.stripColor(this.displayName).isEmpty()) {
                    this.displayName = ChatColor.YELLOW + this.name;
                }
            }
            StrikePractice plugin = StrikePractice.getInstance();
            if (plugin.getConfiguration().getBoolean("no-arenas-in-default-world")) {
                String name = (Bukkit.getWorlds().get(0)).getName();
                if (this.loc1 != null && (this.loc1.getWorld() == null
                        || this.loc1.getWorld().getName().equals(name))) {
                    this.loc1.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                }
                if (this.loc2 != null && (this.loc2.getWorld() == null
                        || this.loc2.getWorld().getName().equals(name))) {
                    this.loc2.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                }
                if (this.center != null && (this.center.getWorld() == null
                        || this.center.getWorld().getName().equals(name))) {
                    this.center.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                }
                if (this.corner1 != null && (this.corner1.getWorld() == null
                        || this.corner1.getWorld().getName().equals(name))) {
                    this.corner1.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                }
                if (this.corner2 != null && (this.corner2.getWorld() == null
                        || this.corner2.getWorld().getName().equals(name))) {
                    this.corner2.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                }
            }
            if (this.name.toLowerCase().contains("brackets")) {
                this.customMaxChangesPerTick = 20;
            }
            try {
                this.calculateChunks();
            } catch (Exception failure) {
                SPDebugger.debug(() -> "Failed to pre-calculate chunk locations for arena " + this.name
                        + ". This may cause performance issues when fights are in this arena. Error: "
                        + failure.getMessage());
            }
        }
    }

    public static Arena copyArena(Arena parent, World world, String copyName) {
        try {
            DefaultArena defaultArena = new DefaultArena(copyName);
            defaultArena.copy = true;
            defaultArena.parent = parent;
            defaultArena.enabled = parent.isEnabled();
            Location loc1 = parent.getLoc1().clone();
            loc1.setWorld(world);
            defaultArena.setLoc1(loc1);
            if (parent.getCorner1() != null) {
                Location corner1 = parent.getCorner1().clone();
                corner1.setWorld(world);
                defaultArena.setCorner1(corner1);
            }
            if (parent.getCorner2() != null) {
                Location corner2 = parent.getCorner2().clone();
                corner2.setWorld(world);
                defaultArena.setCorner2(corner2);
            }
            defaultArena.setCustomMaxChangesPerTick(parent.getCustomMaxChangesPerTick());
            Location loc2 = parent.getLoc2().clone();
            loc2.setWorld(world);
            defaultArena.setLoc2(loc2);
            defaultArena.setBuild(parent.isBuild());
            Location center = parent.getCenter().clone();
            center.setWorld(world);
            defaultArena.setCenter(center);
            defaultArena.setFFA(parent.isFFA());
            defaultArena.setKits(parent.getKits());
            defaultArena.setIcon(parent.getIcon());
            Location copyCenter = defaultArena.getCenter();
            defaultArena.setDisplayName(parent.getDisplayName());
            if (world != null && defaultArena.getCenter() != null
                    && defaultArena.getLoc1() != null && defaultArena.getLoc2() != null
                    && defaultArena.getCenter().getWorld().getName().equals(world.getName())
                    && defaultArena.getLoc1().getWorld().getName().equals(world.getName())
                    && defaultArena.getLoc1().getWorld().getName().equals(world.getName()) && copyCenter != null
                    && copyCenter.getWorld() != null && Bukkit.getWorld(copyCenter.getWorld().getName()) != null) {
                defaultArena.calculateChunks();
                return defaultArena;
            }
            return null;
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to copy an arena");
            failure.printStackTrace();
            return null;
        }
    }

    public static Set<Arena> getArenasInWorld(World world, boolean buildOnly) {
        HashSet<Arena> arenas = new HashSet<>();
        for (Arena arena : StrikePractice.getInstance().getArenasManager().getArenas()) {
            if (arena.getCenter() != null && arena.getLoc1() != null
                    && arena.getLoc2() != null && arena.getCenter().getWorld() != null
                    && arena.getCenter().getWorld().getName().equals(world.getName())
                    && (buildOnly && arena.isBuild() || !buildOnly && !arena.isBuild())) {
                arenas.add(arena);
            }
        }
        return arenas;
    }

    public static Arena deserialize(Map<String, Object> arenaData) {
        return new DefaultArena(arenaData);
    }

    public static Arena calculateChangesPerTick(Map<String, Object> arenaData) {
        return new DefaultArena(arenaData);
    }

    public static void sendNoArenasMessage(Player player) {
        StrikePractice.getInstance().sendMessage(player, "no-arenas-found");
        if (!PermissionsManager.hasPermission(player, Permission.ADMIN)) {
            return;
        }

        boolean foundArena = false;
        boolean foundAvailableArena = false;
        for (Arena arena : StrikePractice.getInstance().getArenasManager().getArenas()) {
            if (arena.isBuild()) {
                foundArena = true;
            } else {
                foundAvailableArena = true;
            }
        }
        if (!foundArena) {
            player.sendMessage(ChatColor.RED + "Hint: There are no build arenas! Use /arena build <arena name>.");
        }
        if (!foundAvailableArena) {
            player.sendMessage(ChatColor.RED + "Hint: There are no non-build arenas!");
        }
    }

    public static void loadConfiguration(StrikePractice plugin) {
        maxBlockChangesPerTick = plugin.getConfiguration().getInt("max-block-changes-per-tick-per-arena");
    }

    public static void removeArenaItems(Collection<Arena> arenas) {
        for (Arena arena : arenas) {
            try {
                arena.removeItems();
            } catch (Exception failure) {
                Bukkit.getLogger().warning("Failed to remove items for arena " + arena.getName()
                        + ". Error: " + failure.getMessage());
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap<String, Object> serialized = new HashMap<>();
        StrikePractice plugin = StrikePractice.getInstance();
        if (plugin.getConfiguration().getBoolean("no-arenas-in-default-world")) {
            String name = (Bukkit.getWorlds().get(0)).getName();
            if (this.loc1 != null && (this.loc1.getWorld() == null
                    || this.loc1.getWorld().getName().equals(name))) {
                this.loc1.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
            if (this.loc2 != null && (this.loc2.getWorld() == null
                    || this.loc2.getWorld().getName().equals(name))) {
                this.loc2.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
            if (this.center != null && (this.center.getWorld() == null
                    || this.center.getWorld().getName().equals(name))) {
                this.center.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
            if (this.corner1 != null && (this.corner1.getWorld() == null
                    || this.corner1.getWorld().getName().equals(name))) {
                this.corner1.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
            if (this.corner2 != null && (this.corner2.getWorld() == null
                    || this.corner2.getWorld().getName().equals(name))) {
                this.corner2.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
        }
        serialized.put("name", this.name);
        serialized.put("display-name", this.displayName);
        serialized.put("loc1", new SerializableLocation(this.loc1));
        serialized.put("loc2", new SerializableLocation(this.loc2));
        serialized.put("center", new SerializableLocation(this.center));
        serialized.put("icon", this.getIcon());
        if (!this.enabled) {
            serialized.put("enabled", false);
        }
        if (this.build) {
            serialized.put("build", this.build);
        }
        if (this.ffa) {
            serialized.put("ffa", this.ffa);
        }
        if (!this.kits.isEmpty()) {
            serialized.put("kits", new ArrayList<>(new HashSet<>(this.kits)));
        }
        if (this.corner1 != null) {
            serialized.put("corner1", new SerializableLocation(this.corner1));
        }
        if (this.corner2 != null) {
            serialized.put("corner2", new SerializableLocation(this.corner2));
        }
        return serialized;
    }

    @Override
    public void saveForStrikePractice() {
        StrikePractice.getInstance().getArenasManager().addArena(this);
    }

    @Override
    public boolean removeFromStrikePractice() {
        StrikePractice plugin = StrikePractice.getInstance();
        return plugin.getArenasManager().removeArena(this);
    }

    @Override
    public boolean canRollback() {
        return true;
    }

    @Override
    public ItemStack getIcon() {
        if (this.icon == null) {
            if (this.build) {
                this.icon = new ItemStack(Material.LAVA_BUCKET);
            }
            if (this.icon == null) {
                this.icon = new ItemStack(Material.WOOL);
            }
        }
        ItemMeta meta = this.icon.getItemMeta();
        if (!meta.hasDisplayName()) {
            meta.setDisplayName(this.getDisplayName());
            this.icon.setItemMeta(meta);
        }
        return this.icon;
    }

    @Override
    public void setIcon(ItemStack icon) {
        this.icon = icon;
    }

    @Override
    public void rollbackArena(Fight fight) {
        StrikePractice.getInstance().getArenaEntityTracker().removeEntities(this.name);
        this.removeItems();
        if (fight instanceof BestOfFight && ((BestOfFight) fight).isBreakTime()
                && fight.getKit().isNoBestOfRollback()) {
            SPDebugger.trace("Not rolling back arena " + this.name
                    + " because it's a best of fight in break time and no-best-of-rollback is enabled.");
        } else if (this.build && !fight.getBlockChangesMap().isEmpty()) {
            this.onRollbackStart();
            if (StrikePractice.disabling) {
                this.quickRollback();
            } else {
                try {
                    int changesPerTick = this.calculateChangesPerTick(fight);
                    ArrayList<DefaultCachedBlockChange> changes = new ArrayList<>(fight.getBlockChangesMap().values());
                    changes.sort(Comparator.comparingDouble(DefaultCachedBlockChange::getY));
                    ArenaResetSystem.ResetTask resetTask = new ArenaResetSystem.ResetTask(this,
                            changesPerTick, changes.iterator(), this::onRollbackComplete);
                    StrikePractice.getInstance().getArenaResetSystem().scheduleReset(resetTask);
                } catch (Exception failure) {
                    Bukkit.getLogger().warning("An error occurred while resetting "
                            + this.name + " arena (#2). Resetting all at once, expect little lag.");
                    this.quickRollback();
                    failure.printStackTrace();
                    for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                        if (PermissionsManager.hasPermission(onlinePlayer, Permission.ADMIN)) {
                            onlinePlayer.sendMessage(RESET_ERROR_MSG);
                        }
                    }
                    this.onRollbackComplete();
                }
            }
        } else {
            this.setRollingBack(false);
        }
    }

    @Override
    public void quickRollback() {
        Fight fight = this.getCurrentFight();
        if (!(fight != null && fight.getKit() != null)) {
            return;
        }

        if (!this.build) {
            this.setRollingBack(false);
        } else {
            try {
                this.onRollbackStart();
                for (CachedBlockChange cachedBlockChange : fight.getBlockChangesMap().values()) {
                    cachedBlockChange.reset();
                    Block block = cachedBlockChange.getLocation().getBlock();
                    block.removeMetadata("StrikePracticePlacedInFight", StrikePractice.getInstance());
                    block.removeMetadata("StrikePracticePlacedInFightNonBreakableBlock",
                            StrikePractice.getInstance());
                }
                fight.clearBlockChanges();
                this.onRollbackComplete();
            } catch (Exception failure) {
                failure.printStackTrace();
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (PermissionsManager.hasPermission(onlinePlayer, Permission.ADMIN)) {
                        onlinePlayer.sendMessage(RESET_ERROR_MSG);
                    }
                }
            }
        }
    }

    private void onRollbackStart() {
        this.rollingBack = true;
        int size = this.currentFight == null ? 0 : this.currentFight.getBlockChangesMap().size();
        if (!rollbackAlerts) {
            return;
        }

        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasMetadata("StrikePracticeRollbackRateAlerts")) {
                onlinePlayer.sendMessage(CommonUtil.translateColors(StrikePractice.getInstance()
                        .getConfiguration().getString("prefix")) + ChatColor.GRAY
                        + "Rolling back the arena '" + this.name + "' (blocks to change: " + size
                        + ") (resetting " + ArenaResetSystem.getActiveResetCount() + " arenas concurrently)");
            }
        }
    }

    private void onRollbackComplete() {
        this.setRollingBack(false);
        StrikePractice plugin = StrikePractice.getInstance();
        ArenaChunkTicketManager arenaChunkTicketManager = plugin.getArenaChunkTicketManager();
        arenaChunkTicketManager.removeTickets(this.name, this.chunks);
        if (!rollbackAlerts) {
            return;
        }

        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasMetadata("StrikePracticeRollbackRateAlerts")) {
                onlinePlayer.sendMessage(CommonUtil.translateColors(StrikePractice.getInstance()
                        .getConfiguration().getString("prefix")) + ChatColor.GRAY + "The arena '" + this.name
                        + "' has been rolled back. Arenas resetting: " + ArenaResetSystem.getActiveResetCount());
            }
        }
    }

    @Override
    public void setUsing(boolean using, Fight currentFight) {
        if (!using) {
            if (this.getCurrentFight().getKit().isBuild()) {
                this.rollbackArena(this.getCurrentFight());
            } else {
                this.setRollingBack(false);
            }
        } else {
            this.currentFight = currentFight;
        }
        if (this.removeDropsOnFightStart || !using) {
            this.sendNoArenasMessage(true);
        }
        this.using = using;
        if (!(currentFight != null && this.build)) {
            return;
        }

        this.currentFight = currentFight;
        this.setRollingBack(true);
        StrikePractice plugin = StrikePractice.getInstance();
        ArenaChunkTicketManager arenaChunkTicketManager = plugin.getArenaChunkTicketManager();
        arenaChunkTicketManager.addTickets(this.name, this.chunks);
        if (currentFight instanceof BestOfFight && ((BestOfFight) currentFight).isBreakTime()) {
            SPDebugger.debug("Not saving arena blocks of " + this.name + " during best of reset");
        } else {
            StrikePractice.getInstance().getArenaResetSystem().onFightStart(this);
        }
    }

    @Override
    public boolean isUsing() {
        return this.using;
    }

    @Override
    public boolean isBuild() {
        return this.build;
    }

    @Override
    public boolean isFFA() {
        return this.ffa;
    }

    @Override
    public boolean isEventArena() {
        for (String suffix : EVENT_ARENA_SUFFIXES) {
            if (this.getName().endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void setFFA(boolean ffa) {
        this.ffa = ffa;
    }

    @Override
    public boolean needsRollback() {
        return this.rollingBack || ArenaResetSystem.isResetting(this);
    }

    @Override
    public void setBuild(boolean build) {
        this.build = build;
    }

    @Override
    public Location getLoc1() {
        return this.loc1;
    }

    @Override
    public Location getLoc2() {
        return this.loc2;
    }

    @Override
    public Location getCenter() {
        return this.center;
    }

    @Override
    public boolean hasWall() {
        return false;
    }

    @Override
    public List<String> getKits() {
        return this.kits;
    }

    @Override
    public void setKits(List<String> kitNames) {
        this.kits = kitNames;
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public boolean isCopy() {
        return this.copy;
    }

    @Override
    public Arena getParent() {
        return this.parent;
    }

    @Override
    public String getOriginalName() {
        return this.name.substring(this.name.lastIndexOf(":") + 1);
    }

    @Override
    public String getDisplayName() {
        return this.displayName != null ? this.displayName : this.name;
    }

    @Override
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public void setCenter(Location center) {
        this.center = center;
        this.calculateChunks();
    }

    @Override
    public Fight getCurrentFight() {
        return this.currentFight;
    }

    @Override
    public void setCorner1(Location corner1) {
        this.corner1 = corner1;
        this.calculateChunks();
    }

    @Override
    public void setCorner2(Location corner2) {
        this.corner2 = corner2;
        this.calculateChunks();
    }

    @Override
    public void setCurrentFight(Fight currentFight) {
        this.currentFight = currentFight;
    }

    @Override
    public int getCustomMaxChangesPerTick() {
        return this.customMaxChangesPerTick;
    }

    @Override
    public void setCustomMaxChangesPerTick(int customMaxChangesPerTick) {
        this.customMaxChangesPerTick = customMaxChangesPerTick;
    }

    @Override
    public void sendPossibleWrongWorldInfo(Player player) {
        if (this.loc1 != null && this.loc2 != null && this.center != null
                && this.corner1 != null && this.corner2 != null
                && hasDifferentWorlds(this.loc1, this.loc2, this.center, this.corner1, this.corner2)) {
            this.warnMismatchedWorlds(player);
            player.sendMessage(ChatColor.RED + "Corner1: " + this.corner1.getWorld().getName());
            player.sendMessage(ChatColor.RED + "Corner2: " + this.corner2.getWorld().getName());
        } else if (this.loc1 != null && this.loc2 != null && this.center != null
                && hasDifferentWorlds(this.loc1, this.loc2, this.center)) {
            this.warnMismatchedWorlds(player);
        }
    }

    private void warnMismatchedWorlds(Player player) {
        player.sendMessage(ChatColor.RED + "" + ChatColor.BOLD
                + "WARNING! All locations are not in the same world!");
        player.sendMessage(ChatColor.RED + "Position1: " + this.loc1.getWorld().getName());
        player.sendMessage(ChatColor.RED + "Position2: " + this.loc2.getWorld().getName());
        player.sendMessage(ChatColor.RED + "Center: " + this.center.getWorld().getName());
    }

    @Override
    public void removeItems() {
        this.sendNoArenasMessage(false);
    }

    private void calculateChunks() {
        if (this.corner1 != null && this.corner2 != null) {
            this.chunks = LocationUtil.getChunksInRegion(this.corner1.getWorld(), this.corner1.getBlockX(),
                    this.corner1.getBlockZ(), this.corner2.getBlockX(), this.corner2.getBlockZ());
        } else if (this.center != null) {
            this.chunks = new HashSet<>();
            Chunk chunk = this.getCenter().getChunk();
            int diameter = 10;
            for (int index = 0; index < diameter; index++) {
                for (int i = 0; i < diameter; i++) {
                    int radius = diameter / 2;
                    int chunkX = chunk.getX() + index - radius;
                    int chunkZ = chunk.getZ() + i - radius;
                    ChunkKey chunkKey = new ChunkKey(this.getCenter().getWorld(), chunkX, chunkZ);
                    this.chunks.add(chunkKey);
                }
            }
        } else {
            this.chunks = Collections.emptySet();
        }
    }

    public boolean containsChunk(Chunk chunk) {
        return this.chunks.contains(ChunkKey.of(chunk));
    }

    private void sendNoArenasMessage(boolean loadedOnly) {
        for (ChunkKey chunkKey : this.chunks) {
            Chunk chunk = loadedOnly ? chunkKey.getChunkIfLoaded() : chunkKey.getChunk();
            if (chunk != null) {
                if (!chunk.isLoaded() && !loadedOnly) {
                    chunk.load();
                }
                if (chunk.isLoaded()) {
                    for (Entity entity : chunk.getEntities()) {
                        if (SPDebugger.getTRACE()) {
                            SPDebugger.trace("Saw entity " + entity.getType().name()
                                    + " at " + entity.getLocation().toString());
                        }
                        if (entity instanceof Item || entity instanceof EnderCrystal
                                || entity instanceof Explosive || entity instanceof Vehicle
                                || entity instanceof Projectile || entity instanceof FallingBlock) {
                            entity.remove();
                            if (SPDebugger.getTRACE()) {
                                SPDebugger.trace("Removed entity " + entity.getType().name()
                                        + " at " + entity.getLocation().toString());
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void setLoc1(Location loc1) {
        this.loc1 = loc1;
    }

    @Override
    public void setLoc2(Location loc2) {
        this.loc2 = loc2;
    }

    @Override
    public Location getCorner1() {
        return this.corner1;
    }

    @Override
    public Location getCorner2() {
        return this.corner2;
    }

    @Override
    public boolean hasCornersSet() {
        return this.corner1 != null && this.corner2 != null;
    }

    @Override
    public void setUsing(boolean using) {
        this.using = using;
    }

    private int calculateChangesPerTick(Fight fight) {
        boolean isBestOfFight = fight instanceof BestOfFight && ((BestOfFight) fight).isBreakTime();
        int changesPerTick;
        if (this.customMaxChangesPerTick > 0) {
            changesPerTick = this.customMaxChangesPerTick;
        } else {
            if (maxBlockChangesPerTick <= 0) {
                maxBlockChangesPerTick = 2;
                Bukkit.getLogger().warning("max-block-changes-per-tick-per-arena config value is 0. Using 2!");
            }
            changesPerTick = maxBlockChangesPerTick;
        }
        if (isBestOfFight) {
            int availableTicks = Math.max(1, BestOf.getTicksBeforeNextRound() - 1);
            changesPerTick = fight.getBlockChangesMap().size() / availableTicks;
            if (changesPerTick * 3 > maxBlockChangesPerTick) {
                changesPerTick = maxBlockChangesPerTick * 3;
            }
        }
        if (changesPerTick < maxBlockChangesPerTick) {
            changesPerTick = maxBlockChangesPerTick;
        }
        if (this.isFFA() || fight instanceof FFAFight && changesPerTick < 30) {
            changesPerTick = 30;
        }
        return changesPerTick;
    }

    private void setRollingBack(boolean rollingBack) {
        this.rollingBack = rollingBack;
    }

    private static boolean hasDifferentWorlds(Location... locations) {
        if (locations.length == 0) {
            return false;
        }
        World world = locations[0].getWorld();
        for (Location location : locations) {
            if (location.getWorld() != world) {
                return true;
            }
        }
        return false;
    }

    public Set<ChunkKey> getChunkKeys() {
        return this.chunks;
    }
}
