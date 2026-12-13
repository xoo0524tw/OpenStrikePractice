package ga.strikepractice.fights.duel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.StrikePracticeAPI;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.playerkits.kiteditor.KitEditorGUI;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.SoundManager;
import ga.strikepractice.utils.Teleporter;
import ga.strikepractice.utils.VersionUtil;

import kotlin.Pair;
import kotlin.jvm.functions.Function1;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.metadata.Metadatable;
import org.bukkit.plugin.Plugin;
import org.bukkit.projectiles.ProjectileSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class BedWars implements Listener {
    public static final BedWars.Companion Companion = new BedWars.Companion();
    private static final Material[] COLORABLE_MATERIALS;

    private final void checkReloadArrows(Player player) {
        StrikePractice plugin = StrikePractice.getInstance();
        SPDebugger.Companion.debug("Checking if " + player.getName() + " needs arrows in /battlekit bedwars");
        Boolean bedwarsReloadArrows = plugin.getConfiguration().getBoolean("bedwars-reload-arrows");
        if (!bedwarsReloadArrows) {
            return;
        }

        BattleKit kit = BattleKit.getCurrentKit((Metadatable) player);
        if (!((kit != null ? kit.isBedwars() : false) || (kit != null ? kit.isBridges() : false))) {
            return;
        }

        boolean hasBow = containsMaterial(player.getInventory().getContents(), Material.BOW);
        boolean hasArrows = containsMaterial(player.getInventory().getContents(), Material.ARROW);
        SPDebugger.debug(player.getName() + " hasBow=" + hasBow + ", hasArrow=" + hasArrows + ' ');
        if (!(hasBow && !hasArrows)) {
            return;
        }

        PlayerInventory inventory = player.getInventory();
        ItemStack[] arrows = new ItemStack[] {new ItemStack(Material.ARROW)};
        inventory.addItem(arrows);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public final void onEntityShootBow(EntityShootBowEvent event) {
        checkNotNullParameter(event, "e");
        if (!(event.getProjectile() instanceof Projectile)) {
            return;
        }

        Entity entity = event.getProjectile();
        Objects.requireNonNull(entity, "null cannot be cast to non-null type org.bukkit.entity.Projectile");
        ProjectileSource projectileSource = ((Projectile) entity).getShooter();
        if (projectileSource instanceof Player) {
            Scheduler.runLater(() -> BedWars.reloadArrowsIfOnline(projectileSource, this), 100L);
        }
    }

    @EventHandler
    public final void onBlockBreak(BlockBreakEvent event) {
        checkNotNullParameter(event, "e");
        SPDebugger.Companion.trace(event.getPlayer().getName() + " broke " + event.getBlock().getType().name()
                + '/' + ItemStackUtil.getBlockTypeName(event.getBlock()));
        if (!ItemStackUtil.getBlockTypeName(event.getBlock()).contains("BED")) {
            Block block = event.getBlock();
            if ((block != null ? block.getType() : null) != Material.DRAGON_EGG) {
                return;
            }
        }
        SPDebugger.debug(event.getPlayer().getName() + " broke bed/dragon egg");
        Player player = event.getPlayer();
        if (StrikePractice.getInstance().getSpectatorHandler().isSpectator(player)) {
            return;
        }

        AbstractFight abstractFight = (AbstractFight) AbstractFight.getCurrentFight(player);
        if (abstractFight == null) {
            SPDebugger.debug("No fight found for " + player.getName() + " but they broke a bed??");
        } else {
            BattleKit kit = abstractFight.getKit();
            if (kit != null ? !kit.isBedwars() : true) {
                kit = abstractFight.getKit();
                if (kit != null ? !kit.isBridges() : true) {
                    return;
                }
            }
            if (!abstractFight.hasStarted()) {
                SPDebugger.debug(player.getName() + " broke bed but fight has not started yet, cancelling");
                event.setCancelled(true);
            } else {
                if (abstractFight.getKit().isBridges()) {
                    event.setCancelled(true);
                    BedWars.Companion bedWarsCompanion = Companion;
                    Location location = event.getBlock().getLocation();
                    bedWarsCompanion.tryScoreAtOpponentBase(location, player);
                } else {
                    SPDebugger.debug(event.getPlayer().getName() + " broke bed in *real* bedwars");
                    BedWars.Companion bedWarsCompanion = Companion;
                    int teamNumber = bedWarsCompanion.getTeamNumber(player, abstractFight);
                    Pair<Location, Location> pair = Companion.getSpawnPair(player, abstractFight);
                    Location location = pair.component1();
                    Location targetLocation = pair.component2();
                    Location otherLocation = event.getBlock().getLocation();
                    if (otherLocation.distanceSquared(location) < otherLocation.distanceSquared(targetLocation)) {
                        SPDebugger.debug(event.getPlayer().getName() + " broke their own bed in bedwars");
                        event.setCancelled(true);
                        return;
                    }
                    if (teamNumber == 1) {
                        if (abstractFight.isBed2Broken()) {
                            return;
                        }
                        abstractFight.setBed2Broken(true);
                        SPDebugger.debug(event.getPlayer().getName() + " broke bed2");
                    } else {
                        if (abstractFight.isBed1Broken()) {
                            return;
                        }
                        abstractFight.setBed1Broken(true);
                        SPDebugger.debug(event.getPlayer().getName() + " broke bed1");
                    }
                    SPDebugger.debug(event.getPlayer().getName() + " broke bed for first time in this fight");
                    SoundManager.playSound(player, "bedwars-bed-break");
                    StrikePractice plugin = StrikePractice.getInstance();
                    List<String> bedwarsBedBreakCommands =
                            plugin.getConfiguration().getStringList("bedwars-bed-break-commands");
                    List<String> opponents = abstractFight.getOpponents(player);
                    for (String playerName : opponents) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            SoundManager.playSound(targetPlayer, "bedwars-bed-break");
                            plugin.sendTitle((CommandSender) targetPlayer,
                                    "bed-broken-title", "bed-broken-subtitle");
                        }
                        if (bedwarsBedBreakCommands != null && !bedwarsBedBreakCommands.isEmpty()) {
                            for (String message : bedwarsBedBreakCommands) {
                                CommandSender sender = (CommandSender) Bukkit.getConsoleSender();
                                String formattedMessage = message.replace("<target>", playerName);
                                String name = player.getName();
                                Bukkit.dispatchCommand(sender,
                                        formattedMessage.replace("<player>", name));
                            }
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public final void onItemSpawn(ItemSpawnEvent event) {
        checkNotNullParameter(event, "e");
        if (ga.strikepractice.utils.PlayerInventory.Companion.isInventoryModDisabled()) {
            return;
        }

        if (ItemStackUtil.isBed(event.getEntity().getItemStack())) {
            SPDebugger.debug("Cancelled bed item spawn");
            event.setCancelled(true);
        }
    }

    @EventHandler
    public final void onPlayerPortal(PlayerPortalEvent event) {
        checkNotNullParameter(event, "e");
        Player player = event.getPlayer();
        Fight fight = AbstractFight.getCurrentFight(player);
        SPDebugger.Companion companion = SPDebugger.Companion;
        SPDebugger.debug(player.getName() + " entered portal");
        if (fight != null || StrikePractice.getInstance().getSpectatorHandler().isSpectator(player)) {
            event.setCancelled(true);
        }
        BattleKit portalKit = fight == null ? null : fight.getKit();
        if (portalKit == null || !portalKit.isBridges()) {
            return;
        }

        companion = SPDebugger.Companion;
        SPDebugger.debug(player.getName() + " entered portal in the bridge");
        BedWars.Companion bedWarsCompanion = Companion;
        Location location = player.getLocation();
        if (!bedWarsCompanion.tryScoreAtOpponentBase(location, player)) {
            companion = SPDebugger.Companion;
            SPDebugger.debug(player.getName() + " bridges portal win failed to handle (See above), Respawning..");
            Companion.respawn(player, fight);
        } else {
            companion = SPDebugger.Companion;
            SPDebugger.debug(player.getName() + " handle win handled");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onEntityExplode(EntityExplodeEvent event) {
        checkNotNullParameter(event, "e");
        event.blockList().removeIf(block -> block != null && block.getType() == Material.BED_BLOCK);
    }

    @EventHandler(ignoreCancelled = true)
    public final void onDamage(EntityDamageEvent event) {
        checkNotNullParameter(event, "e");
        if (!(event.getEntity() instanceof Damageable)) {
            return;
        }

        Entity entity = event.getEntity();
        Objects.requireNonNull(entity, "null cannot be cast to non-null type org.bukkit.entity.Damageable");
        double health = ((Damageable) entity).getHealth();
        if (!(event.getFinalDamage() >= health && event.getEntity() instanceof Player)) {
            return;
        }

        entity = event.getEntity();
        Objects.requireNonNull(entity, "null cannot be cast to non-null type org.bukkit.entity.Player");
        Player player = (Player) entity;
        Fight fight = StrikePractice.getAPI().getFight(player);
        if (!(fight != null && !fight.hasEnded() && fight.getKit() != null
                && (fight.getKit().isBedwars() || fight.getKit().isBridges()))) {
            return;
        }

        SPDebugger.debug(player.getName() + " would have died finalDamage=" + event.getFinalDamage()
                + " health=" + health + " but kit has bedwars enabled");
        if (!Companion.handleDeath(player, null)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public final void onPlayerBedEnter(PlayerBedEnterEvent event) {
        checkNotNullParameter(event, "e");
        BattleKit kit = StrikePractice.getAPI().getKit(event.getPlayer());
        if ((kit != null ? kit.isBedwars() : false) || (kit != null ? kit.isBridges() : false)) {
            event.setCancelled(true);
            SPDebugger.debug("StrikePractice cancelled sleeping in bed with the kit.");
        }
    }

    private static final void reloadArrowsIfOnline(ProjectileSource projectileSource, BedWars bedWars) {
        checkNotNullParameter(bedWars, "this$0");
        if (((Player) projectileSource).isOnline()) {
            bedWars.checkReloadArrows((Player) projectileSource);
        }
    }

    private static final boolean handleDeath(Function1 callback, Object deathContext) {
        checkNotNullParameter(callback, "$tmp0");
        return (Boolean) callback.invoke(deathContext);
    }

    public static final ChatColor getTeamColor(Player player) {
        return Companion.getTeamColor(player);
    }

    public static final ChatColor getOpponentColor(Player player) {
        return Companion.getOpponentColor(player);
    }

    public static final void colorArmorAndItems(Player player) {
        Companion.colorArmorAndItems(player);
    }

    public static final boolean handleDeath(Player player, Fight fight) {
        return Companion.handleDeath(player, fight);
    }

    public static final void respawn(Player player, Fight fight) {
        Companion.respawn(player, fight);
    }

    public static final Location getOwnSpawn(Player player, Fight fight) {
        return Companion.getOwnSpawn(player, fight);
    }

    public static final int getTeamNumber(Player player, Fight fight) {
        return Companion.getTeamNumber(player, fight);
    }

    public static final boolean handleDeathDefault(Player player) {
        return Companion.handleDeathDefault(player);
    }

    public static final void respawnDefault(Player player) {
        Companion.respawnDefault(player);
    }

    static {
        Material[] materials = new Material[] {Material.WOOL, Material.STAINED_CLAY};
        COLORABLE_MATERIALS = materials;
    }

    public static final class Companion {
        private Companion() {}

        public final ChatColor getTeamColor(Player player) {
            checkNotNullParameter(player, "p");
            boolean firstTeam = this.getTeamNumber(player, AbstractFight.getCurrentFight(player)) == 1;
            return firstTeam ? ChatColor.BLUE : ChatColor.RED;
        }

        public final ChatColor getOpponentColor(Player player) {
            checkNotNullParameter(player, "p");
            boolean firstTeam = this.getTeamNumber(player, AbstractFight.getCurrentFight(player)) == 1;
            return !firstTeam ? ChatColor.BLUE : ChatColor.RED;
        }

        public final void colorArmorAndItems(Player player) {
            checkNotNullParameter(player, "p");
            Fight fight = AbstractFight.getCurrentFight(player);
            if (fight == null) {
                return;
            }

            boolean blueTeam = this.getTeamNumber(player, fight) == 1;
            Color color = blueTeam ? Color.BLUE : Color.RED;
            int woolData = blueTeam ? 11 : 14;
            StrikePractice plugin = StrikePractice.getInstance();
            PlayerInventory inventory = player.getInventory();
            ItemStack[] items = inventory.getArmorContents();
            Object[] armorItems = items;
            int index = 0;
            for (int armorSlotCount = armorItems.length; index < armorSlotCount; index++) {
                Object armorEntry = armorItems[index];
                ItemStack item = (ItemStack) armorEntry;
                if ((item != null ? item.getItemMeta() : null) instanceof LeatherArmorMeta) {
                    ItemMeta meta = item.getItemMeta();
                    Objects.requireNonNull(meta,
                            "null cannot be cast to non-null type org.bukkit.inventory.meta.LeatherArmorMeta");
                    LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta) meta;
                    leatherArmorMeta.setColor(color);
                    item.setItemMeta((ItemMeta) leatherArmorMeta);
                }
            }
            boolean disableColoredItemsHack = VersionUtil.IS_13_PLUS
                    && !plugin.getConfiguration().getBoolean("disable-colored-items-hack");
            ItemStack[] inventoryContents = inventory.getContents();
            Object[] inventorySlots = inventoryContents;
            List<ItemStack> materials = new ArrayList<>();
            int slotIndex = 0;
            for (int slotCount = inventorySlots.length; slotIndex < slotCount; slotIndex++) {
                Object slotContents = inventorySlots[slotIndex];
                ItemStack item = (ItemStack) slotContents;
                if (Arrays.asList(BedWars.COLORABLE_MATERIALS).contains(item != null ? item.getType() : null)) {
                    materials.add(item);
                }
            }
            for (ItemStack item : materials) {
                SPDebugger.Companion companion = SPDebugger.Companion;
                if (companion.getDEBUG()) {
                    Logger logger = Bukkit.getLogger();
                    Material type = item == null ? null : item.getType();
                    String materialName = type == null ? null : type.name();
                    logger.info("[SP DEBUG] colorable item detected: " + materialName + " ("
                            + (item == null ? null : item.getDurability()) + ')');
                }
                if (disableColoredItemsHack) {
                    applyTeamColor(color, item);
                } else {
                    item.setDurability((short) woolData);
                }
            }
            if (disableColoredItemsHack) {
                ItemStack itemInOffHand = plugin.getNMSProvider().getAccess().getItemInOffHand(player);
                if (itemInOffHand != null
                        && Arrays.asList(BedWars.COLORABLE_MATERIALS).contains(itemInOffHand.getType())) {
                    SPDebugger.debug("colorable item detected in offhand: " + itemInOffHand.getType().name()
                            + " (" + itemInOffHand.getDurability() + ')');
                    plugin.getNMSProvider().getAccess().setItemInOffHand(player, applyTeamColor(color, itemInOffHand));
                }
            }
            player.updateInventory();
        }

        public final boolean handleDeath(Player player, Fight fight) {
            checkNotNullParameter(player, "p");
            int teamNumber = this.getTeamNumber(player, fight);
            if (fight != null && ((AbstractFight) fight).getKit() != null) {
                if (((AbstractFight) fight).getKit().isBridges()) {
                    this.respawn(player, fight);
                } else if (((AbstractFight) fight).getKit().isBedwars()) {
                    if (teamNumber == 1 && ((AbstractFight) fight).isBed1Broken()) {
                        return true;
                    }
                    if (teamNumber == 2 && ((AbstractFight) fight).isBed2Broken()) {
                        return true;
                    }
                    SPDebugger.debug(player.getName() + " died in bedwars but bed is not broken. ownSpawn="
                            + teamNumber + ", fight=" + fight);
                    this.respawn(player, fight);
                }
            }
            return false;
        }

        public final void respawn(Player player, Fight fight) {
            checkNotNullParameter(player, "p");
            if (!(fight != null && fight.getKit() != null)) {
                return;
            }

            StrikePractice plugin = StrikePractice.getInstance();
            SPDebugger.Companion.debug("#respawn " + player.getName() + " called (bedwars or similar)");
            if (plugin.getSpectatorHandler().isSpectator(player)) {
                SPDebugger.debug("Almost respawned spectator in bedwars (or similar)? Fight="
                        + fight + ", name=" + player.getName());
                return;
            }
            KitEditorGUI.KitEditorSession kitEditorSession = KitEditorGUI.selectedKits.get(player.getUniqueId());
            BattleKit kit = fight.getKit();
            if (kit == null) {
                return;
            }

            if (fight.hasEnded()) {
                plugin.getSpectatorHandler().removeSpectator(player, false);
                plugin.clear(player, true, true);
                return;
            }
            Bukkit.getScheduler().runTaskLater((Plugin) plugin,
                    () -> respawnPlayer(fight, player, kit, plugin, kitEditorSession), 2L);
        }

        private final boolean tryScoreAtOpponentBase(Location location, Player player) {
            StrikePracticeAPI strikePracticeAPI = StrikePractice.getAPI();
            Fight fight = strikePracticeAPI.getFight(player);
            if (fight != null) {
                if (fight instanceof PartyFFA) {
                    strikePracticeAPI.forceWinRound(player);
                    return true;
                }
                Pair<Location, Location> pair = this.getSpawnPair(player, fight);
                Location targetLocation = pair.component1();
                Location otherLocation = pair.component2();
                if (location.distanceSquared(targetLocation) > location.distanceSquared(otherLocation)) {
                    strikePracticeAPI.forceWinRound(player);
                    return true;
                }
                SPDebugger.debug(player.getName() + " broke their own bed/jumped in their own portal? ownLoc = "
                        + new SerializableLocation(targetLocation).toReadableString()
                        + "opponent = " + new SerializableLocation(otherLocation).toReadableString());
            }
            return false;
        }

        private final Pair<Location, Location> getSpawnPair(Player player, Fight fight) {
            Location ownSpawn = this.getOwnSpawn(player, fight);
            Location loc1 = fight.getArena().getLoc1();
            if (ownSpawn.distanceSquared(fight.getArena().getLoc1()) < 1.0) {
                loc1 = fight.getArena().getLoc2();
            }
            if (Objects.equals(ownSpawn, loc1)) {
                Bukkit.getLogger().warning("pos1 pos2 locations in bedwars/briges are the same?? fight="
                        + fight + ", arena=" + fight.getArena());
            }
            return new Pair(ownSpawn, loc1);
        }

        public final Location getOwnSpawn(Player player, Fight fight) {
            checkNotNullParameter(player, "p");
            checkNotNullParameter(fight, "fight");
            Location location;
            switch (this.getTeamNumber(player, fight)) {
                case 1:
                    location = fight.getArena().getLoc1();
                    break;
                case 2:
                    location = fight.getArena().getLoc2();
                    break;
                default:
                    throw new IllegalArgumentException(player.getName() + " invalid spawnpoint number " + fight);
            }
            location = location.clone();
            return location;
        }

        public final int getTeamNumber(Player player, Fight fight) {
            checkNotNullParameter(player, "p");
            int teamNumber;
            if (fight instanceof Duel) {
                if (Objects.equals(((Duel) fight).getP1(), player.getName())) {
                    teamNumber = 1;
                } else {
                    if (!Objects.equals(((Duel) fight).getP2(), player.getName())) {
                        throw new IllegalArgumentException(player.getName() + " is not in the fight " + fight);
                    }
                    teamNumber = 2;
                }
            } else {
                teamNumber = fight instanceof PartySplit
                        ? (((PartySplit) fight).getAlive1().contains(player.getName()) ? 1 : 2)
                        : (fight instanceof PartyVsParty ? (((PartyVsParty) fight).getPartyAlive1()
                        .contains(player.getName()) ? 1 : 2) : (Bukkit.getPlayer(player.getUniqueId()) == null
                        ? 2 : (fight instanceof BotDuel ? 1 : (fight instanceof PartyVsBots
                        ? 1 : (StrikePractice.random.nextBoolean() ? 1 : 2)))));
            }
            return teamNumber;
        }

        public final boolean handleDeathDefault(Player player) {
            checkNotNullParameter(player, "p");
            return this.handleDeath(player, null);
        }

        public final void respawnDefault(Player player) {
            checkNotNullParameter(player, "p");
            this.respawn(player, null);
        }

        private static final ItemStack applyTeamColor(Color color, ItemStack item) {
            if (Objects.equals(color, Color.BLUE)) {
                ItemStackUtil.setType(item, item.getType().name().contains("WOOL")
                        ? "BLUE_WOOL" : "BLUE_TERRACOTTA");
            } else if (Objects.equals(color, Color.RED)) {
                ItemStackUtil.setType(item, item.getType().name().contains("WOOL")
                        ? "RED_WOOL" : "RED_TERRACOTTA");
            }
            return item;
        }

        private static final void updateInventory(Player player) {
            checkNotNullParameter(player, "$p");
            player.updateInventory();
        }

        private static final void respawnWithKit(Player player, Location location, BattleKit kit,
                KitEditorGUI.KitEditorSession kitEditorSession, Fight fight, StrikePractice plugin) {
            player.setFallDistance(0.0F);
            Teleporter.teleport(player, location, false);
            BattleKit selectedKit = null;
            if ((kit.isEditable() || kit.getMergedEditor() != null) && kitEditorSession != null
                    && kitEditorSession.getFight() == fight) {
                selectedKit = plugin.getPlayerKitsHandler().getPlayerKits(player)
                        .getEditedKit(kitEditorSession.getKitName());
            }
            if (selectedKit == null) {
                selectedKit = kit;
            }
            kit.giveKitStuff(player, selectedKit);
            Bukkit.getScheduler().runTaskLater((Plugin) plugin, () -> updateInventory(player), 2L);
        }

        private static final void finishRespawn(Player player, StrikePractice plugin,
                Fight fight, Location destination, BattleKit kit, KitEditorGUI.KitEditorSession kitEditorSession) {
            checkNotNullParameter(player, "$p");
            checkNotNullParameter(destination, "$to");
            if (!player.isOnline()) {
                return;
            }

            plugin.getSpectatorHandler().removeSpectator(player, false);
            if (!fight.hasEnded()) {
                respawnWithKit(player, destination, kit, kitEditorSession, fight, plugin);
            }
        }

        private static final void respawnPlayer(Fight fight, Player player, BattleKit kit,
                StrikePractice plugin, KitEditorGUI.KitEditorSession kitEditorSession) {
            checkNotNullParameter(player, "$p");
            if (fight.hasEnded()) {
                return;
            }

            Location ownSpawn = BedWars.Companion.getOwnSpawn(player, fight);
            Block block = ownSpawn.clone().subtract(0.0, 1.0, 0.0).getBlock();
            if (block.getType() != null && block.getType().isSolid()) {
                ownSpawn.add(0.0, 1.0, 0.0);
            }
            for (int index = 0; index < 3; index++) {
                if (ownSpawn.getBlock().getType().isSolid()) {
                    ownSpawn.add(0.0, 1.0, 0.0);
                }
            }
            if (!kit.isNoDeathCountdown()) {
                if (kit.isBridges()) {
                    Countdown.startCountdown(Collections.singleton(player), kit.isStickSpawn(), true);
                    respawnWithKit(player, ownSpawn, kit, kitEditorSession, fight, plugin);
                } else if (kit.isBedwars()) {
                    SPDebugger.debug(player.getName() + ", starting bedwars countdown...");
                    plugin.getSpectatorHandler().addSpectator(player, fight, false);
                    Location center = fight.getArena().getCenter();
                    Teleporter.teleport(player, center, false);
                    Countdown.startCountdown(Collections.singleton(player), false, true,
                            () -> finishRespawn(player, plugin, fight, ownSpawn, kit, kitEditorSession));
                } else {
                    Countdown.startCountdown(Collections.singleton(player), kit.isStickSpawn(), true);
                    respawnWithKit(player, ownSpawn, kit, kitEditorSession, fight, plugin);
                }
            } else {
                respawnWithKit(player, ownSpawn, kit, kitEditorSession, fight, plugin);
            }
        }
    }

    private static boolean containsMaterial(ItemStack[] items, Material type) {
        for (ItemStack item : items) {
            if (item != null && item.getType() == type) {
                return true;
            }
        }
        return false;
    }
}
