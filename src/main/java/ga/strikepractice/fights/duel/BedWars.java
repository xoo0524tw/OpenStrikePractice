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
import kotlin.collections.ArraysKt;
import kotlin.collections.SetsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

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
import java.util.List;
import java.util.logging.Logger;

public final class BedWars implements Listener {
    public static final BedWars.Companion Companion = new BedWars.Companion();
    private static final Material[] COLORABLE_MATERIALS;

    private final void checkReloadArrows(Player player) {
        StrikePractice plugin = StrikePractice.getInstance();
        SPDebugger.Companion companion = SPDebugger.Companion;
        boolean hasBow = false;
        SPDebugger.debug("Checking if " + player.getName() + " needs arrows in /battlekit bedwars");
        Boolean bedwarsReloadArrows = plugin.getConfiguration().getBoolean("bedwars-reload-arrows");
        if (!bedwarsReloadArrows) {
            return;
        }

        BattleKit kit = BattleKit.getCurrentKit((Metadatable) player);
        if (!((kit != null ? kit.isBedwars() : false) || (kit != null ? kit.isBridges() : false))) {
            return;
        }

        ItemStack[] items = player.getInventory().getContents();
        Object[] arguments = items;
        int index = 0;
        boolean bowFound;
        label83: {
            for (int i = arguments.length; index < i; index++) {
                Object rawItemStack = arguments[index];
                ItemStack item = (ItemStack) rawItemStack;
                if ((item != null ? item.getType() : null) == Material.BOW) {
                    bowFound = true;
                    break label83;
                }
            }
            bowFound = false;
        }
        hasBow = bowFound;
        ItemStack[] inventoryContents = player.getInventory().getContents();
        Object[] rawContents = inventoryContents;
        int i = 0;
        boolean arrowFound;
        label72: {
            for (int j = rawContents.length; i < j; i++) {
                Object rawItemStack = rawContents[i];
                ItemStack item = (ItemStack) rawItemStack;
                if ((item != null ? item.getType() : null) == Material.ARROW) {
                    arrowFound = true;
                    break label72;
                }
            }
            arrowFound = false;
        }
        boolean hasArrows = arrowFound;
        SPDebugger.debug(player.getName() + " hasBow=" + hasBow + ", hasArrow=" + hasArrows + 32);
        if (!(hasBow && !hasArrows)) {
            return;
        }

        PlayerInventory inventory = player.getInventory();
        ItemStack[] arrows = new ItemStack[] {new ItemStack(Material.ARROW)};
        inventory.addItem(arrows);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public final void onEntityShootBow(EntityShootBowEvent e) {
        if (!(e.getProjectile() instanceof Projectile)) {
            return;
        }

        Entity entity = e.getProjectile();
        Intrinsics.checkNotNull(entity, "null cannot be cast to non-null type org.bukkit.entity.Projectile");
        ProjectileSource projectileSource = ((Projectile) entity).getShooter();
        if (projectileSource instanceof Player) {
            Scheduler.runLater(() -> BedWars.reloadArrowsIfOnline(projectileSource, this), 100L);
        }
    }

    @EventHandler
    public final void onBlockBreak(BlockBreakEvent e) {
        SPDebugger.Companion companion = SPDebugger.Companion;
        SPDebugger.trace(e.getPlayer().getName() + " broke " + e.getBlock().getType().name()
                + 47 + ItemStackUtil.getBlockTypeName(e.getBlock()));
        if (!StringsKt.contains(ItemStackUtil.getBlockTypeName(e.getBlock()), "BED", false)) {
            Block block = e.getBlock();
            if ((block != null ? block.getType() : null) != Material.DRAGON_EGG) {
                return;
            }
        }
        SPDebugger.debug(e.getPlayer().getName() + " broke bed/dragon egg");
        Player player = e.getPlayer();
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
                e.setCancelled(true);
            } else {
                if (abstractFight.getKit().isBridges()) {
                    e.setCancelled(true);
                    BedWars.Companion bedWarsCompanion = Companion;
                    Location location = e.getBlock().getLocation();
                    bedWarsCompanion.tryScoreAtOpponentBase(location, player);
                } else {
                    SPDebugger.debug(e.getPlayer().getName() + " broke bed in *real* bedwars");
                    BedWars.Companion bedWarsCompanion = Companion;
                    int teamNumber = bedWarsCompanion.getTeamNumber(player, abstractFight);
                    Pair pair = Companion.getSpawnPair(player, abstractFight);
                    Location location = (Location) pair.component1();
                    Location targetLocation = (Location) pair.component2();
                    Location otherLocation = e.getBlock().getLocation();
                    if (otherLocation.distanceSquared(location) < otherLocation.distanceSquared(targetLocation)) {
                        SPDebugger.debug(e.getPlayer().getName() + " broke their own bed in bedwars");
                        e.setCancelled(true);
                        return;
                    }
                    if (teamNumber == 1) {
                        if (abstractFight.isBed2Broken()) {
                            return;
                        }
                        abstractFight.setBed2Broken(true);
                        SPDebugger.debug(e.getPlayer().getName() + " broke bed2");
                    } else {
                        if (abstractFight.isBed1Broken()) {
                            return;
                        }
                        abstractFight.setBed1Broken(true);
                        SPDebugger.debug(e.getPlayer().getName() + " broke bed1");
                    }
                    SPDebugger.debug(e.getPlayer().getName() + " broke bed for first time in this fight");
                    SoundManager.playSound(player, "bedwars-bed-break");
                    StrikePractice plugin = StrikePractice.getInstance();
                    List bedwarsBedBreakCommands =
                            plugin.getConfiguration().getStringList("bedwars-bed-break-commands");
                    List opponents = abstractFight.getOpponents(player);
                    Iterable source = opponents;
                    for (Object rawString : source) {
                        String playerName = (String) rawString;
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            SoundManager.playSound(targetPlayer, "bedwars-bed-break");
                            plugin.sendTitle((CommandSender) targetPlayer,
                                    "bed-broken-title", "bed-broken-subtitle");
                        }
                        if (bedwarsBedBreakCommands != null && !bedwarsBedBreakCommands.isEmpty()) {
                            Iterable commands = bedwarsBedBreakCommands;
                            for (Object currentRawString : commands) {
                                String message = (String) currentRawString;
                                CommandSender sender = (CommandSender) Bukkit.getConsoleSender();
                                String formattedMessage = StringsKt.replace(message, "<target>", playerName, false);
                                String name = player.getName();
                                Bukkit.dispatchCommand(sender,
                                        StringsKt.replace(formattedMessage, "<player>", name, false));
                            }
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public final void onItemSpawn(ItemSpawnEvent e) {
        if (ga.strikepractice.utils.PlayerInventory.Companion.isInventoryModDisabled()) {
            return;
        }

        if (ItemStackUtil.isBed(e.getEntity().getItemStack())) {
            SPDebugger.debug("Cancelled bed item spawn");
            e.setCancelled(true);
        }
    }

    @EventHandler
    public final void onPlayerPortal(PlayerPortalEvent e) {
        Player player = e.getPlayer();
        Fight fight = AbstractFight.getCurrentFight(player);
        SPDebugger.Companion companion = SPDebugger.Companion;
        boolean portalFlag = false;
        SPDebugger.debug(player.getName() + " entered portal");
        if (fight != null || StrikePractice.getInstance().getSpectatorHandler().isSpectator(player)) {
            e.setCancelled(true);
        }
        boolean bridges;
        label40: {
            if (fight != null) {
                BattleKit kit = fight.getKit();
                if (kit != null) {
                    bridges = kit.isBridges();
                    break label40;
                }
            }
            bridges = false;
        }
        if (!bridges) {
            return;
        }

        companion = SPDebugger.Companion;
        portalFlag = false;
        SPDebugger.debug(player.getName() + " entered portal in the bridge");
        BedWars.Companion bedWarsCompanion = Companion;
        Location location = player.getLocation();
        if (!bedWarsCompanion.tryScoreAtOpponentBase(location, player)) {
            companion = SPDebugger.Companion;
            portalFlag = false;
            SPDebugger.debug(player.getName() + " bridges portal win failed to handle (See above), Respawning..");
            Companion.respawn(player, fight);
        } else {
            companion = SPDebugger.Companion;
            portalFlag = false;
            SPDebugger.debug(player.getName() + " handle win handled");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onEntityExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(block -> block != null && block.getType() == Material.BED_BLOCK);
    }

    @EventHandler(ignoreCancelled = true)
    public final void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Damageable)) {
            return;
        }

        Entity entity = e.getEntity();
        Intrinsics.checkNotNull(entity, "null cannot be cast to non-null type org.bukkit.entity.Damageable");
        double health = ((Damageable) entity).getHealth();
        if (!(e.getFinalDamage() >= health && e.getEntity() instanceof Player)) {
            return;
        }

        entity = e.getEntity();
        Intrinsics.checkNotNull(entity, "null cannot be cast to non-null type org.bukkit.entity.Player");
        Player player = (Player) entity;
        Fight fight = StrikePractice.getAPI().getFight(player);
        if (!(fight != null && !fight.hasEnded() && fight.getKit() != null
                && (fight.getKit().isBedwars() || fight.getKit().isBridges()))) {
            return;
        }

        SPDebugger.debug(player.getName() + " would have died finalDamage=" + e.getFinalDamage()
                + " health=" + health + " but kit has bedwars enabled");
        if (!Companion.handleDeath(player, null)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public final void onPlayerBedEnter(PlayerBedEnterEvent e) {
        BattleKit kit = StrikePractice.getAPI().getKit(e.getPlayer());
        if ((kit != null ? kit.isBedwars() : false) || (kit != null ? kit.isBridges() : false)) {
            e.setCancelled(true);
            SPDebugger.debug("StrikePractice cancelled sleeping in bed with the kit.");
        }
    }

    private static final void reloadArrowsIfOnline(ProjectileSource projectileSource, BedWars this$0) {
        if (((Player) projectileSource).isOnline()) {
            this$0.checkReloadArrows((Player) projectileSource);
        }
    }

    private static final boolean handleDeath(Function1 $tmp0, Object deathContext) {
        return (Boolean) $tmp0.invoke(deathContext);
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

        public final ChatColor getTeamColor(Player p) {
            boolean firstTeam = this.getTeamNumber(p, AbstractFight.getCurrentFight(p)) == 1;
            return firstTeam ? ChatColor.BLUE : ChatColor.RED;
        }

        public final ChatColor getOpponentColor(Player p) {
            boolean firstTeam = this.getTeamNumber(p, AbstractFight.getCurrentFight(p)) == 1;
            return !firstTeam ? ChatColor.BLUE : ChatColor.RED;
        }

        public final void colorArmorAndItems(Player p) {
            Fight fight = AbstractFight.getCurrentFight(p);
            if (fight == null) {
                return;
            }

            Fight currentFight = fight;
            boolean blueTeam = this.getTeamNumber(p, currentFight) == 1;
            Color color = blueTeam ? Color.BLUE : Color.RED;
            int woolData = blueTeam ? 11 : 14;
            StrikePractice plugin = StrikePractice.getInstance();
            PlayerInventory inventory = p.getInventory();
            PlayerInventory playerInventory = inventory;
            ItemStack[] items = playerInventory.getArmorContents();
            Object[] arguments = items;
            int index = 0;
            for (int i = arguments.length; index < i; index++) {
                Object rawItemStack = arguments[index];
                ItemStack item = (ItemStack) rawItemStack;
                if ((item != null ? item.getItemMeta() : null) instanceof LeatherArmorMeta) {
                    ItemMeta meta = item.getItemMeta();
                    Intrinsics.checkNotNull(meta,
                            "null cannot be cast to non-null type org.bukkit.inventory.meta.LeatherArmorMeta");
                    LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta) meta;
                    LeatherArmorMeta armorMeta = leatherArmorMeta;
                    LeatherArmorMeta dyedMeta = armorMeta;
                    ItemStack otherItem = item;
                    dyedMeta.setColor(color);
                    otherItem.setItemMeta((ItemMeta) armorMeta);
                }
            }
            boolean disableColoredItemsHack = VersionUtil.IS_13_PLUS
                    && !plugin.getConfiguration().getBoolean("disable-colored-items-hack");
            ItemStack[] inventoryContents = playerInventory.getContents();
            Object[] rawContents = inventoryContents;
            boolean loopFlag = false;
            Object[] rawItems = rawContents;
            ArrayList materials = new ArrayList();
            int j = 0;
            for (int k = rawItems.length; j < k; j++) {
                Object rawItemStack = rawItems[j];
                ItemStack item = (ItemStack) rawItemStack;
                if (ArraysKt.contains(BedWars.COLORABLE_MATERIALS, item != null ? item.getType() : null)) {
                    materials.add(rawItemStack);
                }
            }
            List entries = materials;
            loopFlag = false;
            for (Object rawItemStack : entries) {
                ItemStack item = (ItemStack) rawItemStack;
                SPDebugger.Companion companion = SPDebugger.Companion;
                if (companion.getDEBUG()) {
                    StringBuilder builder;
                    Logger logger;
                    StringBuilder logBuilder;
                    String materialName;
                    label88: {
                        Logger serverLogger = Bukkit.getLogger();
                        builder = new StringBuilder().append("[SP DEBUG] ");
                        logger = serverLogger;
                        logBuilder = new StringBuilder().append("colorable item detected: ");
                        if (item != null) {
                            Material type = item.getType();
                            if (type != null) {
                                materialName = type.name();
                                break label88;
                            }
                        }
                        materialName = null;
                    }
                    String warning = logBuilder.append(materialName).append(" (")
                            .append(item != null ? item.getDurability() : null).append(')').toString();
                    logger.info(builder.append(warning).toString());
                }
                if (disableColoredItemsHack) {
                    applyTeamColor(color, item);
                } else {
                    item.setDurability((short) woolData);
                }
            }
            if (disableColoredItemsHack) {
                ItemStack itemInOffHand = plugin.getNMSProvider().getAccess().getItemInOffHand(p);
                if (itemInOffHand != null
                        && ArraysKt.contains(BedWars.COLORABLE_MATERIALS, itemInOffHand.getType())) {
                    SPDebugger.debug("colorable item detected in offhand: " + itemInOffHand.getType().name()
                            + " (" + itemInOffHand.getDurability() + 41);
                    plugin.getNMSProvider().getAccess().setItemInOffHand(p, applyTeamColor(color, itemInOffHand));
                }
            }
            p.updateInventory();
        }

        public final boolean handleDeath(Player p, Fight fight) {
            int teamNumber = this.getTeamNumber(p, fight);
            if (fight != null && ((AbstractFight) fight).getKit() != null) {
                if (((AbstractFight) fight).getKit().isBridges()) {
                    this.respawn(p, fight);
                } else if (((AbstractFight) fight).getKit().isBedwars()) {
                    if (teamNumber == 1 && ((AbstractFight) fight).isBed1Broken()) {
                        return true;
                    }
                    if (teamNumber == 2 && ((AbstractFight) fight).isBed2Broken()) {
                        return true;
                    }
                    SPDebugger.debug(p.getName() + " died in bedwars but bed is not broken. ownSpawn="
                            + teamNumber + ", fight=" + fight);
                    this.respawn(p, fight);
                }
            }
            return false;
        }

        public final void respawn(Player p, Fight fight) {
            if (!(fight != null && fight.getKit() != null)) {
                return;
            }

            StrikePractice plugin = StrikePractice.getInstance();
            SPDebugger.Companion companion = SPDebugger.Companion;
            SPDebugger.debug("#respawn " + p.getName() + " called (bedwars or similar)");
            if (plugin.getSpectatorHandler().isSpectator(p)) {
                SPDebugger.debug("Almost respawned spectator in bedwars (or similar)? Fight="
                        + fight + ", name=" + p.getName());
                return;
            }
            KitEditorGUI.KitEditorSession kitEditorSession = KitEditorGUI.selectedKits.get(p.getUniqueId());
            BattleKit kit = fight.getKit();
            if (kit == null) {
                return;
            }

            if (fight.hasEnded()) {
                plugin.getSpectatorHandler().removeSpectator(p, false);
                plugin.clear(p, true, true);
                return;
            }
            Bukkit.getScheduler().runTaskLater((Plugin) plugin,
                    () -> respawnPlayer(fight, p, kit, plugin, kitEditorSession), 2L);
        }

        private final boolean tryScoreAtOpponentBase(Location location, Player player) {
            StrikePracticeAPI strikePracticeAPI = StrikePractice.getAPI();
            Fight fight = strikePracticeAPI.getFight(player);
            if (fight != null) {
                if (fight instanceof PartyFFA) {
                    strikePracticeAPI.forceWinRound(player);
                    return true;
                }
                Pair pair = this.getSpawnPair(player, fight);
                Location targetLocation = (Location) pair.component1();
                Location otherLocation = (Location) pair.component2();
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
            if (Intrinsics.areEqual(ownSpawn, loc1)) {
                Bukkit.getLogger().warning("pos1 pos2 locations in bedwars/briges are the same?? fight="
                        + fight + ", arena=" + fight.getArena());
            }
            return new Pair(ownSpawn, loc1);
        }

        public final Location getOwnSpawn(Player p, Fight fight) {
            Location location;
            switch (this.getTeamNumber(p, fight)) {
                case 1:
                    location = fight.getArena().getLoc1();
                    break;
                case 2:
                    location = fight.getArena().getLoc2();
                    break;
                default:
                    throw new IllegalArgumentException(p.getName() + " invalid spawnpoint number " + fight);
            }
            location = location.clone();
            return location;
        }

        public final int getTeamNumber(Player p, Fight fight) {
            int teamNumber;
            if (fight instanceof Duel) {
                if (Intrinsics.areEqual(((Duel) fight).getP1(), p.getName())) {
                    teamNumber = 1;
                } else {
                    if (!Intrinsics.areEqual(((Duel) fight).getP2(), p.getName())) {
                        throw new IllegalArgumentException(p.getName() + " is not in the fight " + fight);
                    }
                    teamNumber = 2;
                }
            } else {
                teamNumber = fight instanceof PartySplit
                        ? (((PartySplit) fight).getAlive1().contains(p.getName()) ? 1 : 2)
                        : (fight instanceof PartyVsParty ? (((PartyVsParty) fight).getPartyAlive1()
                        .contains(p.getName()) ? 1 : 2) : (Bukkit.getPlayer(p.getUniqueId()) == null
                        ? 2 : (fight instanceof BotDuel ? 1 : (fight instanceof PartyVsBots
                        ? 1 : (StrikePractice.random.nextBoolean() ? 1 : 2)))));
            }
            return teamNumber;
        }

        public final boolean handleDeathDefault(Player p) {
            return this.handleDeath(p, null);
        }

        public final void respawnDefault(Player p) {
            this.respawn(p, null);
        }

        private static final ItemStack applyTeamColor(Color color, ItemStack item) {
            Color teamColor = color;
            if (Intrinsics.areEqual(teamColor, Color.BLUE)) {
                ItemStackUtil.setType(item, StringsKt.contains(item.getType().name(), "WOOL", false)
                        ? "BLUE_WOOL" : "BLUE_TERRACOTTA");
            } else if (Intrinsics.areEqual(teamColor, Color.RED)) {
                ItemStackUtil.setType(item, StringsKt.contains(item.getType().name(), "WOOL", false)
                        ? "RED_WOOL" : "RED_TERRACOTTA");
            }
            return item;
        }

        private static final void updateInventory(Player $p) {
            $p.updateInventory();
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

        private static final void finishRespawn(Player $p, StrikePractice plugin,
                Fight fight, Location $to, BattleKit kit, KitEditorGUI.KitEditorSession kitEditorSession) {
            if (!$p.isOnline()) {
                return;
            }

            plugin.getSpectatorHandler().removeSpectator($p, false);
            if (!fight.hasEnded()) {
                respawnWithKit($p, $to, kit, kitEditorSession, fight, plugin);
            }
        }

        private static final void respawnPlayer(Fight fight, Player $p, BattleKit kit,
                StrikePractice plugin, KitEditorGUI.KitEditorSession kitEditorSession) {
            if (fight.hasEnded()) {
                return;
            }

            Location ownSpawn = BedWars.Companion.getOwnSpawn($p, fight);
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
                    Countdown.startCountdown(SetsKt.setOf($p), kit.isStickSpawn(), true);
                    respawnWithKit($p, ownSpawn, kit, kitEditorSession, fight, plugin);
                } else if (kit.isBedwars()) {
                    SPDebugger.debug($p.getName() + ", starting bedwars countdown...");
                    plugin.getSpectatorHandler().addSpectator($p, fight, false);
                    Location center = fight.getArena().getCenter();
                    Teleporter.teleport($p, center, false);
                    Countdown.startCountdown(SetsKt.setOf($p), false, true,
                            () -> finishRespawn($p, plugin, fight, ownSpawn, kit, kitEditorSession));
                } else {
                    Countdown.startCountdown(SetsKt.setOf($p), kit.isStickSpawn(), true);
                    respawnWithKit($p, ownSpawn, kit, kitEditorSession, fight, plugin);
                }
            } else {
                respawnWithKit($p, ownSpawn, kit, kitEditorSession, fight, plugin);
            }
        }
    }
}
