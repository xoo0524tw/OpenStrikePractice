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

    public FightsListener(StrikePractice var1) {
        this.plugin = var1;
        this.allowRodBoosting = var1.getConfiguration().getBoolean("party.allow-rod-boosting");
        this.buildLimit = var1.getConfiguration().getInt("build-limit");
        this.fixBotDamage =
                var1.getConfiguration().getBoolean("fix-bot-damage")
                        && var1.getBotManager() != null
                        && !var1.getBotManager().isModernBotsEnabled();
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent var1) {
        if (var1.getEntity() instanceof Player) {
            if (var1.getDamager() instanceof Player) {
                Player var7 = (Player) var1.getDamager();
                Player var9 = (Player) var1.getEntity();
                if (var7 != var9) {
                    Party var10 = Party.getParty(var7);
                    Party var11 = Party.getParty(var9);
                    if (var10 != null && var11 != null) {
                        Fight var12 = AbstractFight.getCurrentFight(var7);
                        if (var10.getOwner().equals(var11.getOwner())
                                && (var12 instanceof PartyVsParty
                                        || var12 instanceof PartyVsBots
                                        || this.isSameTeam(
                                                var7, var9, AbstractFight.getCurrentFight(var7)))) {
                            var1.setCancelled(true);
                        }
                    }
                }
            } else if (var1.getDamager() instanceof Projectile
                    && ((Projectile) var1.getDamager()).getShooter() instanceof Player) {
                if (var1.getDamager() instanceof FishHook && this.allowRodBoosting) {
                    return;
                }
                Player var2 = (Player) ((Projectile) var1.getDamager()).getShooter();
                Player var3 = (Player) var1.getEntity();
                if (var2 != var3) {
                    Party var4 = Party.getParty(var2);
                    Party var5 = Party.getParty(var3);
                    if (var4 != null && var5 != null) {
                        Fight var6 = AbstractFight.getCurrentFight(var2);
                        if (var4.getOwner().equals(var5.getOwner())
                                && (var6 instanceof PartyVsParty
                                        || var6 instanceof PartyVsBots
                                        || this.isSameTeam(
                                                var2, var3, AbstractFight.getCurrentFight(var2)))) {
                            var1.setCancelled(true);
                        }
                    }
                }
            }
            if (this.fixBotDamage && var1.getDamager() instanceof HumanEntity) {
                Fight var8 = AbstractFight.getCurrentFight(var1.getDamager().getUniqueId());
                if (var8 instanceof BotFight
                        && Bukkit.getPlayer(var1.getDamager().getUniqueId()) == null) {
                    var1.setDamage(
                            var1.getDamage()
                                    + CitizensNPC.getDamage(
                                            ((HumanEntity) var1.getDamager())
                                                    .getInventory()
                                                    .getItemInHand()));
                }
            }
        }
    }

    private boolean isSameTeam(Player var1, Player var2, Fight var3) {
        if (!(var3 instanceof PartySplit)) {
            return false;
        }
        PartySplit var4 = (PartySplit) var3;
        return var4.alive.contains(var1.getName()) && var4.alive.contains(var2.getName())
                || var4.alive2.contains(var1.getName()) && var4.alive2.contains(var2.getName());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
        if (var2 != null) {
            if (var2 instanceof BestOfFight) {
                ((BestOfFight) var2).setBestOf(null);
            }
            var2.handleDeath(var1.getPlayer());
        }
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(var1.getPlayer());
        }
        this.lastDamagers.remove(var1.getPlayer().getUniqueId());
        var1.getPlayer().removeMetadata("SP_nextRespawnLocation", this.plugin);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent var1) {
        if (var1.getPlayer().hasMetadata("StrikePracticeProtected")) {
            var1.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onPlayerPickupItem(PlayerPickupItemEvent var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
        if (var2 != null && var2.hasEnded() && !PlayerInventory.isInventoryModDisabled()) {
            var1.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
        if (var2 != null && var2.getKit() != null && var2.getKit().isBuild()) {
            int var3 = var1.getBlock().getY() - var2.getArena().getCenter().getBlockY();
            if (var3 > this.buildLimit) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onWaterPlace(PlayerBucketEmptyEvent var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
        if (var2 != null && var2.getKit() != null && var2.getKit().isBuild()) {
            int var3 = var1.getBlockClicked().getY() - var2.getArena().getCenter().getBlockY();
            if (var3 > this.buildLimit) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent var1) {
        if (var1.getEntity() instanceof Player && var1.getFoodLevel() < 20) {
            BattleKit var2 = BattleKit.getCurrentKit(var1.getEntity());
            if (var2 != null && var2.isNoHunger()) {
                var1.setFoodLevel(20);
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onPlayerDamage(EntityDamageEvent var1) {
        if (var1.getEntity() instanceof Player) {
            Player var2 = (Player) var1.getEntity();
            Fight var3 = AbstractFight.getCurrentFight(var2);
            if (var3 != null) {
                if (var3.hasEnded()) {
                    var1.setCancelled(true);
                } else if (var3 instanceof BestOfFight && ((BestOfFight) var3).isBreakTime()) {
                    var1.setCancelled(true);
                } else {
                    Player var4 = this.resolveDamager(var1);
                    if (var4 != null) {
                        this.lastDamagers.put(
                                var2.getUniqueId(),
                                new FightsListener.DamageRecord(
                                        var4.getUniqueId(), System.currentTimeMillis() + 8000L));
                    }
                    if (var2.getHealth() - var1.getFinalDamage() <= 0.0) {
                        if (var3.getKit() != null && var3.getKit().isBoxing()) {
                            return;
                        }
                        boolean var5 = PlayerInventory.hasTotem(var2);
                        SPDebugger.debug("Took more damage than health, has totem: " + var5);
                        BestOf var6 =
                                var3 instanceof BestOfFight
                                        ? ((BestOfFight) var3).getBestOf()
                                        : null;
                        boolean var7 =
                                var6 != null
                                        && var6.getRounds() > 1
                                        && !this.endsBestOfNow(var3, var2, var6);
                        boolean var8 =
                                this.plugin
                                        .getConfiguration()
                                        .getBoolean("legacy-death-transition");
                        if (!var5 && (!var8 || var7)) {
                            var1.setDamage(0.0);
                            var2.setMetadata(
                                    "StrikePracticeFightInventoryDeadOverride",
                                    new FixedMetadataValue(this.plugin, true));
                            try {
                                if (!(var3 instanceof Duel) && !(var3 instanceof BotDuel)) {
                                    PlayerInventory.dropInventory(
                                            var2,
                                            this.plugin.getConfiguration().getInt("remove-drops")
                                                    * 20);
                                }
                                if (var3 instanceof BotFight
                                        && Bukkit.getPlayer(var2.getUniqueId()) == null) {
                                    ((BotFight) var3).handleBotDeath(var2);
                                } else {
                                    var3.handleDeath(var2);
                                }
                                Player var9 = var4 == null ? this.getRecentDamager(var2) : var4;
                                this.lastDamagers.remove(var2.getUniqueId());
                                if (var9 != null && var9.getUniqueId().equals(var2.getUniqueId())) {
                                    var9 = null;
                                }
                                Bukkit.getPluginManager()
                                        .callEvent(new FightDeathEvent(var2, var9, var3, !var7));
                                if (!var7) {
                                    this.handlePostDeath(var2, var3, false);
                                }
                                if (var9 == null || var9.getUniqueId().equals(var2.getUniqueId())) {
                                    return;
                                }
                                Player var10 = var9;
                                BattleKit var11 = var3.getKit();
                                if (var11 != null && var11.isKillRegen()) {
                                    Scheduler.runLater(
                                            () -> {
                                                if (!var10.isDead()
                                                        && var3.isActiveFighter(var10)) {
                                                    var10.setHealth(var10.getMaxHealth());
                                                    KitEditorGUI.KitEditorSession var5x =
                                                            KitEditorGUI.selectedKits.get(
                                                                    var10.getUniqueId());
                                                    Fight var6x =
                                                            AbstractFight.getCurrentFight(var10);
                                                    BattleKit var7x = null;
                                                    if ((var11.isEditable()
                                                                    || var11.getMergedEditor()
                                                                            != null)
                                                            && var5x != null
                                                            && var5x.getFight() == var6x) {
                                                        var7x =
                                                                this.plugin
                                                                        .getPlayerKitsHandler()
                                                                        .getPlayerKits(var10)
                                                                        .getEditedKit(
                                                                                var5x.getKitName());
                                                    }
                                                    if (var7x == null) {
                                                        var7x = var11;
                                                    }
                                                    var11.giveKitStuff(var10, var7x);
                                                    SPDebugger.debug(
                                                            "Applied killregen for "
                                                                    + var10.getName()
                                                                    + "("
                                                                    + var7x.getName()
                                                                    + ") after killing "
                                                                    + var2.getName());
                                                }
                                            },
                                            2L);
                                    return;
                                }
                            } finally {
                                var2.removeMetadata(
                                        "StrikePracticeFightInventoryDeadOverride", this.plugin);
                            }
                            return;
                        }
                    }
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent var1) {
        if (var1.getPlayer().hasMetadata("StrikePracticeProtected")
                && var1.getPlayer().getItemInHand() != null) {
            int var2 = var1.getPlayer().getItemInHand().getDurability();
            if (var2 == 16421 || var2 == 16389 || var2 == 2586) {
                var1.setCancelled(true);
            }
        }
        if (var1.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Block var5 = var1.getClickedBlock();
            if (var5 != null
                    && VersionUtil.isOrOver(1, 21, 0)
                    && BlockTools.isAnchorExploding(var5)) {
                Location var3 = var5.getLocation();
                FightsListener.BlockPos var4 = FightsListener.BlockPos.fromLocation(var3);
                this.placedBlocks.put(var4, var1.getPlayer().getUniqueId());
                Scheduler.runLater(() -> this.placedBlocks.remove(var4), 10L);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent var1) {
        if (!var1.isNewChunk()) {
            for (Entity var5 : var1.getChunk().getEntities()) {
                if (var5 instanceof Item && var5.hasMetadata("StrikePracticeItemDrop")) {
                    var5.remove();
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
        if (var2 != null && var2.hasEnded()) {
            var1.setCancelled(true);
        } else if (var1.getPlayer().hasMetadata("StrikePracticeProtected")) {
            var1.setCancelled(true);
        } else if (var2 != null) {
            Item var3 = var1.getItemDrop();
            var3.setMetadata("StrikePracticeItemDrop", new FixedMetadataValue(this.plugin, true));
            Scheduler.runLater(
                    () -> {
                        if (!var3.isDead()) {
                            var3.remove();
                        }
                    },
                    this.plugin.getConfiguration().getInt("remove-drops").intValue() * 20L);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(final EntityDeathEvent var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1.getEntity().getUniqueId());
        if (var2 != null && var1.getDrops() != null) {
            int var3 = this.plugin.getConfiguration().getInt("remove-drops") * 20;
            if (!StrikePractice.disabling) {
                PlayerInventory.dropItems(var1.getEntity(), var1.getDrops(), var3);
            }
            if (var2 instanceof BotFight
                    && Bukkit.getPlayer(var1.getEntity().getUniqueId()) == null) {
                if (var2 instanceof BotDuel
                        && ((BotDuel) var2).getBestOf() != null
                        && !((BotDuel) var2).getBestOf().endsNow(var1.getEntity().getUniqueId())) {
                    var1.getDrops().clear();
                }
                ((BotFight) var2).handleBotDeath(var1.getEntity());
                final LivingEntity var5 = var1.getEntity();
                (new BukkitRunnable() {

                            public void run() {
                                if (var5 != null) {
                                    var5.teleport(
                                            var1.getEntity()
                                                    .getLocation()
                                                    .subtract(0.0, 10.0, 0.0));
                                }
                            }
                        })
                        .runTaskLater(this.plugin, 10L);
            } else if (var1.getEntity() instanceof Player) {
                Player var4 = (Player) var1.getEntity();
                this.lastDamagers.remove(var4.getUniqueId());
                if (var2.getArena() == null || var2.getArena().getCenter() == null) {
                    return;
                }
                var2.handleDeath(var4);
                Bukkit.getPluginManager()
                        .callEvent(new FightDeathEvent(var4, var4.getKiller(), var2, true));
                this.handlePostDeath(var4, var2, true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent var1) {
        SPDebugger.debug("Handling respawn location for " + var1.getPlayer().getName());
        if (var1.getPlayer().hasMetadata("SP_nextRespawnLocation")
                && this.plugin.getConfiguration().getBoolean("death.respawn-in-arena")) {
            MetadataValue var2 =
                    this.plugin.getMetadata(var1.getPlayer(), "SP_nextRespawnLocation");
            if (var2 != null) {
                if (var2.value() != null && var2.value() instanceof Location) {
                    var1.setRespawnLocation((Location) var2.value());
                } else {
                    Bukkit.getLogger().info("Respawn location was invalid: " + var2);
                }
            }
            var1.getPlayer().removeMetadata("SP_nextRespawnLocation", this.plugin);
        }
    }

    @EventHandler
    public void onSignChange(SignChangeEvent var1) {
        Player var2 = var1.getPlayer();
        Fight var3 = AbstractFight.getCurrentFight(var2);
        if (var3 != null && var3.hasStarted() && !var3.hasEnded()) {
            var1.setCancelled(true);
        }
    }

    private void setRespawnLocation(Player var1, Location var2) {
        SPDebugger.debug("Setting respawn location for " + var1.getName() + " to " + var2);
        var1.setMetadata("SP_nextRespawnLocation", new FixedMetadataValue(this.plugin, var2));
    }

    private void handlePostDeath(final Player var1, final Fight var2, boolean var3) {
        QueueManager.updateInventories();
        if (var2.getArena() != null && var2.getArena().getCenter() != null) {
            final Location var4 = var1.getLocation().add(0.0, 2.0, 0.0);
            if (var2.allowSpectating()) {
                if (var3 && !PvPEvent.isInEvent(var1)) {
                    this.setRespawnLocation(var1, var4);
                }
                if (var3) {
                    int var5 =
                            Math.max(
                                    2,
                                    this.plugin.getConfiguration().getInt("wait-before-spectator")
                                            + 2);
                    (new BukkitRunnable() {

                                public void run() {
                                    FightsListener.this
                                            .plugin
                                            .getSpectatorHandler()
                                            .addSpectator(var1, var2);
                                    Teleporter.teleport(var1, var4);
                                }
                            })
                            .runTaskLater(this.plugin, var5);
                } else {
                    Scheduler.runSync(
                            () -> this.plugin.getSpectatorHandler().addSpectator(var1, var2));
                }
            } else {
                (new BukkitRunnable() {

                            public void run() {
                                FightsListener.this.plugin.practiceUtils.lobby(var1);
                            }
                        })
                        .runTaskLater(this.plugin, 1L);
            }
        }
    }

    private boolean endsBestOfNow(Fight var1, Player var2, BestOf var3) {
        if (var1 instanceof PartySplit) {
            PartySplit var4 = (PartySplit) var1;
            if (var4.getTeam1() != null && var4.getTeam1().contains(var2.getName())) {
                return var4.getAlive1().size() <= 1 && var3.endsNow(var4.getTeam1BestOfId());
            }
            if (var4.getTeam2() != null && var4.getTeam2().contains(var2.getName())) {
                return var4.getAlive2().size() <= 1 && var3.endsNow(var4.getTeam2BestOfId());
            }
        } else if (var1 instanceof PartyVsBots) {
            PartyVsBots var5 = (PartyVsBots) var1;
            return var5.getAlivePlayers().size() <= 1 && var3.endsNow(var5.getPartyBestOfId());
        }
        return var3.endsNow(var2.getUniqueId());
    }

    private Player resolveDamager(EntityDamageEvent var1) {
        if (VersionUtil.isOrOver(1, 20, 4)) {
            Player var2 = EventTools.getDamageCauser(var1);
            if (var2 != null) {
                return var2;
            }
        }
        if (var1 instanceof EntityDamageByEntityEvent) {
            EntityDamageByEntityEvent var8 = (EntityDamageByEntityEvent) var1;
            Entity var9 = var8.getDamager();
            return this.resolvePlayerFromEntity(var9);
        }
        if (var1 instanceof EntityDamageByBlockEvent) {
            EntityDamageByBlockEvent var7 = (EntityDamageByBlockEvent) var1;
            Block var3 = var7.getDamager();
            Location var4 = EventTools.getDamageLocation(var7);
            Location var5 =
                    var3 != null ? var3.getLocation() : (var4 != null ? var4.clone() : null);
            if (var5 != null) {
                var5.setWorld(var1.getEntity().getWorld());
                UUID var6 = this.placedBlocks.get(FightsListener.BlockPos.fromLocation(var5));
                if (var6 != null) {
                    return Bukkit.getPlayer(var6);
                }
            }
        }
        return null;
    }

    private Player resolvePlayerFromEntity(Entity var1) {
        if (var1 instanceof Player) {
            return (Player) var1;
        }
        if (var1 instanceof Projectile) {
            Projectile var2 = (Projectile) var1;
            if (var2.getShooter() instanceof Player) {
                return (Player) var2.getShooter();
            }
        }
        return null;
    }

    private Player getRecentDamager(Player var1) {
        FightsListener.DamageRecord var2 = this.lastDamagers.get(var1.getUniqueId());
        if (var2 != null && var2.isValid()) {
            return Bukkit.getPlayer(var2.getDamagerUuid());
        }
        this.lastDamagers.remove(var1.getUniqueId());
        return null;
    }

    private static final class BlockPos {

        private final int x;

        private final int y;

        private final int z;

        private final World world;

        private BlockPos(int var1, int var2, int var3, World var4) {
            this.x = var1;
            this.y = var2;
            this.z = var3;
            this.world = var4;
        }

        static FightsListener.BlockPos fromLocation(Location var0) {
            return new FightsListener.BlockPos(
                    var0.getBlockX(), var0.getBlockY(), var0.getBlockZ(), var0.getWorld());
        }

        @Override
        public boolean equals(Object var1) {
            if (!(var1 instanceof FightsListener.BlockPos)) {
                return false;
            }
            FightsListener.BlockPos var2 = (FightsListener.BlockPos) var1;
            return this.x == var2.x
                    && this.y == var2.y
                    && this.z == var2.z
                    && Objects.equals(this.world, var2.world);
        }

        @Override
        public String toString() {
            return "BlockVec{x="
                    + this.x
                    + ", y="
                    + this.y
                    + ", z="
                    + this.z
                    + ", world="
                    + (this.world != null ? this.world.getName() : "null")
                    + 125;
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.x, this.y, this.z, this.world);
        }
    }

    public static final class DamageRecord {

        private final UUID damagerUuid;

        private final long expiresAt;

        public DamageRecord(UUID var1, long var2) {
            this.damagerUuid = var1;
            this.expiresAt = var2;
        }

        public UUID getDamagerUuid() {
            return this.damagerUuid;
        }

        public boolean isValid() {
            return System.currentTimeMillis() <= this.expiresAt;
        }
    }
}
