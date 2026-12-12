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
    public static final String NON_BREAKABLE_BLOCK_META = "StrikePracticePlacedInFightNonBreakableBlock";

    public RollbackListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBlockFromTo(BlockFromToEvent e) {
        Fight fight = Companion.getFightFromBlock(e.getBlock());
        if (fight != null) {
            if (fight.hasEnded()) {
                e.setCancelled(true);
            } else if (!e.getToBlock().getType().isSolid()) {
                this.handleLiquidFlow(e, fight);
            }
        } else {
            fight = Companion.getFightFromBlock(e.getBlock());
            if (fight != null) {
                Fight activeFight = fight;
                this.handleLiquidFlow(e, activeFight);
            }
        }
    }

    private final boolean handleLiquidFlow(BlockFromToEvent event, Fight fight) {
        Block toBlock = event.getToBlock();
        if (!fight.addBlockChange(new DefaultCachedBlockChange(toBlock.getLocation(), Material.AIR, (byte) 0))) {
            event.setCancelled(true);
            return true;
        }
        toBlock.setMetadata("StrikePracticePlacedInFight",
                (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, fight)));
        Block block = toBlock.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
        RollbackListener.Companion companion = Companion;
        if (companion.isSoilBlock(block)) {
            boolean untrackedBlock = fight.getBlockChangesMap().get(block.getLocation()) == null;
            if (!fight.addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
                event.setCancelled(true);
            } else if (untrackedBlock) {
                block.setMetadata("StrikePracticePlacedInFightNonBreakableBlock",
                        (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, true)));
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBucketEmpty(PlayerBucketEmptyEvent e) {
        Fight fight = AbstractFight.getCurrentFight(e.getPlayer());
        if (fight == null) {
            return;
        }

        Block blockClicked = e.getBlockClicked();
        BlockFace blockFace = e.getBlockFace();
        BlockDataUtil.Companion companion = BlockDataUtil.Companion;
        boolean waterloggable = companion.canBeWaterlogged(blockClicked) && e.getBucket() == Material.WATER_BUCKET;
        Block relative = blockClicked.getRelative(blockFace);
        Block block = !waterloggable ? relative : blockClicked;
        SPDebugger.Companion debugger = SPDebugger.Companion;
        boolean flowFlag = false;
        SPDebugger.trace(e.getBucket() + " empty event: " + e.getPlayer().getName()
                + 32 + blockClicked.getType() + 32 + blockClicked.getLocation()
                + ", water loc=" + block.getLocation() + ", waterloggable=" + waterloggable);
        debugger = SPDebugger.Companion;
        flowFlag = false;
        SPDebugger.trace("clicked == liquidBlock: "
                + Intrinsics.areEqual(blockClicked.getLocation(), block.getLocation()));
        debugger = SPDebugger.Companion;
        flowFlag = false;
        if (debugger.getDEBUG()) {
            Logger logger;
            StringBuilder builder;
            StringBuilder logBuilder;
            Material material;
            label58: {
                Logger serverLogger = Bukkit.getLogger();
                builder = new StringBuilder().append("[SP DEBUG] ");
                logger = serverLogger;
                logBuilder = new StringBuilder().append(e.getPlayer().getName())
                        .append(" emptied a bucket inside block ");
                Location location = block.getLocation();
                if (location != null) {
                    Block affectedBlock = location.getBlock();
                    if (affectedBlock != null) {
                        material = affectedBlock.getType();
                        break label58;
                    }
                }
                material = null;
            }
            String debugMessage = logBuilder.append(material).toString();
            logger.info(builder.append(debugMessage).toString());
        }
        if (!fight.addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
            debugger = SPDebugger.Companion;
            flowFlag = false;
            SPDebugger.debug("cancelled bucket empty event: cannot add block change (liquidBlock)");
            e.setCancelled(true);
            return;
        }
        Block blockBelow = block.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
        RollbackListener.Companion rollbackCompanion = Companion;
        if (rollbackCompanion.isSoilBlock(blockBelow)) {
            flowFlag = fight.getBlockChangesMap().get(blockBelow.getLocation()) == null;
            if (!fight.addBlockChange(new DefaultCachedBlockChange(blockBelow.getLocation(), blockBelow))) {
                SPDebugger.debug("cancelled bucket empty event: cannot add block change (block below)");
                e.setCancelled(true);
                return;
            }
            if (flowFlag) {
                blockBelow.setMetadata("StrikePracticePlacedInFightNonBreakableBlock",
                        (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, true)));
            }
        }
        block.setMetadata("StrikePracticePlacedInFight",
                (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, fight)));
    }

    @EventHandler(ignoreCancelled = true)
    public final void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block clickedBlock = e.getClickedBlock();
        if (clickedBlock == null) {
            return;
        }

        Block block = clickedBlock;
        Fight fight = AbstractFight.getCurrentFight(e.getPlayer());
        if (fight == null) {
            return;
        }

        Fight activeFight = fight;
        if (block.getType() != Material.CHEST && block.getType() != Material.TRAPPED_CHEST) {
            if (!ItemStackUtil.getAllowBedExplosion() || !ItemStackUtil.isBed(block)) {
                String itemType = ItemStackUtil.getItemTypeName(e.getPlayer().getItemInHand());
                String blockTypeName = ItemStackUtil.getBlockTypeName(block);
                if (StringsKt.endsWith(itemType, "_AXE", false)) {
                    if (StringsKt.contains(blockTypeName, "LOG", false)
                            || StringsKt.contains(blockTypeName, "WOOD", false)) {
                        SPDebugger.debug("cancelling log strip " + e.getPlayer().getName() + 32 + blockTypeName);
                        e.setCancelled(true);
                        return;
                    }
                    if ((StringsKt.startsWith(blockTypeName, "OXIDIZED_", false)
                            || StringsKt.startsWith(blockTypeName, "WEATHERED_", false)
                            || StringsKt.startsWith(blockTypeName, "EXPOSED_", false))
                            && StringsKt.contains(blockTypeName, "COPPER", false)) {
                        SPDebugger.debug("cancelling copper scrape " + e.getPlayer().getName()
                                + 32 + blockTypeName);
                        e.setCancelled(true);
                        return;
                    }
                    if (StringsKt.startsWith(blockTypeName, "WAXED_", false)
                            && StringsKt.contains(blockTypeName, "COPPER", false)) {
                        SPDebugger.debug("cancelling copper unwax " + e.getPlayer().getName() + 32 + blockTypeName);
                        e.setCancelled(true);
                        return;
                    }
                }
                if (Intrinsics.areEqual(itemType, "HONEYCOMB") && StringsKt.contains(blockTypeName, "COPPER", false)
                        && !StringsKt.startsWith(blockTypeName, "WAXED_", false)) {
                    SPDebugger.debug("cancelling copper waxing " + e.getPlayer().getName() + 32 + blockTypeName);
                    e.setCancelled(true);
                } else {
                    if (!StringsKt.endsWith(itemType, "_SHOVEL", false)) {
                        return;
                    }

                    switch (blockTypeName.hashCode()) {
                        case -1929562254:
                            if (!blockTypeName.equals("PODZOL")) {
                                return;
                            }
                            break;
                        case -1503762939:
                            if (!blockTypeName.equals("ROOTED_DIRT")) {
                                return;
                            }
                            break;
                        case -1428361084:
                            if (!blockTypeName.equals("GRASS_BLOCK")) {
                                return;
                            }
                            break;
                        case -406612201:
                            if (!blockTypeName.equals("COARSE_DIRT")) {
                                return;
                            }
                            break;
                        case 2098567:
                            if (!blockTypeName.equals("DIRT")) {
                                return;
                            }
                            break;
                        case 420071651:
                            if (!blockTypeName.equals("MYCELIUM")) {
                                return;
                            }
                            break;
                        default:
                            return;
                    }
                    SPDebugger.debug("cancelling shovel flatten " + e.getPlayer().getName() + 32 + blockTypeName);
                    e.setCancelled(true);
                }
            } else if (!activeFight.hasEnded() && (!(activeFight instanceof BestOfFight)
                    || !((BestOfFight) activeFight).isBreakTime())) {
                if (!(activeFight.getArena() != null && activeFight.getArena().hasCornersSet()
                        && activeFight.getKit() != null && activeFight.getKit().getBedExplosion() != null
                        && !activeFight.getKit().isBedwars())) {
                    return;
                }

                if (ItemStackUtil.removePlacedBed(block, activeFight)) {
                    Explosion explosion = activeFight.getKit().getBedExplosion();
                    Intrinsics.checkNotNull(explosion);
                    explosion.explode(block.getLocation());
                } else {
                    e.setCancelled(true);
                    SPDebugger.debug("Could not explode a bed of the fight");
                }
            } else {
                e.setCancelled(true);
            }
        } else {
            if (!activeFight.addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
                e.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onExplosion(EntityExplodeEvent e) {
        Location location = e.getLocation();
        Entity entity = e.getEntity();
        Fight fight;
        if (entity instanceof Projectile && ((Projectile) entity).getShooter() instanceof Player) {
            ProjectileSource projectileSource = ((Projectile) entity).getShooter();
            Intrinsics.checkNotNull(projectileSource,
                    "null cannot be cast to non-null type org.bukkit.entity.Player");
            fight = AbstractFight.getCurrentFight((Player) projectileSource);
        } else {
            fight = Companion.getFightFromBlock(e.getLocation().getBlock());
        }
        Fight activeFight = fight;
        label58:
        if (activeFight != null) {
            boolean explosive = Intrinsics.areEqual(entity.getType().name(), "WIND_CHARGE");
            if (!activeFight.hasEnded()) {
                if (explosive || activeFight.getArena() == null) {
                    break label58;
                }
                Arena arena = activeFight.getArena();
                List entries = e.blockList();
                if (!this.handleExplosionBlocks(arena, entries)) {
                    break label58;
                }
            }
            SPDebugger.debug("cancelled EntityExplodeEvent: in arena but cannot reset or fight finished");
            e.setCancelled(true);
        } else {
            Arena arena = this.findArenaAt(location);
            if (arena != null && arena.isBuild() && arena.getCurrentFight() != null) {
                List entries = e.blockList();
                if (this.handleExplosionBlocks(arena, entries)) {
                    SPDebugger.debug("cancelled EntityExplodeEvent: in arena but cannot reset");
                    e.setCancelled(true);
                }
                return;
            }
            Boolean cancelExplosions = this.plugin.getConfiguration().getBoolean("cancel-explosions");
            if (cancelExplosions) {
                SPDebugger.debug("cancelled EntityExplodeEvent: outside arenas or arena is missing corners");
                e.setCancelled(true);
            }
        }
        SPDebugger.Companion companion = SPDebugger.Companion;
        SPDebugger.debug("Explosion at " + new SerializableLocation(location).toReadableString());
        SPDebugger.debug("Explosion status: cancelled=" + e.isCancelled());
    }

    @EventHandler
    public final void onBlockExplode(BlockExplodeEvent e) {
        SPDebugger.debug("BlockExplodeEvent detected");
        Arena arena = null;
        Fight fight = Companion.getFightFromBlock(e.getBlock());
        arena = fight != null ? fight.getArena() : null;
        if ((arena != null ? arena.getCurrentFight() : null) == null) {
            Location location = e.getBlock().getLocation();
            arena = this.findArenaAt(location);
        }
        boolean ended;
        label53: {
            if (arena != null) {
                fight = arena.getCurrentFight();
                if (fight != null) {
                    ended = fight.hasEnded();
                    break label53;
                }
            }
            ended = false;
        }
        if (ended) {
            SPDebugger.debug("cancelled BlockExplodeEvent in " + arena.getName() + ": fight had already ended");
            e.setCancelled(true);
        }
        if (arena != null) {
            List entries = e.blockList();
            this.handleExplosionBlocks(arena, entries);
        } else {
            SPDebugger.Companion companion = SPDebugger.Companion;
            SPDebugger.debug("BlockExplodeEvent - did not find any arena for the location");
            Boolean cancelExplosions = this.plugin.getConfiguration().getBoolean("cancel-explosions");
            if (cancelExplosions) {
                SPDebugger.debug("cancelled BlockExplodeEvent");
                e.setCancelled(true);
            }
        }
    }

    private final Arena findArenaAt(Location location) {
        for (Arena arena : this.plugin.getArenasManager().getArenas()) {
            if (arena.getCorner1() != null && arena.getCorner2() != null
                    && LocationUtil.isInsideRegion(location, arena.getCorner1(), arena.getCorner2())) {
                SPDebugger.debug("inside arena detected: " + arena.getName()
                        + ", build=" + arena.isBuild() + ", isFight=" + (arena.getCurrentFight() != null));
                return arena;
            }
        }
        return null;
    }

    private final boolean handleExplosionBlocks(Arena arena, List<Block> blocks) {
        if (blocks.isEmpty()) {
            return false;
        }
        if (!(arena.getCurrentFight() != null && !arena.getCurrentFight().hasEnded() && arena.isBuild())) {
            blocks.clear();
            return true;
        }

        final BattleKit kit = arena.getCurrentFight().getKit();
        blocks.removeIf(RollbackListener::isSoilBlock);
        SPDebugger.Companion companion = SPDebugger.Companion;
        boolean blockFlag = false;
        if (companion.getDEBUG()) {
            Logger logger = Bukkit.getLogger();
            StringBuilder builder = new StringBuilder().append("[SP DEBUG] ");
            Logger serverLogger = logger;
            StringBuilder logBuilder = new StringBuilder()
                    .append("Saving explosion blocks for a later reset (total of ")
                    .append(blocks.size()).append(" blocks):");
            Iterable explosionBlocks = blocks;
            StringBuilder messageBuilder = logBuilder;
            Iterable source = explosionBlocks;
            ArrayList blockNames = new ArrayList(CollectionsKt.collectionSizeOrDefault(explosionBlocks, 10));
            for (Object rawBlock : source) {
                Block block = (Block) rawBlock;
                ArrayList names = blockNames;
                names.add(block.getType() + " / "
                        + new SerializableLocation(block.getLocation()).toReadableString());
            }
            String debugMessage = messageBuilder.append(blockNames).toString();
            serverLogger.info(builder.append(debugMessage).toString());
        }
        Iterable source = blocks;
        blockFlag = false;
        for (Object rawBlock : source) {
            Block block = (Block) rawBlock;
            if (!arena.getCurrentFight().addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
                return true;
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onPlace(BlockPlaceEvent e) {
        Fight fight = AbstractFight.getCurrentFight(e.getPlayer());
        if (fight == null) {
            return;
        }

        Block blockPlaced = e.getBlockPlaced();
        BlockState blockState = e.getBlockReplacedState();
        if (ItemStackUtil.isBed(blockPlaced)) {
            SPDebugger.Companion.debug("Bed break event for rollback: " + e.getPlayer().getName()
                    + 32 + blockPlaced.getType() + 32 + blockPlaced.getLocation());
            ItemStackUtil.WrappedBed wrappedBed = new ItemStackUtil.WrappedBed(blockPlaced);
            if (wrappedBed.isValid() && (!fight.addBlockChange(new DefaultCachedBlockChange(
                    wrappedBed.getFootPart().getLocation(), blockState.getType(), blockState.getRawData()))
                    || !fight.addBlockChange(new DefaultCachedBlockChange(wrappedBed.getHeadPart().getLocation(),
                    blockState.getType(), blockState.getRawData())))) {
                e.setCancelled(true);
            }
            return;
        }
        if (!fight.addBlockChange(new DefaultCachedBlockChange(blockPlaced.getLocation(),
                blockState.getType(), blockState.getRawData()))) {
            e.setCancelled(true);
            return;
        }
        Block block = blockPlaced.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
        RollbackListener.Companion companion = Companion;
        if (companion.isSoilBlock(block)
                && !fight.addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBreak(BlockBreakEvent e) {
        Player player = e.getPlayer();
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight == null) {
            return;
        }

        Block block = e.getBlock();
        if (ItemStackUtil.isBed(block)) {
            SPDebugger.Companion.debug("Bed break event for rollback: " + player.getName()
                    + 32 + block.getType() + 32 + block.getLocation());
            ItemStackUtil.WrappedBed wrappedBed = new ItemStackUtil.WrappedBed(block);
            if (wrappedBed.isValid() && (!fight.addBlockChange(new DefaultCachedBlockChange(
                    wrappedBed.getFootPart().getLocation(), wrappedBed.getFootPart()))
                    || !fight.addBlockChange(new DefaultCachedBlockChange(wrappedBed.getHeadPart().getLocation(),
                    wrappedBed.getHeadPart())))) {
                e.setCancelled(true);
            }
            return;
        }
        if (!fight.addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
            e.setCancelled(true);
            return;
        }
        Block blockBelow = block.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
        if (blockBelow.getType() == Material.DIRT
                && !fight.addBlockChange(new DefaultCachedBlockChange(blockBelow.getLocation(), blockBelow))) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBlockSpread(BlockSpreadEvent e) {
        Block block = e.getBlock();
        String blockTypeName = ItemStackUtil.getBlockTypeName(block);
        if (!StringsKt.contains(blockTypeName, "COPPER", false)) {
            return;
        }

        Location location = block.getLocation();
        if (this.findArenaAt(location) != null) {
            e.setCancelled(true);
        }
    }

    private static final boolean invokePredicate(Function1 $tmp0, Object argument) {
        return (Boolean) $tmp0.invoke(argument);
    }

    public static final boolean isSoilBlock(Block block) {
        return Companion.isSoilBlock(block);
    }

    public static final class Companion {
        private Companion() {}

        public final Fight getFightFromBlock(Block block) {
            MetadataValue metadataValue = StrikePractice.getInstance()
                    .getMetadata((Metadatable) block, "StrikePracticePlacedInFight");
            if (!((metadataValue != null ? metadataValue.value() : null) instanceof Fight)) {
                return null;
            }

            Object rawFight = metadataValue.value();
            Intrinsics.checkNotNull(rawFight,
                    "null cannot be cast to non-null type ga.strikepractice.fights.Fight");
            return (Fight) rawFight;
        }

        public final boolean isSoilBlock(Block b) {
            Material type = b.getType();
            return type == Material.GRASS || type == Material.MYCEL || type == Material.DIRT && b.getData() == 2;
        }
    }
}
