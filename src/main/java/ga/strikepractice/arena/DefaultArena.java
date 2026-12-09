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

    private static final String[] EVENT_ARENA_SUFFIXES =
            new String[] {"brackets", "sumoevent", "koth"};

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
            StrikePractice.getInstance()
                    .getConfiguration()
                    .getBoolean("remove-drops-on-fight-start", true);

    public DefaultArena(String var1) {
        this.name = var1;
    }

    public DefaultArena(Map<String, Object> var1) {
        if (var1 != null) {
            if (!var1.isEmpty()) {
                if (var1.containsKey("name") && var1.get("name") instanceof String) {
                    this.name = (String) var1.get("name");
                }
                if (var1.containsKey("display-name")
                        && var1.get("display-name") instanceof String) {
                    this.displayName =
                            CommonUtil.translateColors((String) var1.get("display-name"));
                }
                if (var1.containsKey("loc1") && var1.get("loc1") instanceof SerializableLocation) {
                    this.loc1 = ((SerializableLocation) var1.get("loc1")).toLocation();
                }
                if (var1.containsKey("loc2") && var1.get("loc2") instanceof SerializableLocation) {
                    this.loc2 = ((SerializableLocation) var1.get("loc2")).toLocation();
                }
                if (var1.containsKey("corner1")
                        && var1.get("corner1") instanceof SerializableLocation) {
                    this.corner1 = ((SerializableLocation) var1.get("corner1")).toLocation();
                }
                if (var1.containsKey("corner2")
                        && var1.get("corner2") instanceof SerializableLocation) {
                    this.corner2 = ((SerializableLocation) var1.get("corner2")).toLocation();
                }
                if (var1.containsKey("center")
                        && var1.get("center") instanceof SerializableLocation) {
                    this.center = ((SerializableLocation) var1.get("center")).toLocation();
                }
                if (var1.containsKey("build") && var1.get("build") instanceof Boolean) {
                    this.build = (Boolean) var1.get("build");
                }
                if (var1.containsKey("ffa") && var1.get("ffa") instanceof Boolean) {
                    this.ffa = (Boolean) var1.get("ffa");
                }
                if (var1.containsKey("enabled") && var1.get("enabled") instanceof Boolean) {
                    this.enabled = (Boolean) var1.get("enabled");
                }
                if (var1.containsKey("kits") && var1.get("kits") instanceof List) {
                    for (Object var3 : (List) var1.get("kits")) {
                        if (var3 instanceof String) {
                            String var4 = ((String) var3).toLowerCase();
                            if (!this.kits.contains(var4)) {
                                this.kits.add(var4);
                            }
                        }
                    }
                }
                if (var1.get("icon") instanceof ItemStack) {
                    this.icon = (ItemStack) var1.get("icon");
                    ItemFlagUtil.hideAllFlags(this.icon);
                }
                if (this.displayName == null) {
                    this.displayName = ChatColor.YELLOW + this.name.replaceAll("[0-9]", "");
                    if (ChatColor.stripColor(this.displayName).isEmpty()) {
                        this.displayName = ChatColor.YELLOW + this.name;
                    }
                }
                StrikePractice var6 = StrikePractice.getInstance();
                if (var6.getConfiguration().getBoolean("no-arenas-in-default-world")) {
                    String var7 = ((World) Bukkit.getWorlds().get(0)).getName();
                    if (this.loc1 != null
                            && (this.loc1.getWorld() == null
                                    || this.loc1.getWorld().getName().equals(var7))) {
                        this.loc1.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                    }
                    if (this.loc2 != null
                            && (this.loc2.getWorld() == null
                                    || this.loc2.getWorld().getName().equals(var7))) {
                        this.loc2.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                    }
                    if (this.center != null
                            && (this.center.getWorld() == null
                                    || this.center.getWorld().getName().equals(var7))) {
                        this.center.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                    }
                    if (this.corner1 != null
                            && (this.corner1.getWorld() == null
                                    || this.corner1.getWorld().getName().equals(var7))) {
                        this.corner1.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                    }
                    if (this.corner2 != null
                            && (this.corner2.getWorld() == null
                                    || this.corner2.getWorld().getName().equals(var7))) {
                        this.corner2.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
                    }
                }
                if (this.name.toLowerCase().contains("brackets")) {
                    this.customMaxChangesPerTick = 20;
                }
                try {
                    this.calculateChunks();
                } catch (Exception var5) {
                    SPDebugger.debug(
                            () ->
                                    "Failed to pre-calculate chunk locations for arena "
                                            + this.name
                                            + ". This may cause performance issues when fights are in this arena. Error: "
                                            + var5.getMessage());
                }
            }
        }
    }

    public static Arena copyArena(Arena var0, World var1, String var2) {
        try {
            DefaultArena var3 = new DefaultArena(var2);
            var3.copy = true;
            var3.parent = var0;
            var3.enabled = var0.isEnabled();
            Location var4 = var0.getLoc1().clone();
            var4.setWorld(var1);
            var3.setLoc1(var4);
            if (var0.getCorner1() != null) {
                Location var5 = var0.getCorner1().clone();
                var5.setWorld(var1);
                var3.setCorner1(var5);
            }
            if (var0.getCorner2() != null) {
                Location var9 = var0.getCorner2().clone();
                var9.setWorld(var1);
                var3.setCorner2(var9);
            }
            var3.setCustomMaxChangesPerTick(var0.getCustomMaxChangesPerTick());
            Location var10 = var0.getLoc2().clone();
            var10.setWorld(var1);
            var3.setLoc2(var10);
            var3.setBuild(var0.isBuild());
            Location var6 = var0.getCenter().clone();
            var6.setWorld(var1);
            var3.setCenter(var6);
            var3.setFFA(var0.isFFA());
            var3.setKits(var0.getKits());
            var3.setIcon(var0.getIcon());
            Location var7 = var3.getCenter();
            var3.setDisplayName(var0.getDisplayName());
            if (var1 != null
                    && var3.getCenter() != null
                    && var3.getLoc1() != null
                    && var3.getLoc2() != null
                    && var3.getCenter().getWorld().getName().equals(var1.getName())
                    && var3.getLoc1().getWorld().getName().equals(var1.getName())
                    && var3.getLoc1().getWorld().getName().equals(var1.getName())
                    && var7 != null
                    && var7.getWorld() != null
                    && Bukkit.getWorld(var7.getWorld().getName()) != null) {
                var3.calculateChunks();
                return var3;
            } else {
                return null;
            }
        } catch (Exception var8) {
            Bukkit.getLogger().warning("Failed to copy an arena");
            var8.printStackTrace();
            return null;
        }
    }

    public static Set<Arena> getArenasInWorld(World var0, boolean var1) {
        HashSet var2 = new HashSet();
        for (Arena var4 : StrikePractice.getInstance().getArenasManager().getArenas()) {
            if (var4.getCenter() != null
                    && var4.getLoc1() != null
                    && var4.getLoc2() != null
                    && var4.getCenter().getWorld() != null
                    && var4.getCenter().getWorld().getName().equals(var0.getName())
                    && (var1 && var4.isBuild() || !var1 && !var4.isBuild())) {
                var2.add(var4);
            }
        }
        return var2;
    }

    public static Arena deserialize(Map<String, Object> var0) {
        return new DefaultArena(var0);
    }

    public static Arena calculateChangesPerTick(Map<String, Object> var0) {
        return new DefaultArena(var0);
    }

    public static void sendNoArenasMessage(Player var0) {
        StrikePractice.getInstance().sendMessage(var0, "no-arenas-found");
        if (PermissionsManager.hasPermission(var0, Permission.ADMIN)) {
            boolean var1 = false;
            boolean var2 = false;
            for (Arena var4 : StrikePractice.getInstance().getArenasManager().getArenas()) {
                if (var4.isBuild()) {
                    var1 = true;
                } else {
                    var2 = true;
                }
            }
            if (!var1) {
                var0.sendMessage(
                        ChatColor.RED
                                + "Hint: There are no build arenas! Use /arena build <arena name>.");
            }
            if (!var2) {
                var0.sendMessage(ChatColor.RED + "Hint: There are no non-build arenas!");
            }
        }
    }

    public static void loadConfiguration(StrikePractice var0) {
        maxBlockChangesPerTick =
                var0.getConfiguration().getInt("max-block-changes-per-tick-per-arena");
    }

    public static void removeArenaItems(Collection<Arena> var0) {
        for (Arena var2 : var0) {
            try {
                var2.removeItems();
            } catch (Exception var4) {
                Bukkit.getLogger()
                        .warning(
                                "Failed to remove items for arena "
                                        + var2.getName()
                                        + ". Error: "
                                        + var4.getMessage());
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        StrikePractice var2 = StrikePractice.getInstance();
        if (var2.getConfiguration().getBoolean("no-arenas-in-default-world")) {
            String var3 = ((World) Bukkit.getWorlds().get(0)).getName();
            if (this.loc1 != null
                    && (this.loc1.getWorld() == null
                            || this.loc1.getWorld().getName().equals(var3))) {
                this.loc1.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
            if (this.loc2 != null
                    && (this.loc2.getWorld() == null
                            || this.loc2.getWorld().getName().equals(var3))) {
                this.loc2.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
            if (this.center != null
                    && (this.center.getWorld() == null
                            || this.center.getWorld().getName().equals(var3))) {
                this.center.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
            if (this.corner1 != null
                    && (this.corner1.getWorld() == null
                            || this.corner1.getWorld().getName().equals(var3))) {
                this.corner1.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
            if (this.corner2 != null
                    && (this.corner2.getWorld() == null
                            || this.corner2.getWorld().getName().equals(var3))) {
                this.corner2.setWorld(Bukkit.getWorld(StrikePractice.stackArenasWorld));
            }
        }
        var1.put("name", this.name);
        var1.put("display-name", this.displayName);
        var1.put("loc1", new SerializableLocation(this.loc1));
        var1.put("loc2", new SerializableLocation(this.loc2));
        var1.put("center", new SerializableLocation(this.center));
        var1.put("icon", this.getIcon());
        if (!this.enabled) {
            var1.put("enabled", false);
        }
        if (this.build) {
            var1.put("build", this.build);
        }
        if (this.ffa) {
            var1.put("ffa", this.ffa);
        }
        if (!this.kits.isEmpty()) {
            var1.put("kits", new ArrayList<>(new HashSet<>(this.kits)));
        }
        if (this.corner1 != null) {
            var1.put("corner1", new SerializableLocation(this.corner1));
        }
        if (this.corner2 != null) {
            var1.put("corner2", new SerializableLocation(this.corner2));
        }
        return var1;
    }

    @Override
    public void saveForStrikePractice() {
        StrikePractice.getInstance().getArenasManager().addArena(this);
    }

    @Override
    public boolean removeFromStrikePractice() {
        StrikePractice var1 = StrikePractice.getInstance();
        return var1.getArenasManager().removeArena(this);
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
        ItemMeta var1 = this.icon.getItemMeta();
        if (!var1.hasDisplayName()) {
            var1.setDisplayName(this.getDisplayName());
            this.icon.setItemMeta(var1);
        }
        return this.icon;
    }

    @Override
    public void setIcon(ItemStack var1) {
        this.icon = var1;
    }

    @Override
    public void rollbackArena(Fight var1) {
        StrikePractice.getInstance().getArenaEntityTracker().removeEntities(this.name);
        this.removeItems();
        if (var1 instanceof BestOfFight
                && ((BestOfFight) var1).isBreakTime()
                && var1.getKit().isNoBestOfRollback()) {
            SPDebugger.trace(
                    "Not rolling back arena "
                            + this.name
                            + " because it's a best of fight in break time and no-best-of-rollback is enabled.");
        } else if (this.build && !var1.getBlockChangesMap().isEmpty()) {
            this.onRollbackStart();
            if (StrikePractice.disabling) {
                this.quickRollback();
            } else {
                try {
                    int var2 = this.calculateChangesPerTick(var1);
                    ArrayList var6 = new ArrayList<>(var1.getBlockChangesMap().values());
                    var6.sort(Comparator.comparingDouble(DefaultCachedBlockChange::getY));
                    ArenaResetSystem.ResetTask var7 =
                            new ArenaResetSystem.ResetTask(
                                    this, var2, var6.iterator(), this::onRollbackComplete);
                    StrikePractice.getInstance().getArenaResetSystem().scheduleReset(var7);
                } catch (Exception var5) {
                    Bukkit.getLogger()
                            .warning(
                                    "An error occurred while resetting "
                                            + this.name
                                            + " arena (#2). Resetting all at once, expect little lag.");
                    this.quickRollback();
                    var5.printStackTrace();
                    for (Player var4 : Bukkit.getOnlinePlayers()) {
                        if (PermissionsManager.hasPermission(var4, Permission.ADMIN)) {
                            var4.sendMessage(RESET_ERROR_MSG);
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
        Fight var1 = this.getCurrentFight();
        if (var1 != null && var1.getKit() != null) {
            if (!this.build) {
                this.setRollingBack(false);
            } else {
                try {
                    this.onRollbackStart();
                    for (CachedBlockChange var6 : var1.getBlockChangesMap().values()) {
                        var6.reset();
                        Block var7 = var6.getLocation().getBlock();
                        var7.removeMetadata(
                                "StrikePracticePlacedInFight", StrikePractice.getInstance());
                        var7.removeMetadata(
                                "StrikePracticePlacedInFightNonBreakableBlock",
                                StrikePractice.getInstance());
                    }
                    var1.clearBlockChanges();
                    this.onRollbackComplete();
                } catch (Exception var5) {
                    var5.printStackTrace();
                    for (Player var4 : Bukkit.getOnlinePlayers()) {
                        if (PermissionsManager.hasPermission(var4, Permission.ADMIN)) {
                            var4.sendMessage(RESET_ERROR_MSG);
                        }
                    }
                }
            }
        }
    }

    private void onRollbackStart() {
        this.rollingBack = true;
        int var1 = this.currentFight == null ? 0 : this.currentFight.getBlockChangesMap().size();
        if (rollbackAlerts) {
            for (Player var3 : Bukkit.getOnlinePlayers()) {
                if (var3.hasMetadata("StrikePracticeRollbackRateAlerts")) {
                    var3.sendMessage(
                            CommonUtil.translateColors(
                                            StrikePractice.getInstance()
                                                    .getConfiguration()
                                                    .getString("prefix"))
                                    + ChatColor.GRAY
                                    + "Rolling back the arena '"
                                    + this.name
                                    + "' (blocks to change: "
                                    + var1
                                    + ") (resetting "
                                    + ArenaResetSystem.getActiveResetCount()
                                    + " arenas concurrently)");
                }
            }
        }
    }

    private void onRollbackComplete() {
        this.setRollingBack(false);
        StrikePractice var1 = StrikePractice.getInstance();
        ArenaChunkTicketManager var2 = var1.getArenaChunkTicketManager();
        var2.removeTickets(this.name, this.chunks);
        if (rollbackAlerts) {
            for (Player var4 : Bukkit.getOnlinePlayers()) {
                if (var4.hasMetadata("StrikePracticeRollbackRateAlerts")) {
                    var4.sendMessage(
                            CommonUtil.translateColors(
                                            StrikePractice.getInstance()
                                                    .getConfiguration()
                                                    .getString("prefix"))
                                    + ChatColor.GRAY
                                    + "The arena '"
                                    + this.name
                                    + "' has been rolled back. Arenas resetting: "
                                    + ArenaResetSystem.getActiveResetCount());
                }
            }
        }
    }

    @Override
    public void setUsing(boolean var1, Fight var2) {
        if (!var1) {
            if (this.getCurrentFight().getKit().isBuild()) {
                this.rollbackArena(this.getCurrentFight());
            } else {
                this.setRollingBack(false);
            }
        } else {
            this.currentFight = var2;
        }
        if (this.removeDropsOnFightStart || !var1) {
            this.sendNoArenasMessage(true);
        }
        this.using = var1;
        if (var2 != null && this.build) {
            this.currentFight = var2;
            this.setRollingBack(true);
            StrikePractice var3 = StrikePractice.getInstance();
            ArenaChunkTicketManager var4 = var3.getArenaChunkTicketManager();
            var4.addTickets(this.name, this.chunks);
            if (var2 instanceof BestOfFight && ((BestOfFight) var2).isBreakTime()) {
                SPDebugger.debug(
                        "Not saving arena blocks of " + this.name + " during best of reset");
            } else {
                StrikePractice.getInstance().getArenaResetSystem().onFightStart(this);
            }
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
        for (String var4 : EVENT_ARENA_SUFFIXES) {
            if (this.getName().endsWith(var4)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void setFFA(boolean var1) {
        this.ffa = var1;
    }

    @Override
    public boolean needsRollback() {
        return this.rollingBack || ArenaResetSystem.isResetting(this);
    }

    @Override
    public void setBuild(boolean var1) {
        this.build = var1;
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
    public void setKits(List<String> var1) {
        this.kits = var1;
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    @Override
    public void setEnabled(boolean var1) {
        this.enabled = var1;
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
    public void setDisplayName(String var1) {
        this.displayName = var1;
    }

    @Override
    public void setCenter(Location var1) {
        this.center = var1;
        this.calculateChunks();
    }

    @Override
    public Fight getCurrentFight() {
        return this.currentFight;
    }

    @Override
    public void setCorner1(Location var1) {
        this.corner1 = var1;
        this.calculateChunks();
    }

    @Override
    public void setCorner2(Location var1) {
        this.corner2 = var1;
        this.calculateChunks();
    }

    @Override
    public void setCurrentFight(Fight var1) {
        this.currentFight = var1;
    }

    @Override
    public int getCustomMaxChangesPerTick() {
        return this.customMaxChangesPerTick;
    }

    @Override
    public void setCustomMaxChangesPerTick(int var1) {
        this.customMaxChangesPerTick = var1;
    }

    @Override
    public void sendPossibleWrongWorldInfo(Player var1) {
        if (this.loc1 != null
                && this.loc2 != null
                && this.center != null
                && this.corner1 != null
                && this.corner2 != null
                && hasDifferentWorlds(
                        this.loc1, this.loc2, this.center, this.corner1, this.corner2)) {
            this.warnMismatchedWorlds(var1);
            var1.sendMessage(ChatColor.RED + "Corner1: " + this.corner1.getWorld().getName());
            var1.sendMessage(ChatColor.RED + "Corner2: " + this.corner2.getWorld().getName());
        } else if (this.loc1 != null
                && this.loc2 != null
                && this.center != null
                && hasDifferentWorlds(this.loc1, this.loc2, this.center)) {
            this.warnMismatchedWorlds(var1);
        }
    }

    private void warnMismatchedWorlds(Player var1) {
        var1.sendMessage(
                ChatColor.RED
                        + ""
                        + ChatColor.BOLD
                        + "WARNING! All locations are not in the same world!");
        var1.sendMessage(ChatColor.RED + "Position1: " + this.loc1.getWorld().getName());
        var1.sendMessage(ChatColor.RED + "Position2: " + this.loc2.getWorld().getName());
        var1.sendMessage(ChatColor.RED + "Center: " + this.center.getWorld().getName());
    }

    @Override
    public void removeItems() {
        this.sendNoArenasMessage(false);
    }

    private void calculateChunks() {
        if (this.corner1 != null && this.corner2 != null) {
            this.chunks =
                    LocationUtil.getChunksInRegion(
                            this.corner1.getWorld(),
                            this.corner1.getBlockX(),
                            this.corner1.getBlockZ(),
                            this.corner2.getBlockX(),
                            this.corner2.getBlockZ());
        } else if (this.center != null) {
            this.chunks = new HashSet<>();
            Chunk var1 = this.getCenter().getChunk();
            int var2 = 10;
            for (int var3 = 0; var3 < var2; var3++) {
                for (int var4 = 0; var4 < var2; var4++) {
                    int var5 = var2 / 2;
                    int var6 = var1.getX() + var3 - var5;
                    int var7 = var1.getZ() + var4 - var5;
                    ChunkKey var8 = new ChunkKey(this.getCenter().getWorld(), var6, var7);
                    this.chunks.add(var8);
                }
            }
        } else {
            this.chunks = Collections.emptySet();
        }
    }

    public boolean containsChunk(Chunk var1) {
        return this.chunks.contains(ChunkKey.of(var1));
    }

    private void sendNoArenasMessage(boolean var1) {
        for (ChunkKey var3 : this.chunks) {
            Chunk var4 = var1 ? var3.getChunkIfLoaded() : var3.getChunk();
            if (var4 != null) {
                if (!var4.isLoaded() && !var1) {
                    var4.load();
                }
                if (var4.isLoaded()) {
                    for (Entity var8 : var4.getEntities()) {
                        if (SPDebugger.getTRACE()) {
                            SPDebugger.trace(
                                    "Saw entity "
                                            + var8.getType().name()
                                            + " at "
                                            + var8.getLocation().toString());
                        }
                        if (var8 instanceof Item
                                || var8 instanceof EnderCrystal
                                || var8 instanceof Explosive
                                || var8 instanceof Vehicle
                                || var8 instanceof Projectile
                                || var8 instanceof FallingBlock) {
                            var8.remove();
                            if (SPDebugger.getTRACE()) {
                                SPDebugger.trace(
                                        "Removed entity "
                                                + var8.getType().name()
                                                + " at "
                                                + var8.getLocation().toString());
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void setLoc1(Location var1) {
        this.loc1 = var1;
    }

    @Override
    public void setLoc2(Location var1) {
        this.loc2 = var1;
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
    public void setUsing(boolean var1) {
        this.using = var1;
    }

    private int calculateChangesPerTick(Fight var1) {
        boolean var2 = var1 instanceof BestOfFight && ((BestOfFight) var1).isBreakTime();
        int var3;
        if (this.customMaxChangesPerTick > 0) {
            var3 = this.customMaxChangesPerTick;
        } else {
            if (maxBlockChangesPerTick <= 0) {
                maxBlockChangesPerTick = 2;
                Bukkit.getLogger()
                        .warning(
                                "max-block-changes-per-tick-per-arena config value is 0. Using 2!");
            }
            var3 = maxBlockChangesPerTick;
        }
        if (var2) {
            int var4 = Math.max(1, BestOf.getTicksBeforeNextRound() - 1);
            var3 = var1.getBlockChangesMap().size() / var4;
            if (var3 * 3 > maxBlockChangesPerTick) {
                var3 = maxBlockChangesPerTick * 3;
            }
        }
        if (var3 < maxBlockChangesPerTick) {
            var3 = maxBlockChangesPerTick;
        }
        if (this.isFFA() || var1 instanceof FFAFight && var3 < 30) {
            var3 = 30;
        }
        return var3;
    }

    private void setRollingBack(boolean var1) {
        this.rollingBack = var1;
    }

    private static boolean hasDifferentWorlds(Location... var0) {
        if (var0.length == 0) {
            return false;
        }
        World var1 = var0[0].getWorld();
        for (Location var5 : var0) {
            if (var5.getWorld() != var1) {
                return true;
            }
        }
        return false;
    }

    public Set<ChunkKey> getChunkKeys() {
        return this.chunks;
    }
}
