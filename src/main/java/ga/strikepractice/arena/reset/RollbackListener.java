package ga.strikepractice.arena.reset;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultCachedBlockChange;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.utils.BlockDataUtil;
import ga.strikepractice.utils.Explosion;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;

import kotlin.jvm.functions.Function1;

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
import java.util.Objects;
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
    public final void onBlockFromTo(BlockFromToEvent event) {
        Fight fight = Companion.getFightFromBlock(event.getBlock());
        if (fight != null) {
            if (fight.hasEnded()) {
                event.setCancelled(true);
            } else if (!event.getToBlock().getType().isSolid()) {
                this.handleLiquidFlow(event, fight);
            }
        } else {
            fight = Companion.getFightFromBlock(event.getBlock());
            if (fight != null) {
                Fight activeFight = fight;
                this.handleLiquidFlow(event, activeFight);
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
    public final void onBucketEmpty(PlayerBucketEmptyEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (fight == null) {
            return;
        }

        Block blockClicked = event.getBlockClicked();
        BlockFace blockFace = event.getBlockFace();
        BlockDataUtil.Companion companion = BlockDataUtil.Companion;
        boolean waterloggable = companion.canBeWaterlogged(blockClicked) && event.getBucket() == Material.WATER_BUCKET;
        Block relative = blockClicked.getRelative(blockFace);
        Block block = !waterloggable ? relative : blockClicked;
        SPDebugger.Companion debugger = SPDebugger.Companion;
        boolean isNewSoilChange = false;
        SPDebugger.trace(event.getBucket() + " empty event: " + event.getPlayer().getName()
                + 32 + blockClicked.getType() + 32 + blockClicked.getLocation()
                + ", water loc=" + block.getLocation() + ", waterloggable=" + waterloggable);
        debugger = SPDebugger.Companion;
        isNewSoilChange = false;
        SPDebugger.trace("clicked == liquidBlock: "
                + Objects.equals(blockClicked.getLocation(), block.getLocation()));
        debugger = SPDebugger.Companion;
        isNewSoilChange = false;
        if (debugger.getDEBUG()) {
            Logger logger = Bukkit.getLogger();
            String playerName = event.getPlayer().getName();
            Location location = block.getLocation();
            Block affectedBlock = location == null ? null : location.getBlock();
            Material material = affectedBlock == null ? null : affectedBlock.getType();
            logger.info("[SP DEBUG] " + playerName + " emptied a bucket inside block " + material);
        }
        if (!fight.addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
            debugger = SPDebugger.Companion;
            isNewSoilChange = false;
            SPDebugger.debug("cancelled bucket empty event: cannot add block change (liquidBlock)");
            event.setCancelled(true);
            return;
        }
        Block blockBelow = block.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
        RollbackListener.Companion rollbackCompanion = Companion;
        if (rollbackCompanion.isSoilBlock(blockBelow)) {
            isNewSoilChange = fight.getBlockChangesMap().get(blockBelow.getLocation()) == null;
            if (!fight.addBlockChange(new DefaultCachedBlockChange(blockBelow.getLocation(), blockBelow))) {
                SPDebugger.debug("cancelled bucket empty event: cannot add block change (block below)");
                event.setCancelled(true);
                return;
            }
            if (isNewSoilChange) {
                blockBelow.setMetadata("StrikePracticePlacedInFightNonBreakableBlock",
                        (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, true)));
            }
        }
        block.setMetadata("StrikePracticePlacedInFight",
                (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, fight)));
    }

    @EventHandler(ignoreCancelled = true)
    public final void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null) {
            return;
        }

        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (fight == null) {
            return;
        }

        if (clickedBlock.getType() != Material.CHEST && clickedBlock.getType() != Material.TRAPPED_CHEST) {
            if (!ItemStackUtil.getAllowBedExplosion() || !ItemStackUtil.isBed(clickedBlock)) {
                String itemType = ItemStackUtil.getItemTypeName(event.getPlayer().getItemInHand());
                String blockTypeName = ItemStackUtil.getBlockTypeName(clickedBlock);
                if (itemType.endsWith("_AXE")) {
                    if (blockTypeName.contains("LOG") || blockTypeName.contains("WOOD")) {
                        SPDebugger.debug("cancelling log strip " + event.getPlayer().getName() + 32 + blockTypeName);
                        event.setCancelled(true);
                        return;
                    }
                    if ((blockTypeName.startsWith("OXIDIZED_")
                            || blockTypeName.startsWith("WEATHERED_")
                            || blockTypeName.startsWith("EXPOSED_"))
                            && blockTypeName.contains("COPPER")) {
                        SPDebugger.debug("cancelling copper scrape " + event.getPlayer().getName()
                                + 32 + blockTypeName);
                        event.setCancelled(true);
                        return;
                    }
                    if (blockTypeName.startsWith("WAXED_")
                            && blockTypeName.contains("COPPER")) {
                        SPDebugger.debug("cancelling copper unwax " + event.getPlayer().getName() + 32 + blockTypeName);
                        event.setCancelled(true);
                        return;
                    }
                }
                if (Objects.equals(itemType, "HONEYCOMB") && blockTypeName.contains("COPPER")
                        && !blockTypeName.startsWith("WAXED_")) {
                    SPDebugger.debug("cancelling copper waxing " + event.getPlayer().getName() + 32 + blockTypeName);
                    event.setCancelled(true);
                } else {
                    if (!itemType.endsWith("_SHOVEL")) {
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
                    SPDebugger.debug("cancelling shovel flatten " + event.getPlayer().getName() + 32 + blockTypeName);
                    event.setCancelled(true);
                }
            } else if (!fight.hasEnded() && (!(fight instanceof BestOfFight)
                    || !((BestOfFight) fight).isBreakTime())) {
                if (!(fight.getArena() != null && fight.getArena().hasCornersSet()
                        && fight.getKit() != null && fight.getKit().getBedExplosion() != null
                        && !fight.getKit().isBedwars())) {
                    return;
                }

                if (ItemStackUtil.removePlacedBed(clickedBlock, fight)) {
                    Explosion explosion = fight.getKit().getBedExplosion();
                    Objects.requireNonNull(explosion);
                    explosion.explode(clickedBlock.getLocation());
                } else {
                    event.setCancelled(true);
                    SPDebugger.debug("Could not explode a bed of the fight");
                }
            } else {
                event.setCancelled(true);
            }
        } else {
            if (!fight.addBlockChange(new DefaultCachedBlockChange(clickedBlock.getLocation(), clickedBlock))) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onExplosion(EntityExplodeEvent event) {
        Location location = event.getLocation();
        Entity entity = event.getEntity();
        Fight fight;
        if (entity instanceof Projectile && ((Projectile) entity).getShooter() instanceof Player) {
            ProjectileSource projectileSource = ((Projectile) entity).getShooter();
            Objects.requireNonNull(projectileSource,
                    "null cannot be cast to non-null type org.bukkit.entity.Player");
            fight = AbstractFight.getCurrentFight((Player) projectileSource);
        } else {
            fight = Companion.getFightFromBlock(event.getLocation().getBlock());
        }
        Fight activeFight = fight;
        if (activeFight != null) {
            boolean windCharge = Objects.equals(entity.getType().name(), "WIND_CHARGE");
            boolean cancel = activeFight.hasEnded();
            if (!cancel && !windCharge && activeFight.getArena() != null) {
                Arena arena = activeFight.getArena();
                List<Block> affectedBlocks = event.blockList();
                cancel = this.handleExplosionBlocks(arena, affectedBlocks);
            }
            if (cancel) {
                SPDebugger.debug("cancelled EntityExplodeEvent: in arena but cannot reset or fight finished");
                event.setCancelled(true);
            }
        } else {
            Arena arena = this.findArenaAt(location);
            if (arena != null && arena.isBuild() && arena.getCurrentFight() != null) {
                List<Block> affectedBlocks = event.blockList();
                if (this.handleExplosionBlocks(arena, affectedBlocks)) {
                    SPDebugger.debug("cancelled EntityExplodeEvent: in arena but cannot reset");
                    event.setCancelled(true);
                }
                return;
            }
            Boolean cancelExplosions = this.plugin.getConfiguration().getBoolean("cancel-explosions");
            if (cancelExplosions) {
                SPDebugger.debug("cancelled EntityExplodeEvent: outside arenas or arena is missing corners");
                event.setCancelled(true);
            }
        }
        SPDebugger.Companion companion = SPDebugger.Companion;
        SPDebugger.debug("Explosion at " + new SerializableLocation(location).toReadableString());
        SPDebugger.debug("Explosion status: cancelled=" + event.isCancelled());
    }

    @EventHandler
    public final void onBlockExplode(BlockExplodeEvent event) {
        SPDebugger.debug("BlockExplodeEvent detected");
        Arena arena = null;
        Fight fight = Companion.getFightFromBlock(event.getBlock());
        arena = fight != null ? fight.getArena() : null;
        if ((arena != null ? arena.getCurrentFight() : null) == null) {
            Location location = event.getBlock().getLocation();
            arena = this.findArenaAt(location);
        }
        Fight currentFight = arena == null ? null : arena.getCurrentFight();
        if (currentFight != null && currentFight.hasEnded()) {
            SPDebugger.debug("cancelled BlockExplodeEvent in " + arena.getName() + ": fight had already ended");
            event.setCancelled(true);
        }
        if (arena != null) {
            List<Block> affectedBlocks = event.blockList();
            this.handleExplosionBlocks(arena, affectedBlocks);
        } else {
            SPDebugger.Companion companion = SPDebugger.Companion;
            SPDebugger.debug("BlockExplodeEvent - did not find any arena for the location");
            Boolean cancelExplosions = this.plugin.getConfiguration().getBoolean("cancel-explosions");
            if (cancelExplosions) {
                SPDebugger.debug("cancelled BlockExplodeEvent");
                event.setCancelled(true);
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

        arena.getCurrentFight().getKit();
        blocks.removeIf(RollbackListener::isSoilBlock);
        SPDebugger.Companion companion = SPDebugger.Companion;
        if (companion.getDEBUG()) {
            Logger logger = Bukkit.getLogger();
            StringBuilder builder = new StringBuilder().append("[SP DEBUG] ");
            StringBuilder logBuilder = new StringBuilder()
                    .append("Saving explosion blocks for a later reset (total of ")
                    .append(blocks.size()).append(" blocks):");
            Iterable<Block> explosionBlocks = blocks;
            ArrayList<String> blockNames = new ArrayList<>(blocks.size());
            for (Object blockEntry : explosionBlocks) {
                Block block = (Block) blockEntry;
                blockNames.add(block.getType() + " / "
                        + new SerializableLocation(block.getLocation()).toReadableString());
            }
            String debugMessage = logBuilder.append(blockNames).toString();
            logger.info(builder.append(debugMessage).toString());
        }
        Iterable<Block> blocksToRecord = blocks;
        for (Object blockEntry : blocksToRecord) {
            Block block = (Block) blockEntry;
            if (!arena.getCurrentFight().addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
                return true;
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onPlace(BlockPlaceEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (fight == null) {
            return;
        }

        Block blockPlaced = event.getBlockPlaced();
        BlockState blockState = event.getBlockReplacedState();
        if (ItemStackUtil.isBed(blockPlaced)) {
            SPDebugger.Companion.debug("Bed break event for rollback: " + event.getPlayer().getName()
                    + 32 + blockPlaced.getType() + 32 + blockPlaced.getLocation());
            ItemStackUtil.WrappedBed wrappedBed = new ItemStackUtil.WrappedBed(blockPlaced);
            if (wrappedBed.isValid() && (!fight.addBlockChange(new DefaultCachedBlockChange(
                    wrappedBed.getFootPart().getLocation(), blockState.getType(), blockState.getRawData()))
                    || !fight.addBlockChange(new DefaultCachedBlockChange(wrappedBed.getHeadPart().getLocation(),
                    blockState.getType(), blockState.getRawData())))) {
                event.setCancelled(true);
            }
            return;
        }
        if (!fight.addBlockChange(new DefaultCachedBlockChange(blockPlaced.getLocation(),
                blockState.getType(), blockState.getRawData()))) {
            event.setCancelled(true);
            return;
        }
        Block block = blockPlaced.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
        RollbackListener.Companion companion = Companion;
        if (companion.isSoilBlock(block)
                && !fight.addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight == null) {
            return;
        }

        Block block = event.getBlock();
        if (ItemStackUtil.isBed(block)) {
            SPDebugger.Companion.debug("Bed break event for rollback: " + player.getName()
                    + 32 + block.getType() + 32 + block.getLocation());
            ItemStackUtil.WrappedBed wrappedBed = new ItemStackUtil.WrappedBed(block);
            if (wrappedBed.isValid() && (!fight.addBlockChange(new DefaultCachedBlockChange(
                    wrappedBed.getFootPart().getLocation(), wrappedBed.getFootPart()))
                    || !fight.addBlockChange(new DefaultCachedBlockChange(wrappedBed.getHeadPart().getLocation(),
                    wrappedBed.getHeadPart())))) {
                event.setCancelled(true);
            }
            return;
        }
        if (!fight.addBlockChange(new DefaultCachedBlockChange(block.getLocation(), block))) {
            event.setCancelled(true);
            return;
        }
        Block blockBelow = block.getLocation().subtract(0.0, 1.0, 0.0).getBlock();
        if (blockBelow.getType() == Material.DIRT
                && !fight.addBlockChange(new DefaultCachedBlockChange(blockBelow.getLocation(), blockBelow))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onBlockSpread(BlockSpreadEvent event) {
        Block block = event.getBlock();
        String blockTypeName = ItemStackUtil.getBlockTypeName(block);
        if (!blockTypeName.contains("COPPER")) {
            return;
        }

        Location location = block.getLocation();
        if (this.findArenaAt(location) != null) {
            event.setCancelled(true);
        }
    }

    private static final boolean invokePredicate(Function1 callback, Object argument) {
        return (Boolean) callback.invoke(argument);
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

            Object fightMetadata = metadataValue.value();
            Objects.requireNonNull(fightMetadata,
                    "null cannot be cast to non-null type ga.strikepractice.fights.Fight");
            return (Fight) fightMetadata;
        }

        public final boolean isSoilBlock(Block block) {
            Material type = block.getType();
            return type == Material.GRASS || type == Material.MYCEL || type == Material.DIRT && block.getData() == 2;
        }
    }
}
