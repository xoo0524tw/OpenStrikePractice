package ga.strikepractice.arena.reset;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultCachedBlockChange;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.utils.BlockDataUtil;
import ga.strikepractice.utils.Explosion;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;

import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.metadata.Metadatable;
import org.bukkit.plugin.Plugin;
import org.bukkit.projectiles.ProjectileSource;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public final class RollbackListener implements Listener {

    public static final RollbackListener.Companion Companion = new RollbackListener.Companion();

    private final StrikePractice plugin;

    public static final String PLACED_IN_FIGHT_META = "StrikePracticePlacedInFight";

    public static final String NON_BREAKABLE_BLOCK_META =
            "StrikePracticePlacedInFightNonBreakableBlock";

    public RollbackListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBlockFromTo(BlockFromToEvent e) {
        Fight var2 = Companion.getFightFromBlock(e.getBlock());
        if (var2 != null) {
            if (var2.hasEnded()) {
                e.setCancelled(true);
            } else if (!e.getToBlock().getType().isSolid()) {
                this.handleLiquidFlow(e, var2);
            }
        } else {
            var2 = Companion.getFightFromBlock(e.getBlock());
            if (var2 != null) {
                Fight var3 = var2;
                this.handleLiquidFlow(e, var3);
            }
        }
    }

    private final boolean handleLiquidFlow(BlockFromToEvent var1, Fight var2) {
        Block var3 = var1.getToBlock();
        if (!var2.addBlockChange(
                new DefaultCachedBlockChange(var3.getLocation(), Material.AIR, (byte) 0))) {
            var1.setCancelled(true);
            return true;
        }
        var3.setMetadata(
                "StrikePracticePlacedInFight",
                (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, var2)));
        Block var4 = var3.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
        RollbackListener.Companion var10000 = Companion;
        if (var10000.isSoilBlock(var4)) {
            boolean var5 = var2.getBlockChangesMap().get(var4.getLocation()) == null;
            if (!var2.addBlockChange(new DefaultCachedBlockChange(var4.getLocation(), var4))) {
                var1.setCancelled(true);
            } else if (var5) {
                var4.setMetadata(
                        "StrikePracticePlacedInFightNonBreakableBlock",
                        (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, true)));
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBucketEmpty(PlayerBucketEmptyEvent e) {
        Fight var2 = AbstractFight.getCurrentFight(e.getPlayer());
        if (var2 != null) {
            Block var3 = e.getBlockClicked();
            BlockFace var4 = e.getBlockFace();
            BlockDataUtil.Companion var10000 = BlockDataUtil.Companion;
            boolean var5 =
                    var10000.canBeWaterlogged(var3) && e.getBucket() == Material.WATER_BUCKET;
            Block var6 = var3.getRelative(var4);
            Block var7 = !var5 ? var6 : var3;
            SPDebugger.Companion var8 = SPDebugger.Companion;
            boolean var9 = false;
            SPDebugger.trace(
                    e.getBucket()
                            + " empty event: "
                            + e.getPlayer().getName()
                            + 32
                            + var3.getType()
                            + 32
                            + var3.getLocation()
                            + ", water loc="
                            + var7.getLocation()
                            + ", waterloggable="
                            + var5);
            var8 = SPDebugger.Companion;
            var9 = false;
            SPDebugger.trace(
                    "clicked == liquidBlock: "
                            + Intrinsics.areEqual(var3.getLocation(), var7.getLocation()));
            var8 = SPDebugger.Companion;
            var9 = false;
            if (var8.getDEBUG()) {
                Logger var29;
                StringBuilder var33;
                StringBuilder var43;
                Material var48;
                label58:
                {
                    Logger var42 = Bukkit.getLogger();
                    var33 = new StringBuilder().append("[SP DEBUG] ");
                    var29 = var42;
                    var43 =
                            new StringBuilder()
                                    .append(e.getPlayer().getName())
                                    .append(" emptied a bucket inside block ");
                    Location var10001 = var7.getLocation();
                    if (var10001 != null) {
                        Block var47 = var10001.getBlock();
                        if (var47 != null) {
                            var48 = var47.getType();
                            break label58;
                        }
                    }
                    var48 = null;
                }
                String var37 = var43.append(var48).toString();
                var29.info(var33.append(var37).toString());
            }
            if (!var2.addBlockChange(new DefaultCachedBlockChange(var7.getLocation(), var7))) {
                var8 = SPDebugger.Companion;
                var9 = false;
                SPDebugger.debug(
                        "cancelled bucket empty event: cannot add block change (liquidBlock)");
                e.setCancelled(true);
                return;
            }
            Block var18 = var7.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
            RollbackListener.Companion var44 = Companion;
            if (var44.isSoilBlock(var18)) {
                var9 = var2.getBlockChangesMap().get(var18.getLocation()) == null;
                if (!var2.addBlockChange(
                        new DefaultCachedBlockChange(var18.getLocation(), var18))) {
                    SPDebugger.debug(
                            "cancelled bucket empty event: cannot add block change (block below)");
                    e.setCancelled(true);
                    return;
                }
                if (var9) {
                    var18.setMetadata(
                            "StrikePracticePlacedInFightNonBreakableBlock",
                            (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, true)));
                }
            }
            var7.setMetadata(
                    "StrikePracticePlacedInFight",
                    (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, var2)));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public final void onInteract(PlayerInteractEvent e) {
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Block var10000 = e.getClickedBlock();
            if (var10000 != null) {
                Block var2 = var10000;
                Fight var42 = AbstractFight.getCurrentFight(e.getPlayer());
                if (var42 != null) {
                    Fight var3 = var42;
                    if (var2.getType() != Material.CHEST
                            && var2.getType() != Material.TRAPPED_CHEST) {
                        if (!ItemStackUtil.getAllowBedExplosion() || !ItemStackUtil.isBed(var2)) {
                            String var12 =
                                    ItemStackUtil.getItemTypeName(e.getPlayer().getItemInHand());
                            String var13 = ItemStackUtil.getBlockTypeName(var2);
                            if (StringsKt.endsWith(var12, "_AXE", false)) {
                                if (StringsKt.contains(var13, "LOG", false)
                                        || StringsKt.contains(var13, "WOOD", false)) {
                                    SPDebugger.debug(
                                            "cancelling log strip "
                                                    + e.getPlayer().getName()
                                                    + 32
                                                    + var13);
                                    e.setCancelled(true);
                                    return;
                                }
                                if ((StringsKt.startsWith(var13, "OXIDIZED_", false)
                                                || StringsKt.startsWith(var13, "WEATHERED_", false)
                                                || StringsKt.startsWith(var13, "EXPOSED_", false))
                                        && StringsKt.contains(var13, "COPPER", false)) {
                                    SPDebugger.debug(
                                            "cancelling copper scrape "
                                                    + e.getPlayer().getName()
                                                    + 32
                                                    + var13);
                                    e.setCancelled(true);
                                    return;
                                }
                                if (StringsKt.startsWith(var13, "WAXED_", false)
                                        && StringsKt.contains(var13, "COPPER", false)) {
                                    SPDebugger.debug(
                                            "cancelling copper unwax "
                                                    + e.getPlayer().getName()
                                                    + 32
                                                    + var13);
                                    e.setCancelled(true);
                                    return;
                                }
                            }
                            if (Intrinsics.areEqual(var12, "HONEYCOMB")
                                    && StringsKt.contains(var13, "COPPER", false)
                                    && !StringsKt.startsWith(var13, "WAXED_", false)) {
                                SPDebugger.debug(
                                        "cancelling copper waxing "
                                                + e.getPlayer().getName()
                                                + 32
                                                + var13);
                                e.setCancelled(true);
                            } else {
                                if (StringsKt.endsWith(var12, "_SHOVEL", false)) {
                                    switch (var13.hashCode()) {
                                        case -1929562254:
                                            if (!var13.equals("PODZOL")) {
                                                return;
                                            }
                                            break;
                                        case -1503762939:
                                            if (!var13.equals("ROOTED_DIRT")) {
                                                return;
                                            }
                                            break;
                                        case -1428361084:
                                            if (!var13.equals("GRASS_BLOCK")) {
                                                return;
                                            }
                                            break;
                                        case -406612201:
                                            if (!var13.equals("COARSE_DIRT")) {
                                                return;
                                            }
                                            break;
                                        case 2098567:
                                            if (!var13.equals("DIRT")) {
                                                return;
                                            }
                                            break;
                                        case 420071651:
                                            if (!var13.equals("MYCELIUM")) {
                                                return;
                                            }
                                            break;
                                        default:
                                            return;
                                    }
                                    SPDebugger.debug(
                                            "cancelling shovel flatten "
                                                    + e.getPlayer().getName()
                                                    + 32
                                                    + var13);
                                    e.setCancelled(true);
                                }
                            }
                        } else if (!var3.hasEnded()
                                && (!(var3 instanceof BestOfFight)
                                        || !((BestOfFight) var3).isBreakTime())) {
                            if (var3.getArena() != null
                                    && var3.getArena().hasCornersSet()
                                    && var3.getKit() != null
                                    && var3.getKit().getBedExplosion() != null
                                    && !var3.getKit().isBedwars()) {
                                if (ItemStackUtil.removePlacedBed(var2, var3)) {
                                    Explosion var43 = var3.getKit().getBedExplosion();
                                    Intrinsics.checkNotNull(var43);
                                    var43.explode(var2.getLocation());
                                } else {
                                    e.setCancelled(true);
                                    SPDebugger.debug("Could not explode a bed of the fight");
                                }
                            }
                        } else {
                            e.setCancelled(true);
                        }
                    } else {
                        if (!var3.addBlockChange(
                                new DefaultCachedBlockChange(var2.getLocation(), var2))) {
                            e.setCancelled(true);
                        }
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onExplosion(EntityExplodeEvent e) {
        Location var2 = e.getLocation();
        Entity var3 = e.getEntity();
        Fight var10000;
        if (var3 instanceof Projectile && ((Projectile) var3).getShooter() instanceof Player) {
            ProjectileSource var37 = ((Projectile) var3).getShooter();
            Intrinsics.checkNotNull(
                    var37, "null cannot be cast to non-null type org.bukkit.entity.Player");
            var10000 = AbstractFight.getCurrentFight((Player) var37);
        } else {
            var10000 = Companion.getFightFromBlock(e.getLocation().getBlock());
        }
        Fight var4 = var10000;
        label58:
        if (var4 != null) {
            boolean var5 = Intrinsics.areEqual(var3.getType().name(), "WIND_CHARGE");
            if (!var4.hasEnded()) {
                if (var5 || var4.getArena() == null) {
                    break label58;
                }
                Arena var10001 = var4.getArena();
                List var10002 = e.blockList();
                if (!this.handleExplosionBlocks(var10001, var10002)) {
                    break label58;
                }
            }
            SPDebugger.debug(
                    "cancelled EntityExplodeEvent: in arena but cannot reset or fight finished");
            e.setCancelled(true);
        } else {
            Arena var12 = this.findArenaAt(var2);
            if (var12 != null && var12.isBuild() && var12.getCurrentFight() != null) {
                List var44 = e.blockList();
                if (this.handleExplosionBlocks(var12, var44)) {
                    SPDebugger.debug("cancelled EntityExplodeEvent: in arena but cannot reset");
                    e.setCancelled(true);
                }
                return;
            }
            Boolean var39 = this.plugin.getConfiguration().getBoolean("cancel-explosions");
            if (var39) {
                SPDebugger.debug(
                        "cancelled EntityExplodeEvent: outside arenas or arena is missing corners");
                e.setCancelled(true);
            }
        }
        SPDebugger.Companion var13 = SPDebugger.Companion;
        SPDebugger.debug("Explosion at " + new SerializableLocation(var2).toReadableString());
        SPDebugger.debug("Explosion status: cancelled=" + e.isCancelled());
    }

    @EventHandler
    public final void onBlockExplode(BlockExplodeEvent e) {
        SPDebugger.debug("BlockExplodeEvent detected");
        Arena var9 = null;
        Fight var28 = Companion.getFightFromBlock(e.getBlock());
        var9 = var28 != null ? var28.getArena() : null;
        if ((var9 != null ? var9.getCurrentFight() : null) == null) {
            Location var10001 = e.getBlock().getLocation();
            var9 = this.findArenaAt(var10001);
        }
        boolean var30;
        label53:
        {
            if (var9 != null) {
                var28 = var9.getCurrentFight();
                if (var28 != null) {
                    var30 = var28.hasEnded();
                    break label53;
                }
            }
            var30 = false;
        }
        if (var30) {
            SPDebugger.debug(
                    "cancelled BlockExplodeEvent in "
                            + var9.getName()
                            + ": fight had already ended");
            e.setCancelled(true);
        }
        if (var9 != null) {
            List var10002 = e.blockList();
            this.handleExplosionBlocks(var9, var10002);
        } else {
            SPDebugger.Companion var12 = SPDebugger.Companion;
            SPDebugger.debug("BlockExplodeEvent - did not find any arena for the location");
            Boolean var33 = this.plugin.getConfiguration().getBoolean("cancel-explosions");
            if (var33) {
                SPDebugger.debug("cancelled BlockExplodeEvent");
                e.setCancelled(true);
            }
        }
    }

    private final Arena findArenaAt(Location var1) {
        for (Arena var3 : this.plugin.getArenasManager().getArenas()) {
            if (var3.getCorner1() != null
                    && var3.getCorner2() != null
                    && LocationUtil.isInsideRegion(var1, var3.getCorner1(), var3.getCorner2())) {
                SPDebugger.debug(
                        "inside arena detected: "
                                + var3.getName()
                                + ", build="
                                + var3.isBuild()
                                + ", isFight="
                                + (var3.getCurrentFight() != null));
                return var3;
            }
        }
        return null;
    }

    private final boolean handleExplosionBlocks(Arena var1, List<Block> var2) {
        if (var2.isEmpty()) {
            return false;
        }
        if (var1.getCurrentFight() != null
                && !var1.getCurrentFight().hasEnded()
                && var1.isBuild()) {
            final BattleKit var3 = var1.getCurrentFight().getKit();
            var2.removeIf(RollbackListener::isSoilBlock);
            SPDebugger.Companion var4 = SPDebugger.Companion;
            boolean var5 = false;
            if (var4.getDEBUG()) {
                Logger var10000 = Bukkit.getLogger();
                StringBuilder var19 = new StringBuilder().append("[SP DEBUG] ");
                Logger var18 = var10000;
                StringBuilder var27 =
                        new StringBuilder()
                                .append("Saving explosion blocks for a later reset (total of ")
                                .append(var2.size())
                                .append(" blocks):");
                Iterable var7 = var2;
                StringBuilder var8 = var27;
                Iterable var10 = var7;
                ArrayList var11 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var7, 10));
                for (Object var14 : var10) {
                    Block var15 = (Block) var14;
                    ArrayList var16 = var11;
                    var16.add(
                            var15.getType()
                                    + " / "
                                    + new SerializableLocation(var15.getLocation())
                                            .toReadableString());
                }
                String var20 = var8.append(var11).toString();
                var18.info(var19.append(var20).toString());
            }
            Iterable var21 = var2;
            var5 = false;
            for (Object var24 : var21) {
                Block var25 = (Block) var24;
                if (!var1.getCurrentFight()
                        .addBlockChange(new DefaultCachedBlockChange(var25.getLocation(), var25))) {
                    return true;
                }
            }
            return false;
        } else {
            var2.clear();
            return true;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onPlace(BlockPlaceEvent e) {
        Fight var2 = AbstractFight.getCurrentFight(e.getPlayer());
        if (var2 != null) {
            Block var3 = e.getBlockPlaced();
            BlockState var4 = e.getBlockReplacedState();
            if (ItemStackUtil.isBed(var3)) {
                SPDebugger.Companion.debug(
                        "Bed break event for rollback: "
                                + e.getPlayer().getName()
                                + 32
                                + var3.getType()
                                + 32
                                + var3.getLocation());
                ItemStackUtil.WrappedBed var6 = new ItemStackUtil.WrappedBed(var3);
                if (var6.isValid()
                        && (!var2.addBlockChange(
                                        new DefaultCachedBlockChange(
                                                var6.getFootPart().getLocation(),
                                                var4.getType(),
                                                var4.getRawData()))
                                || !var2.addBlockChange(
                                        new DefaultCachedBlockChange(
                                                var6.getHeadPart().getLocation(),
                                                var4.getType(),
                                                var4.getRawData())))) {
                    e.setCancelled(true);
                }
                return;
            }
            if (!var2.addBlockChange(
                    new DefaultCachedBlockChange(
                            var3.getLocation(), var4.getType(), var4.getRawData()))) {
                e.setCancelled(true);
                return;
            }
            Block var5 = var3.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
            RollbackListener.Companion var10000 = Companion;
            if (var10000.isSoilBlock(var5)
                    && !var2.addBlockChange(
                            new DefaultCachedBlockChange(var5.getLocation(), var5))) {
                e.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBreak(BlockBreakEvent e) {
        Player var2 = e.getPlayer();
        Fight var3 = AbstractFight.getCurrentFight(var2);
        if (var3 != null) {
            Block var4 = e.getBlock();
            if (ItemStackUtil.isBed(var4)) {
                SPDebugger.Companion.debug(
                        "Bed break event for rollback: "
                                + var2.getName()
                                + 32
                                + var4.getType()
                                + 32
                                + var4.getLocation());
                ItemStackUtil.WrappedBed var6 = new ItemStackUtil.WrappedBed(var4);
                if (var6.isValid()
                        && (!var3.addBlockChange(
                                        new DefaultCachedBlockChange(
                                                var6.getFootPart().getLocation(),
                                                var6.getFootPart()))
                                || !var3.addBlockChange(
                                        new DefaultCachedBlockChange(
                                                var6.getHeadPart().getLocation(),
                                                var6.getHeadPart())))) {
                    e.setCancelled(true);
                }
                return;
            }
            if (!var3.addBlockChange(new DefaultCachedBlockChange(var4.getLocation(), var4))) {
                e.setCancelled(true);
                return;
            }
            Block var5 = var4.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
            if (var5.getType() == Material.DIRT
                    && !var3.addBlockChange(
                            new DefaultCachedBlockChange(var5.getLocation(), var5))) {
                e.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBlockSpread(BlockSpreadEvent e) {
        Block var2 = e.getBlock();
        String var3 = ItemStackUtil.getBlockTypeName(var2);
        if (StringsKt.contains(var3, "COPPER", false)) {
            Location var10001 = var2.getLocation();
            if (this.findArenaAt(var10001) != null) {
                e.setCancelled(true);
            }
        }
    }

    private static final boolean invokePredicate(Function1 $tmp0, Object var1) {
        return (Boolean) $tmp0.invoke(var1);
    }

    public static final boolean isSoilBlock(Block var0) {
        return Companion.isSoilBlock(var0);
    }

    public static final class Companion {

        private Companion() {}

        public final Fight getFightFromBlock(Block var1) {
            MetadataValue var2 =
                    StrikePractice.getInstance()
                            .getMetadata((Metadatable) var1, "StrikePracticePlacedInFight");
            if ((var2 != null ? var2.value() : null) instanceof Fight) {
                Object var10000 = var2.value();
                Intrinsics.checkNotNull(
                        var10000,
                        "null cannot be cast to non-null type ga.strikepractice.fights.Fight");
                return (Fight) var10000;
            } else {
                return null;
            }
        }

        public final boolean isSoilBlock(Block b) {
            Material var2 = b.getType();
            return var2 == Material.GRASS
                    || var2 == Material.MYCEL
                    || var2 == Material.DIRT && b.getData() == 2;
        }
    }
}
