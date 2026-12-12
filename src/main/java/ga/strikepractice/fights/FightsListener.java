package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.events.FightDeathEvent;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.party.Party;
import ga.strikepractice.playerkits.kiteditor.KitEditorGUI;
import ga.strikepractice.tools.BlockTools;
import ga.strikepractice.tools.EventTools;
import ga.strikepractice.utils.PlayerInventory;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.Teleporter;
import ga.strikepractice.utils.VersionUtil;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class FightsListener implements Listener {
    public static final String ITEM_DROP_META = "StrikePracticeItemDrop";
    private static final String NEXT_RESPAWN_LOCATION_META = "SP_nextRespawnLocation";
    public static final String DEAD_OVERRIDE_META = "StrikePracticeFightInventoryDeadOverride";
    private final StrikePractice plugin;
    private final boolean fixBotDamage;
    private final int buildLimit;
    private final boolean allowRodBoosting;

    private final Map<UUID, FightsListener.DamageRecord> lastDamagers = new HashMap<>();

    private final Map<FightsListener.BlockPos, UUID> placedBlocks = new HashMap<>();

    public FightsListener(StrikePractice plugin) {
        this.plugin = plugin;
        this.allowRodBoosting = plugin.getConfiguration().getBoolean("party.allow-rod-boosting");
        this.buildLimit = plugin.getConfiguration().getInt("build-limit");
        this.fixBotDamage = plugin.getConfiguration().getBoolean("fix-bot-damage")
                && plugin.getBotManager() != null && !plugin.getBotManager().isModernBotsEnabled();
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        if (event.getDamager() instanceof Player) {
            Player attacker = (Player) event.getDamager();
            Player entity = (Player) event.getEntity();
            if (attacker != entity) {
                Party party = Party.getParty(attacker);
                Party otherParty = Party.getParty(entity);
                if (party != null && otherParty != null) {
                    Fight fight = AbstractFight.getCurrentFight(attacker);
                    if (party.getOwner().equals(otherParty.getOwner()) && (fight instanceof PartyVsParty
                            || fight instanceof PartyVsBots || this.isSameTeam(attacker,
                            entity, AbstractFight.getCurrentFight(attacker)))) {
                        event.setCancelled(true);
                    }
                }
            }
        } else if (event.getDamager() instanceof Projectile
                && ((Projectile) event.getDamager()).getShooter() instanceof Player) {
            if (event.getDamager() instanceof FishHook && this.allowRodBoosting) {
                return;
            }
            Player attacker = (Player) ((Projectile) event.getDamager()).getShooter();
            Player entity = (Player) event.getEntity();
            if (attacker != entity) {
                Party party = Party.getParty(attacker);
                Party otherParty = Party.getParty(entity);
                if (party != null && otherParty != null) {
                    Fight fight = AbstractFight.getCurrentFight(attacker);
                    if (party.getOwner().equals(otherParty.getOwner()) && (fight instanceof PartyVsParty
                            || fight instanceof PartyVsBots || this.isSameTeam(attacker,
                            entity, AbstractFight.getCurrentFight(attacker)))) {
                        event.setCancelled(true);
                    }
                }
            }
        }
        if (!(this.fixBotDamage && event.getDamager() instanceof HumanEntity)) {
            return;
        }

        Fight fight = AbstractFight.getCurrentFight(event.getDamager().getUniqueId());
        if (!(fight instanceof BotFight && Bukkit.getPlayer(event.getDamager().getUniqueId()) == null)) {
            return;
        }

        event.setDamage(event.getDamage()
                + CitizensNPC.getDamage(((HumanEntity) event.getDamager()).getInventory().getItemInHand()));
    }

    private boolean isSameTeam(Player firstPlayer, Player secondPlayer, Fight fight) {
        if (!(fight instanceof PartySplit)) {
            return false;
        }
        PartySplit partySplit = (PartySplit) fight;
        return partySplit.alive.contains(firstPlayer.getName()) && partySplit.alive.contains(secondPlayer.getName())
                || partySplit.alive2.contains(firstPlayer.getName())
                && partySplit.alive2.contains(secondPlayer.getName());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (fight != null) {
            if (fight instanceof BestOfFight) {
                ((BestOfFight) fight).setBestOf(null);
            }
            fight.handleDeath(event.getPlayer());
        }
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(event.getPlayer());
        }
        this.lastDamagers.remove(event.getPlayer().getUniqueId());
        event.getPlayer().removeMetadata("SP_nextRespawnLocation", this.plugin);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (event.getPlayer().hasMetadata("StrikePracticeProtected")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onPlayerPickupItem(PlayerPickupItemEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (fight != null && fight.hasEnded() && !PlayerInventory.isInventoryModDisabled()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (!(fight != null && fight.getKit() != null && fight.getKit().isBuild())) {
            return;
        }

        int blockY = event.getBlock().getY() - fight.getArena().getCenter().getBlockY();
        if (blockY > this.buildLimit) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onWaterPlace(PlayerBucketEmptyEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (!(fight != null && fight.getKit() != null && fight.getKit().isBuild())) {
            return;
        }

        int blockY = event.getBlockClicked().getY() - fight.getArena().getCenter().getBlockY();
        if (blockY > this.buildLimit) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player && event.getFoodLevel() < 20)) {
            return;
        }

        BattleKit kit = BattleKit.getCurrentKit(event.getEntity());
        if (kit != null && kit.isNoHunger()) {
            event.setFoodLevel(20);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player entity = (Player) event.getEntity();
        Fight fight = AbstractFight.getCurrentFight(entity);
        if (fight == null) {
            return;
        }

        if (fight.hasEnded()) {
            event.setCancelled(true);
        } else if (fight instanceof BestOfFight && ((BestOfFight) fight).isBreakTime()) {
            event.setCancelled(true);
        } else {
            Player damager = this.resolveDamager(event);
            if (damager != null) {
                this.lastDamagers.put(entity.getUniqueId(),
                        new FightsListener.DamageRecord(damager.getUniqueId(), System.currentTimeMillis() + 8000L));
            }
            if (!(entity.getHealth() - event.getFinalDamage() <= 0.0)) {
                return;
            }

            if (fight.getKit() != null && fight.getKit().isBoxing()) {
                return;
            }
            boolean hasTotem = PlayerInventory.hasTotem(entity);
            SPDebugger.debug("Took more damage than health, has totem: " + hasTotem);
            BestOf bestOf = fight instanceof BestOfFight ? ((BestOfFight) fight).getBestOf() : null;
            boolean multiRound = bestOf != null && bestOf.getRounds() > 1
                    && !this.endsBestOfNow(fight, entity, bestOf);
            boolean legacyDeathTransition = this.plugin.getConfiguration().getBoolean("legacy-death-transition");
            if (!hasTotem && (!legacyDeathTransition || multiRound)) {
                event.setDamage(0.0);
                entity.setMetadata("StrikePracticeFightInventoryDeadOverride",
                        new FixedMetadataValue(this.plugin, true));
                try {
                    if (!(fight instanceof Duel) && !(fight instanceof BotDuel)) {
                        PlayerInventory.dropInventory(
                                entity, this.plugin.getConfiguration().getInt("remove-drops") * 20);
                    }
                    if (fight instanceof BotFight && Bukkit.getPlayer(entity.getUniqueId()) == null) {
                        ((BotFight) fight).handleBotDeath(entity);
                    } else {
                        fight.handleDeath(entity);
                    }
                    Player player = damager == null ? this.getRecentDamager(entity) : damager;
                    this.lastDamagers.remove(entity.getUniqueId());
                    if (player != null && player.getUniqueId().equals(entity.getUniqueId())) {
                        player = null;
                    }
                    Bukkit.getPluginManager().callEvent(new FightDeathEvent(entity, player, fight, !multiRound));
                    if (!multiRound) {
                        this.handlePostDeath(entity, fight, false);
                    }
                    if (player == null || player.getUniqueId().equals(entity.getUniqueId())) {
                        return;
                    }
                    Player targetPlayer = player;
                    BattleKit kit = fight.getKit();
                    if (kit != null && kit.isKillRegen()) {
                        Scheduler.runLater(() -> {
                            if (!targetPlayer.isDead() && fight.isActiveFighter(targetPlayer)) {
                                targetPlayer.setHealth(targetPlayer.getMaxHealth());
                                KitEditorGUI.KitEditorSession kitEditorSession =
                                        KitEditorGUI.selectedKits.get(targetPlayer.getUniqueId());
                                Fight currentFight = AbstractFight.getCurrentFight(targetPlayer);
                                BattleKit selectedKit = null;
                                if ((kit.isEditable() || kit.getMergedEditor() != null) && kitEditorSession != null
                                        && kitEditorSession.getFight() == currentFight) {
                                    selectedKit = this.plugin.getPlayerKitsHandler().getPlayerKits(targetPlayer)
                                        .getEditedKit(kitEditorSession.getKitName());
                                }
                                if (selectedKit == null) {
                                    selectedKit = kit;
                                }
                                kit.giveKitStuff(targetPlayer, selectedKit);
                                SPDebugger.debug("Applied killregen for " + targetPlayer.getName()
                                        + "(" + selectedKit.getName() + ") after killing " + entity.getName());
                            }
                        },
                        2L);
                        return;
                    }
                } finally {
                    entity.removeMetadata("StrikePracticeFightInventoryDeadOverride", this.plugin);
                }
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getPlayer().hasMetadata("StrikePracticeProtected") && event.getPlayer().getItemInHand() != null) {
            int durability = event.getPlayer().getItemInHand().getDurability();
            if (durability == 16421 || durability == 16389 || durability == 2586) {
                event.setCancelled(true);
            }
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block clickedBlock = event.getClickedBlock();
        if (!(clickedBlock != null && VersionUtil.isOrOver(1, 21, 0)
                && BlockTools.isAnchorExploding(clickedBlock))) {
            return;
        }

        Location location = clickedBlock.getLocation();
        FightsListener.BlockPos blockPos = FightsListener.BlockPos.fromLocation(location);
        this.placedBlocks.put(blockPos, event.getPlayer().getUniqueId());
        Scheduler.runLater(() -> this.placedBlocks.remove(blockPos), 10L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        if (event.isNewChunk()) {
            return;
        }

        for (Entity entity : event.getChunk().getEntities()) {
            if (entity instanceof Item && entity.hasMetadata("StrikePracticeItemDrop")) {
                entity.remove();
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (fight != null && fight.hasEnded()) {
            event.setCancelled(true);
        } else if (event.getPlayer().hasMetadata("StrikePracticeProtected")) {
            event.setCancelled(true);
        } else if (fight != null) {
            Item item = event.getItemDrop();
            item.setMetadata("StrikePracticeItemDrop", new FixedMetadataValue(this.plugin, true));
            Scheduler.runLater(() -> {
                if (!item.isDead()) {
                    item.remove();
                }
            },
            this.plugin.getConfiguration().getInt("remove-drops").intValue() * 20L);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(final EntityDeathEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getEntity().getUniqueId());
        if (!(fight != null && event.getDrops() != null)) {
            return;
        }

        int removeDrops = this.plugin.getConfiguration().getInt("remove-drops") * 20;
        if (!StrikePractice.disabling) {
            PlayerInventory.dropItems(event.getEntity(), event.getDrops(), removeDrops);
        }
        if (fight instanceof BotFight && Bukkit.getPlayer(event.getEntity().getUniqueId()) == null) {
            if (fight instanceof BotDuel && ((BotDuel) fight).getBestOf() != null
                    && !((BotDuel) fight).getBestOf().endsNow(event.getEntity().getUniqueId())) {
                event.getDrops().clear();
            }
            ((BotFight) fight).handleBotDeath(event.getEntity());
            final LivingEntity livingEntity = event.getEntity();
            (new BukkitRunnable() {
                public void run() {
                    if (livingEntity == null) {
                        return;
                    }

                    livingEntity.teleport(event.getEntity().getLocation().subtract(0.0, 10.0, 0.0));
                }
            }).runTaskLater(this.plugin, 10L);
        } else if (event.getEntity() instanceof Player) {
            Player entity = (Player) event.getEntity();
            this.lastDamagers.remove(entity.getUniqueId());
            if (fight.getArena() == null || fight.getArena().getCenter() == null) {
                return;
            }
            fight.handleDeath(entity);
            Bukkit.getPluginManager().callEvent(new FightDeathEvent(entity, entity.getKiller(), fight, true));
            this.handlePostDeath(entity, fight, true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        SPDebugger.debug("Handling respawn location for " + event.getPlayer().getName());
        if (!(event.getPlayer().hasMetadata("SP_nextRespawnLocation")
                && this.plugin.getConfiguration().getBoolean("death.respawn-in-arena"))) {
            return;
        }

        MetadataValue metadataValue = this.plugin.getMetadata(event.getPlayer(), "SP_nextRespawnLocation");
        if (metadataValue != null) {
            if (metadataValue.value() != null && metadataValue.value() instanceof Location) {
                event.setRespawnLocation((Location) metadataValue.value());
            } else {
                Bukkit.getLogger().info("Respawn location was invalid: " + metadataValue);
            }
        }
        event.getPlayer().removeMetadata("SP_nextRespawnLocation", this.plugin);
    }

    @EventHandler
    public void onSignChange(SignChangeEvent event) {
        Player player = event.getPlayer();
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null && fight.hasStarted() && !fight.hasEnded()) {
            event.setCancelled(true);
        }
    }

    private void setRespawnLocation(Player player, Location location) {
        SPDebugger.debug("Setting respawn location for " + player.getName() + " to " + location);
        player.setMetadata("SP_nextRespawnLocation", new FixedMetadataValue(this.plugin, location));
    }

    private void handlePostDeath(final Player player, final Fight fight, boolean respawn) {
        QueueManager.updateInventories();
        if (!(fight.getArena() != null && fight.getArena().getCenter() != null)) {
            return;
        }

        final Location location = player.getLocation().add(0.0, 2.0, 0.0);
        if (fight.allowSpectating()) {
            if (respawn && !PvPEvent.isInEvent(player)) {
                this.setRespawnLocation(player, location);
            }
            if (respawn) {
                int waitBeforeSpectator = Math.max(2,
                        this.plugin.getConfiguration().getInt("wait-before-spectator") + 2);
                (new BukkitRunnable() {
                    public void run() {
                        FightsListener.this.plugin.getSpectatorHandler().addSpectator(player, fight);
                        Teleporter.teleport(player, location);
                    }
                }).runTaskLater(this.plugin, waitBeforeSpectator);
            } else {
                Scheduler.runSync(() -> this.plugin.getSpectatorHandler().addSpectator(player, fight));
            }
        } else {
            (new BukkitRunnable() {
                public void run() {
                    FightsListener.this.plugin.practiceUtils.lobby(player);
                }
            }).runTaskLater(this.plugin, 1L);
        }
    }

    private boolean endsBestOfNow(Fight fight, Player player, BestOf bestOf) {
        if (fight instanceof PartySplit) {
            PartySplit partySplit = (PartySplit) fight;
            if (partySplit.getTeam1() != null && partySplit.getTeam1().contains(player.getName())) {
                return partySplit.getAlive1().size() <= 1 && bestOf.endsNow(partySplit.getTeam1BestOfId());
            }
            if (partySplit.getTeam2() != null && partySplit.getTeam2().contains(player.getName())) {
                return partySplit.getAlive2().size() <= 1 && bestOf.endsNow(partySplit.getTeam2BestOfId());
            }
        } else if (fight instanceof PartyVsBots) {
            PartyVsBots partyVsBots = (PartyVsBots) fight;
            return partyVsBots.getAlivePlayers().size() <= 1 && bestOf.endsNow(partyVsBots.getPartyBestOfId());
        }
        return bestOf.endsNow(player.getUniqueId());
    }

    private Player resolveDamager(EntityDamageEvent event) {
        if (VersionUtil.isOrOver(1, 20, 4)) {
            Player damageCauser = EventTools.getDamageCauser(event);
            if (damageCauser != null) {
                return damageCauser;
            }
        }
        if (event instanceof EntityDamageByEntityEvent) {
            EntityDamageByEntityEvent otherEvent = (EntityDamageByEntityEvent) event;
            Entity entity = otherEvent.getDamager();
            return this.resolvePlayerFromEntity(entity);
        }
        if (event instanceof EntityDamageByBlockEvent) {
            EntityDamageByBlockEvent otherEvent = (EntityDamageByBlockEvent) event;
            Block damager = otherEvent.getDamager();
            Location damageLocation = VersionUtil.isOrOver(1, 20, 4)
                    ? EventTools.getDamageLocation(otherEvent) : null;
            Location location = damager != null ? damager.getLocation()
                    : (damageLocation != null ? damageLocation.clone() : null);
            if (location != null) {
                location.setWorld(event.getEntity().getWorld());
                UUID playerId = this.placedBlocks.get(FightsListener.BlockPos.fromLocation(location));
                if (playerId != null) {
                    return Bukkit.getPlayer(playerId);
                }
            }
        }
        return null;
    }

    private Player resolvePlayerFromEntity(Entity entity) {
        if (entity instanceof Player) {
            return (Player) entity;
        }
        if (entity instanceof Projectile) {
            Projectile projectile = (Projectile) entity;
            if (projectile.getShooter() instanceof Player) {
                return (Player) projectile.getShooter();
            }
        }
        return null;
    }

    private Player getRecentDamager(Player player) {
        FightsListener.DamageRecord damageRecord = this.lastDamagers.get(player.getUniqueId());
        if (damageRecord != null && damageRecord.isValid()) {
            return Bukkit.getPlayer(damageRecord.getDamagerUuid());
        }
        this.lastDamagers.remove(player.getUniqueId());
        return null;
    }

    private static final class BlockPos {
        private final int x;
        private final int y;
        private final int z;
        private final World world;

        private BlockPos(int x, int y, int z, World world) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.world = world;
        }

        static FightsListener.BlockPos fromLocation(Location location) {
            return new FightsListener.BlockPos(location.getBlockX(), location.getBlockY(),
                    location.getBlockZ(), location.getWorld());
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof FightsListener.BlockPos)) {
                return false;
            }
            FightsListener.BlockPos blockPos = (FightsListener.BlockPos) other;
            return this.x == blockPos.x && this.y == blockPos.y && this.z == blockPos.z
                    && Objects.equals(this.world, blockPos.world);
        }

        @Override
        public String toString() {
            return "BlockVec{x=" + this.x + ", y=" + this.y + ", z=" + this.z
                    + ", world=" + (this.world != null ? this.world.getName() : "null") + '}';
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.x, this.y, this.z, this.world);
        }
    }

    public static final class DamageRecord {
        private final UUID damagerUuid;
        private final long expiresAt;

        public DamageRecord(UUID damagerUuid, long expiresAt) {
            this.damagerUuid = damagerUuid;
            this.expiresAt = expiresAt;
        }

        public UUID getDamagerUuid() {
            return this.damagerUuid;
        }

        public boolean isValid() {
            return System.currentTimeMillis() <= this.expiresAt;
        }
    }
}
