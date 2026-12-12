package ga.strikepractice.fights.queue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.menu.impl.queue.PremiumMenu;
import ga.strikepractice.menu.impl.queue.RankedMenu;
import ga.strikepractice.menu.impl.queue.UnrankedMenu;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.scoreboard.ScoreboardUpdater;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.stats.PlayerStats;
import ga.strikepractice.utils.CommandCompleter;
import ga.strikepractice.utils.CommonUtilKt;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.PlayerInventory;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.collections.SetsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Regex;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.metadata.Metadatable;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@CommandCompleter(firstArgument = "leave")
public final class QueueManager implements CommandExecutor, Listener {
    public static final QueueManager.Companion Companion = new QueueManager.Companion();

    private final StrikePractice plugin;
    public static final String ELO_COOLDOWN_META = "StrikePracticeEloFightsCooldown";
    public static final String QUEUE_COOLDOWN_META = "StrikePracticeQueueFightsCooldown";
    public static final String WAITING_QUEUE_META = "StrikePracticeWaitingQueue";

    public static Map<BattleKit, String> eloQueue = new ConcurrentHashMap<>();

    public static Map<BattleKit, Collection<DuelQueueRunnable>> unrankedQueue = new ConcurrentHashMap<>();

    private static final Map<UUID, Inventory> openInventories = new ConcurrentHashMap<>();

    private static String unrankedTitle;
    private static String rankedTitle;
    private static String premiumTitle;
    private static final InventoryHolder RANKED_HOLDER = QueueManager::getUnrankedInventory;
    private static final InventoryHolder UNRANKED_HOLDER = QueueManager::is;
    private static final InventoryHolder PREMIUM_HOLDER = QueueManager::getRankedInventory;
    private static final int loadTry;

    public QueueManager(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player) {
            if (args.length != 0) {
                String subcommand = args[0];
                if (StringsKt.equals(subcommand, "leave", true)) {
                    this.plugin.sendMessage(sender, "left-queue");
                    Companion.leaveQueue((Player) sender, false);
                    if (!AbstractFight.isInFight((Player) sender)) {
                        StrikePractice.getInstance().practiceUtils.giveSpawnItems((Player) sender);
                    }
                    return true;
                }
                BattleKit kit = StrikePractice.getAPI().getKit(subcommand);
                BattleKitType[] battleKitTypes = new BattleKitType[] {
                    BattleKitType.ANY, BattleKitType.QUEUE, BattleKitType.PREMIUM_QUEUE
                };
                Set members = SetsKt.setOf(battleKitTypes);
                if (kit != null) {
                    Set kitTypes = kit.getKitTypes();
                    Set options = kitTypes;
                    boolean valid;
                    if (options instanceof Collection && ((Collection) options).isEmpty()) {
                        valid = false;
                    } else {
                        Iterator iterator = options.iterator();
                        while (true) {
                            if (!iterator.hasNext()) {
                                valid = false;
                                break;
                            }
                            Object rawBattleKitType = iterator.next();
                            BattleKitType battleKitType = (BattleKitType) rawBattleKitType;
                            if (members.contains(battleKitType)) {
                                valid = true;
                                break;
                            }
                        }
                    }
                    if (valid) {
                        if (this.canJoin((Player) sender)) {
                            this.tryJoinQueue((Player) sender, kit,
                                    kit.getKitTypes().contains(BattleKitType.PREMIUM_QUEUE));
                        }
                        return true;
                    }
                }
            }
            Boolean modernKitGuis = this.plugin.getConfiguration().getBoolean("modern-kit-guis");
            if (modernKitGuis) {
                this.openModernMenu((Player) sender, label);
            } else {
                this.openLegacyMenu((Player) sender, label);
            }
        }
        return true;
    }

    @EventHandler
    public final void onQuit(PlayerQuitEvent e) {
        QueueManager.Companion companion = Companion;
        Player player = e.getPlayer();
        companion.leaveQueue(player, true);
        if (openInventories.remove(e.getPlayer().getUniqueId()) != null) {
            SPDebugger.debug(e.getPlayer().getName() + " removed from queue view (quit)");
        }
    }

    @EventHandler
    public final void onInventoryClose(InventoryCloseEvent e) {
        UUID playerId = e.getPlayer().getUniqueId();
        if (openInventories.remove(playerId) != null) {
            SPDebugger.debug(e.getPlayer().getName() + " removed from queue view (close)");
        }
    }

    @EventHandler
    public final void onDeath(PlayerDeathEvent e) {
        QueueManager.Companion companion = Companion;
        Player entity = e.getEntity();
        companion.leaveQueue(entity, true);
    }

    @EventHandler
    public final void onInventoryClick(InventoryClickEvent e) {
        ItemStack clickedItem = e.getCurrentItem();
        if (!(clickedItem != null && e.getInventory() != null && e.getView().getTitle() != null)) {
            return;
        }

        boolean premium = Intrinsics.areEqual(e.getInventory().getHolder(), PREMIUM_HOLDER);
        boolean unrankedOrPremium = premium || Intrinsics.areEqual(e.getInventory().getHolder(), UNRANKED_HOLDER);
        if (!(unrankedOrPremium || Intrinsics.areEqual(e.getInventory().getHolder(), RANKED_HOLDER))) {
            return;
        }

        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player && ItemStackUtil.isValid(e.getCurrentItem()))) {
            return;
        }

        HumanEntity humanEntity = e.getWhoClicked();
        Intrinsics.checkNotNull(humanEntity, "null cannot be cast to non-null type org.bukkit.entity.Player");
        Player player = (Player) humanEntity;
        if (Intrinsics.areEqual(e.getClickedInventory(), player.getInventory())) {
            return;
        }

        Boolean leaveQueueItem = this.plugin.getConfiguration().getBoolean("leave-queue-item");
        if (leaveQueueItem && clickedItem.getType() == Material.WOOL
                && clickedItem.getItemMeta().hasDisplayName() && e.getSlot() == e.getInventory().getSize() - 1) {
            this.plugin.sendMessage((CommandSender) player, "left-queue");
            Companion.leaveQueue(player, false);
            StrikePractice.getInstance().practiceUtils.giveSpawnItems(player);
        } else {
            if (clickedItem.getItemMeta().hasDisplayName()
                    && e.getSlot() == e.getInventory().getSize() - (leaveQueueItem ? 2 : 1)) {
                Boolean kitEditorInKitSelector =
                        this.plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector");
                if (kitEditorInKitSelector) {
                    this.plugin.getPlayerKitsHandler().openKitEditor(player);
                    return;
                }
            }
            List kits = BattleKit.getKits(clickedItem);
            Iterable source = kits;
            Iterator iterator = source.iterator();
            Object rawBattleKit;
            while (true) {
                if (iterator.hasNext()) {
                    Object rawCandidate = iterator.next();
                    BattleKit kit = (BattleKit) rawCandidate;
                    if (unrankedOrPremium != kit.isElo()) {
                        continue;
                    }
                    rawBattleKit = rawCandidate;
                    break;
                }
                rawBattleKit = null;
                break;
            }
            BattleKit kit = (BattleKit) rawBattleKit;
            if (kit == null) {
                player.sendMessage(CommonUtilKt.translateColors("&cInvalid kit!"));
            } else {
                if (e.getClick() == ClickType.SHIFT_LEFT || e.getClick() == ClickType.SHIFT_RIGHT) {
                    Boolean previewShiftClickPreview =
                            this.plugin.getConfiguration().getBoolean("preview.shift-click-preview");
                    if (previewShiftClickPreview) {
                        KitPreview.openPreview(player, kit, this.plugin);
                        return;
                    }
                }
                if (this.canJoin(player)) {
                    this.tryJoinQueue(player, kit, premium);
                }
            }
        }
    }

    public final void tryJoinQueue(Player p, BattleKit kit, boolean premium) {
        int ping = this.plugin.getNMSProvider().getAccess().getPing(p);
        if (kit == null) {
            p.sendMessage(ChatColor.RED.toString() + "Error: invalid kit... try another kit and contact admins!");
        } else if (!DefaultPlayerStats.getStats().containsKey(p.getUniqueId())) {
            p.sendMessage(ChatColor.RED.toString() + "Please try again!");
        } else {
            DefaultPlayerStats stats = DefaultPlayerStats.getStats(p.getUniqueId());
            PlayerStats playerStats = stats;
            if (kit.isElo() && !premium) {
                Boolean limitRankeds = this.plugin.getConfiguration().getBoolean("limit-rankeds");
                if (limitRankeds && playerStats.getRankedsLeft() <= 0) {
                    this.plugin.sendMessage((CommandSender) p, "no-rankeds-left");
                    return;
                }
            }
            if (!kit.isElo() && !premium) {
                Boolean limitUnrankeds = this.plugin.getConfiguration().getBoolean("limit-unrankeds");
                if (limitUnrankeds && playerStats.getUnrankedsLeft() <= 0) {
                    this.plugin.sendMessage((CommandSender) p, "no-unrankeds-left");
                    return;
                }
            }
            if (premium && playerStats.getPremiumMatches() <= 0) {
                this.plugin.sendMessage((CommandSender) p, "no-premium-matches-left");
            } else {
                if (kit.isElo()) {
                    Integer maxRankedQueuePing = this.plugin.getConfiguration().getInt("max-ranked-queue-ping");
                    if (ping > maxRankedQueuePing.intValue()) {
                        this.plugin.sendMessage((CommandSender) p, "queue-ping-limit",
                                MapsKt.mapOf(TuplesKt.to("<ping>", ping)));
                        return;
                    }
                }
                if (p.hasMetadata("StrikePracticeQueueFightsCooldown")
                        && !PermissionsManager.hasPermission((CommandSender) p, Permission.COOLDOWN_BYPASS)) {
                    Boolean queueCooldown = this.plugin.getConfiguration().getBoolean("queue-cooldown");
                    if (queueCooldown) {
                        MetadataValue metadataValue =
                                this.plugin.getMetadata((Metadatable) p, "StrikePracticeQueueFightsCooldown");
                        if ((metadataValue != null ? metadataValue.value() : null) != null) {
                            int queueCooldownTime = this.plugin.getConfiguration().getInt("queue-cooldown-time")
                                    * 1000;
                            if (metadataValue.asLong() + queueCooldownTime > System.currentTimeMillis()) {
                                this.plugin.sendMessage((CommandSender) p, "queue-cooldown",
                                        MapsKt.mapOf(TuplesKt.to("<time>", (metadataValue.asLong()
                                        + queueCooldownTime - System.currentTimeMillis()) / 1000)));
                                PlayerInventory.Companion.closeInventorySafe((HumanEntity) p);
                                return;
                            }
                        }
                    }
                }
                if (kit.isElo() && p.hasMetadata("StrikePracticeQueueFightsCooldown")
                        && !PermissionsManager.hasPermission((CommandSender) p, Permission.COOLDOWN_BYPASS)) {
                    Boolean eloQueueCooldown = this.plugin.getConfiguration().getBoolean("elo-queue-cooldown");
                    if (eloQueueCooldown) {
                        MetadataValue metadataValue =
                                this.plugin.getMetadata((Metadatable) p, "StrikePracticeQueueFightsCooldown");
                        if ((metadataValue != null ? metadataValue.value() : null) != null) {
                            int eloQueueCooldownTime =
                                    this.plugin.getConfiguration().getInt("elo-queue-cooldown-time") * 1000;
                            if (metadataValue.asLong() + eloQueueCooldownTime > System.currentTimeMillis()) {
                                this.plugin.sendMessage((CommandSender) p, "elo-queue-cooldown",
                                        MapsKt.mapOf(TuplesKt.to("<time>", (metadataValue.asLong()
                                        + eloQueueCooldownTime - System.currentTimeMillis()) / 1000)));
                                PlayerInventory.Companion.closeInventorySafe((HumanEntity) p);
                                return;
                            }
                        }
                    }
                }
                Companion.leaveQueue(p, false);
                if (kit.isElo()) {
                    int kills = DefaultPlayerStats.getStats(p.getUniqueId()).getKills();
                    Integer rankedKillsRequired = this.plugin.getConfiguration().getInt("ranked.kills-required");
                    boolean hasPermission =
                            PermissionsManager.hasPermission((CommandSender) p, Permission.QUEUE_BYPASS);
                    if (kills < rankedKillsRequired && !hasPermission) {
                        StrikePractice plugin = this.plugin;
                        CommandSender sender = (CommandSender) p;
                        Pair[] pairs = new Pair[] {
                            TuplesKt.to("<kills>", kills), TuplesKt.to("<needed>", rankedKillsRequired - kills),
                                    TuplesKt.to("<required>", rankedKillsRequired)
                        };
                        plugin.sendMessage(sender, "ranked-kills-required", MapsKt.mapOf(pairs));
                        return;
                    }
                    if (PermissionsManager.hasPermission((CommandSender) p, Permission.ADMIN)
                            && kills < rankedKillsRequired) {
                        p.sendMessage("§7[SP] Bypassing 'ranked.kills-required' with " + Permission.QUEUE_BYPASS);
                    }
                }
                this.joinQueue(p, kit, premium);
            }
        }
    }

    private final boolean canJoin(Player player) {
        if (AbstractFight.isInFight(player) || PvPEvent.isInEvent(player)) {
            this.plugin.sendMessage((CommandSender) player, "you-can-not-duel-now");
            return false;
        }
        if (Party.getParty(player) != null) {
            this.plugin.sendMessage((CommandSender) player, "can-not-do-while-in-party");
            return false;
        }
        return true;
    }

    private final void joinQueue(Player player, BattleKit kit, boolean premium) {
        this.plugin.sendMessage((CommandSender) player, "waiting-for-duel",
                MapsKt.mapOf(TuplesKt.to("<kit>", kit.getFancyName())));
        if (kit.isElo()) {
            DuelQueueRunnable duelQueueRunnable = new DuelQueueRunnable(this.plugin, player, kit, premium);
            Object rawCollection = unrankedQueue.computeIfAbsent(kit,
                    k -> java.util.Collections.newSetFromMap(new ConcurrentHashMap<>(4)));
            Collection elements = (Collection) rawCollection;
            elements.add(duelQueueRunnable);
            PlayerInventory.Companion.closeInventorySafe((HumanEntity) player);
            player.setMetadata("StrikePracticeWaitingQueue",
                    (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, System.currentTimeMillis())));
            this.plugin.practiceUtils.giveSpawnItems(player);
            Companion.updateInventories();
        } else {
            String playerName = eloQueue.get(kit);
            if (playerName != null && Bukkit.getPlayer(playerName) != null) {
                eloQueue.remove(kit);
                Player targetPlayer = Bukkit.getPlayer(playerName);
                targetPlayer.removeMetadata("StrikePracticeWaitingQueue", (Plugin) this.plugin);
                this.plugin.practiceUtils.giveSpawnItems(targetPlayer);
                player.removeMetadata("StrikePracticeWaitingQueue", (Plugin) this.plugin);
                this.plugin.practiceUtils.giveSpawnItems(player);
                Companion.updateInventories();
                PlayerInventory.Companion.closeInventorySafe((HumanEntity) player);
                BattleKit selectedKit = RandomKitHelper.selectRandomKit(kit, QueueManager::isUnrankedQueueKit);
                Duel duel = new Duel(this.plugin, targetPlayer, player, selectedKit);
                if (duel.canStart()) {
                    duel.setQueue(true);
                    duel.start();
                } else {
                    DefaultArena.sendNoArenasMessage(player);
                    DefaultArena.sendNoArenasMessage(targetPlayer);
                }
            } else {
                PlayerInventory.Companion.closeInventorySafe((HumanEntity) player);
                Map mapping = eloQueue;
                String name = player.getName();
                String queueTime = name;
                mapping.put(kit, queueTime);
                Companion.updateInventories();
                player.setMetadata("StrikePracticeWaitingQueue",
                        (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, System.currentTimeMillis())));
                this.plugin.practiceUtils.giveSpawnItems(player);
            }
        }
        ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
    }

    private final void openModernMenu(Player player, String label) {
        if (StringsKt.equals("ranked", label, true)) {
            new RankedMenu(player).openAsync();
        } else {
            String lowerCase = label.toLowerCase(Locale.ROOT);
            if (StringsKt.contains(lowerCase, "premium", false)) {
                if (PermissionsManager.hasPermission((CommandSender) player, Permission.PREMIUM_QUEUE)) {
                    new PremiumMenu(player).openAsync();
                } else {
                    StringBuilder builder = new StringBuilder().append(this.plugin.getPrefix());
                    String premiumPermissionMessage =
                            this.plugin.getConfiguration().getString("premium-permission-message");
                    player.sendMessage(builder.append(CommonUtilKt.translateColors(premiumPermissionMessage))
                            .toString());
                }
                return;
            }
            new UnrankedMenu(player).openAsync();
        }
    }

    private final void openLegacyMenu(Player player, String label) {
        Inventory inventory;
        label22: {
            inventory = null;
            if (StringsKt.equals(label, "ranked", true)) {
                Boolean separateQueues = this.plugin.getConfiguration().getBoolean("separate-queues");
                if (separateQueues) {
                    inventory = Companion.createRankedInventory();
                    break label22;
                }
            }
            String lowerCase = label.toLowerCase(Locale.ROOT);
            if (StringsKt.contains(lowerCase, "premium", false)) {
                if (PermissionsManager.hasPermission((CommandSender) player, Permission.PREMIUM_QUEUE)) {
                    inventory = Companion.createPremiumInventory();
                } else {
                    StringBuilder builder = new StringBuilder().append(this.plugin.getPrefix());
                    String premiumPermissionMessage =
                            this.plugin.getConfiguration().getString("premium-permission-message");
                    player.sendMessage(builder.append(CommonUtilKt.translateColors(premiumPermissionMessage))
                            .toString());
                }
            } else {
                inventory = Companion.createUnrankedInventory();
            }
        }
        if (inventory == null) {
            return;
        }

        Map mapping = openInventories;
        UUID playerId = player.getUniqueId();
        mapping.put(playerId, inventory);
        player.openInventory(inventory);
        Companion.updateInventories();
    }

    private static final Collection invokeFunction(Function1 $tmp0, Object argument) {
        return (Collection<DuelQueueRunnable>) $tmp0.invoke(argument);
    }

    private static final boolean isUnrankedQueueKit(BattleKit kit) {
        QueueManager.Companion companion = Companion;
        return companion.isQueueKit(kit) && !kit.isElo()
                && !kit.getKitTypes().contains(BattleKitType.PREMIUM_QUEUE);
    }

    private static final Inventory getUnrankedInventory() {
        return null;
    }

    private static final Inventory is() {
        return null;
    }

    private static final Inventory getRankedInventory() {
        return null;
    }

    public static final void leaveQueue(Player player, boolean closeInventory) {
        Companion.leaveQueue(player, closeInventory);
    }

    public static final void updateInventories() {
        Companion.updateInventories();
    }

    public static final boolean isQueueKit(BattleKit kit) {
        return Companion.isQueueKit(kit);
    }

    static {
        String queueInventoryTitle =
                StrikePractice.getInstance().getConfiguration().getString("queue-inventory-title");
        Intrinsics.checkNotNullExpressionValue(
                queueInventoryTitle, "getInstance().configurat…(\"queue-inventory-title\")");
        unrankedTitle = CommonUtilKt.translateColors(queueInventoryTitle);
        queueInventoryTitle = StrikePractice.getInstance().getConfiguration()
                .getString("ranked-queue-inventory-title");
        Intrinsics.checkNotNullExpressionValue(
                queueInventoryTitle, "getInstance().configurat…d-queue-inventory-title\")");
        rankedTitle = CommonUtilKt.translateColors(queueInventoryTitle);
        queueInventoryTitle = StrikePractice.getInstance().getConfiguration()
                .getString("premium-queue-inventory-title");
        Intrinsics.checkNotNullExpressionValue(
                queueInventoryTitle, "getInstance().configurat…m-queue-inventory-title\")");
        premiumTitle = CommonUtilKt.translateColors(queueInventoryTitle);
        QueueManager.Companion companion = Companion;
        boolean unusedFlag = false;
        StrikePractice plugin = StrikePractice.getInstance();
        int extraSlots = 0;
        Boolean kitEditorInKitSelector = plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector");
        Intrinsics.checkNotNullExpressionValue(
                kitEditorInKitSelector, "plugin.configuration.get…-editor-in-kit-selector\")");
        if (kitEditorInKitSelector) {
            extraSlots++;
        }
        Boolean leaveQueueItem = plugin.getConfiguration().getBoolean("leave-queue-item");
        Intrinsics.checkNotNullExpressionValue(
                leaveQueueItem, "plugin.configuration.get…olean(\"leave-queue-item\")");
        if (leaveQueueItem) {
            extraSlots++;
        }
        loadTry = extraSlots;
    }

    public static final class Companion {
        private Companion() {}

        public final void leaveQueue(final Player p, boolean closeInventory) {
            boolean removed = QueueManager.eloQueue.entrySet()
                    .removeIf(e -> Intrinsics.areEqual(e.getValue(), p.getName()));
            DuelQueueRunnable duelQueueRunnable = DuelQueueRunnable.getRanked(p);
            if (duelQueueRunnable != null) {
                removed = true;
                Collection queuedPlayers = QueueManager.unrankedQueue.get(duelQueueRunnable.getKit());
                if (queuedPlayers != null) {
                    queuedPlayers.remove(duelQueueRunnable);
                }
            }
            if (closeInventory) {
                PlayerInventory.Companion.closeInventorySafe((HumanEntity) p);
            }
            if (!removed) {
                return;
            }

            p.removeMetadata("StrikePracticeWaitingQueue", (Plugin) StrikePractice.getInstance());
            p.removeMetadata("StrikePracticeRankedQueue", (Plugin) StrikePractice.getInstance());
            ScoreboardUpdater.addUpdateNextTick(p.getUniqueId());
            this.updateInventories();
        }

        public final void updateInventories() {
            Boolean noAsyncInventories = StrikePractice.getInstance().getConfiguration()
                    .getBoolean("no-async-inventories");
            if (noAsyncInventories) {
                this.updateInventoriesNow();
            } else {
                Scheduler.runTaskLaterAsynchronously(() -> runAsyncUpdate(), 1L);
            }
        }

        public final boolean isQueueKit(BattleKit k) {
            return (k.getKitTypes().contains(BattleKitType.ANY) || k.getKitTypes().contains(BattleKitType.QUEUE)
                    || k.getKitTypes().contains(BattleKitType.PREMIUM_QUEUE)) && k.getIcon() != null;
        }

        private final void updateInventoriesNow() {
            StrikePractice plugin = StrikePractice.getInstance();
            String rawTemplate = plugin.getConfiguration().getString("in-queue");
            String queueTemplate = CommonUtilKt.translateColors(rawTemplate);
            rawTemplate = plugin.getConfiguration().getString("in-match");
            String matchTemplate = CommonUtilKt.translateColors(rawTemplate);
            Boolean changeIconAmount = plugin.getConfiguration().getBoolean("change-icon-amount");
            Boolean separateQueues = plugin.getConfiguration().getBoolean("separate-queues");
            List allKits = plugin.kits;
            Iterable kitSource = allKits;
            Iterable candidates = kitSource;
            ArrayList queueKits = new ArrayList();
            int regularSlot = 0;
            for (Object rawBattleKit : candidates) {
                BattleKit kit = (BattleKit) rawBattleKit;
                QueueManager.Companion queueManager = QueueManager.Companion;
                if (queueManager.isQueueKit(kit)) {
                    queueKits.add(rawBattleKit);
                }
            }
            Set uniqueKits = CollectionsKt.toSet(queueKits);
            Map regularFightCounts = new HashMap(uniqueKits.size());
            Map premiumFightCounts = new HashMap(uniqueKits.size());
            Collection onlinePlayers = Bukkit.getOnlinePlayers();
            candidates = onlinePlayers;
            for (Object rawPlayer : candidates) {
                Player player = (Player) rawPlayer;
                Fight fight = AbstractFight.getCurrentFight(player);
                if (fight instanceof Duel && ((Duel) fight).isQueue()) {
                    BattleKit kit = ((Duel) fight).getKit();
                    if (((Duel) fight).isPremiumQueue()) {
                        Map premiumCounts = premiumFightCounts;
                        BattleKit selectedKit = kit;
                        Integer previousCount = (Integer) premiumFightCounts.get(kit);
                        Integer updatedCount = (previousCount != null ? previousCount : 0) + 1;
                        premiumCounts.put(selectedKit, updatedCount);
                    } else {
                        Map regularCounts = regularFightCounts;
                        BattleKit selectedKit = kit;
                        Integer oldCount = (Integer) regularFightCounts.get(kit);
                        Integer newCount = (oldCount != null ? oldCount : 0) + 1;
                        regularCounts.put(selectedKit, newCount);
                    }
                }
            }
            int rankedSlot = 0;
            int premiumSlot = 0;
            regularSlot = 0;
            Iterable kitsToDisplay = uniqueKits;
            boolean loopFlag = false;
            for (Object rawBattleKit : kitsToDisplay) {
                BattleKit kit = (BattleKit) rawBattleKit;
                try {
                    ItemStack icon = kit.getIcon().clone();
                    ItemStack item = icon;
                    ItemMeta meta = item.getItemMeta();
                    List loreLines = new ArrayList(4);
                    int queuedCount;
                    if (kit.isElo()) {
                        QueueManager.Companion companion = QueueManager.Companion;
                        queuedCount = companion.getQueuedCount(kit, false);
                    } else {
                        String playerName = QueueManager.eloQueue.get(kit);
                        queuedCount = playerName != null && Bukkit.getPlayer(playerName) != null ? 1 : 0;
                    }
                    int displayCount = queuedCount;
                    if (changeIconAmount) {
                        item.setAmount(displayCount + 1);
                    }
                    CharSequence queueText = queueTemplate;
                    Regex newlinePattern = new Regex("\\\\n");
                    int splitLimit = 0;
                    Collection queueSegments = newlinePattern.split(queueText, splitLimit);
                    Collection queueLines = queueSegments;
                    String[] queueParts = (String[]) queueLines.toArray(new String[0]);
                    int lineIndex = 0;
                    for (int lineCount = queueParts.length; lineIndex < lineCount; lineIndex++) {
                        String line = queueParts[lineIndex];
                        CharSequence segmentText = line;
                        Regex splitPattern = new Regex(".split");
                        int segmentLimit = 0;
                        Collection segments = splitPattern.split(segmentText, segmentLimit);
                        Collection lineSegments = segments;
                        String[] queueTokens = (String[]) lineSegments.toArray(new String[0]);
                        int segmentIndex = 0;
                        for (int segmentCount = queueTokens.length;
                        segmentIndex < segmentCount;
                        segmentIndex++) {
                            String segment = queueTokens[segmentIndex];
                            String formattedSegment = StringsKt.replace(segment,
                                    "<players>", String.valueOf(displayCount), false);
                            String kitName = kit.getFancyName();
                            loreLines.add(StringsKt.replace(formattedSegment, "<kit>", kitName, false));
                        }
                    }
                    int playingCount = ((Number) regularFightCounts.getOrDefault(kit, 0)).intValue();
                    CharSequence matchText = matchTemplate;
                    Regex matchNewline = new Regex("\\\\n");
                    int lineLimit = 0;
                    Collection matchSegments = matchNewline.split(matchText, lineLimit);
                    boolean splitFlag = false;
                    Collection matchLines = matchSegments;
                    String[] matchParts = (String[]) matchLines.toArray(new String[0]);
                    int matchIndex = 0;
                    for (int matchCount = matchParts.length;
                    matchIndex < matchCount;
                    matchIndex++) {
                        String loreLine = matchParts[matchIndex];
                        CharSequence partText = loreLine;
                        Regex partPattern = new Regex(".split");
                        int partLimit = 0;
                        Collection partsList = partPattern.split(partText, partLimit);
                        Collection matchTokens = partsList;
                        String[] parts = (String[]) matchTokens.toArray(new String[0]);
                        int partIndex = 0;
                        for (int partCount = parts.length; partIndex < partCount; partIndex++) {
                            String part = parts[partIndex];
                            String formattedPart =
                                    StringsKt.replace(part, "<players>", String.valueOf(playingCount), false);
                            String kitName = kit.getFancyName();
                            formattedPart = StringsKt.replace(formattedPart, "<kit>", kitName, false);
                            kitName = kit.getName();
                            loreLines.add(StringsKt.replace(formattedPart, "<raw_kit>", kitName, false));
                        }
                    }
                    Iterable loreSource = loreLines;
                    ItemMeta iconMeta = meta;
                    Iterable rawLore = loreSource;
                    ArrayList expandedLore = new ArrayList(CollectionsKt.collectionSizeOrDefault(loreSource, 10));
                    boolean filterFlag = false;
                    for (Object rawString : rawLore) {
                        String text = (String) rawString;
                        ArrayList destination = expandedLore;
                        destination.add(plugin.getPlaceholders().doCommonPlaceholders(null, text, ""));
                    }
                    List expandedLines = expandedLore;
                    iconMeta = iconMeta;
                    Iterable unfilteredLore = expandedLines;
                    ArrayList visibleLore = new ArrayList();
                    filterFlag = false;
                    for (Object rawString : unfilteredLore) {
                        String line = (String) rawString;
                        if (!StringsKt.contains(line, "[display=false]", false)) {
                            visibleLore.add(rawString);
                        }
                    }
                    iconMeta.setLore(visibleLore);
                    item.setItemMeta(meta);
                    Set kitTypes = kit.getKitTypes();
                    if (kit.isElo() && kitTypes.contains(BattleKitType.PREMIUM_QUEUE)) {
                        item.setAmount(QueueManager.Companion.getQueuedCount(kit, true) + 1);
                        Map openInventories = QueueManager.openInventories;
                        splitFlag = false;
                        for (Entry entry : (Iterable<Entry>) (openInventories.entrySet())) {
                            Entry otherEntry = entry;
                            if (Intrinsics.areEqual(((Inventory) otherEntry.getValue()).getHolder(),
                                    QueueManager.PREMIUM_HOLDER)) {
                                ((Inventory) otherEntry.getValue()).setItem(premiumSlot,
                                        createQueueItem(item, loreLines, plugin, (UUID) otherEntry.getKey()));
                            }
                        }
                        premiumSlot++;
                    }
                    if (kitTypes.contains(BattleKitType.QUEUE) || kitTypes.contains(BattleKitType.ANY)) {
                        if (separateQueues && kit.isElo()) {
                            Map openInventories = QueueManager.openInventories;
                            splitFlag = false;
                            for (Entry entry : (Iterable<Entry>) (openInventories.entrySet())) {
                                Entry otherEntry = entry;
                                if (Intrinsics.areEqual(((Inventory) otherEntry.getValue()).getHolder(),
                                        QueueManager.UNRANKED_HOLDER)) {
                                    ((Inventory) otherEntry.getValue()).setItem(rankedSlot, createQueueItem(item,
                                        loreLines, plugin, (UUID) otherEntry.getKey()));
                                }
                            }
                            rankedSlot++;
                        } else {
                            Map openInventories = QueueManager.openInventories;
                            splitFlag = false;
                            for (Entry entry : (Iterable<Entry>) (openInventories.entrySet())) {
                                Entry otherEntry = entry;
                                if (Intrinsics.areEqual(((Inventory) otherEntry.getValue()).getHolder(),
                                        QueueManager.RANKED_HOLDER)) {
                                    ((Inventory) otherEntry.getValue()).setItem(regularSlot,
                                        createQueueItem(item, loreLines, plugin, (UUID) otherEntry.getKey()));
                                }
                            }
                            regularSlot++;
                        }
                    }
                } catch (Exception failure) {
                    Bukkit.getLogger().warning("Error processing queue update for kit " + kit.getName());
                    failure.printStackTrace();
                }
            }
            Map openInventories = QueueManager.openInventories;
            loopFlag = false;
            for (Entry entry : (Iterable<Entry>) (openInventories.entrySet())) {
                Entry otherEntry = entry;
                Player player = Bukkit.getPlayer((UUID) otherEntry.getKey());
                if (player != null) {
                    player.updateInventory();
                }
            }
        }

        private final int getQueuedCount(BattleKit kit, boolean premium) {
            Collection elements = QueueManager.unrankedQueue.get(kit);
            int count;
            if (elements != null) {
                Collection queueEntries = elements;
                if (queueEntries instanceof Collection && ((Collection) queueEntries).isEmpty()) {
                    count = 0;
                } else {
                    int matchingCount = 0;
                    for (Object rawDuelQueueRunnable : queueEntries) {
                        DuelQueueRunnable duelQueueRunnable = (DuelQueueRunnable) rawDuelQueueRunnable;
                        if ((duelQueueRunnable.isPremium() == premium) && (++matchingCount < 0)) {
                            CollectionsKt.throwCountOverflow();
                        }
                    }
                    count = matchingCount;
                }
            } else {
                count = 0;
            }
            return count;
        }

        private final Inventory createUnrankedInventory() {
            StrikePractice plugin = StrikePractice.getInstance();
            return this.buildQueueInventory(QueueManager.unrankedTitle, plugin.practiceUtils.getKitSelectorSize(
                    false, !plugin.getConfiguration().getBoolean("separate-queues"),
                    BattleKitType.QUEUE, QueueManager.loadTry), QueueManager.RANKED_HOLDER);
        }

        private final Inventory createRankedInventory() {
            return this.buildQueueInventory(QueueManager.rankedTitle, StrikePractice.getInstance().practiceUtils
                    .getKitSelectorSize(false, true, true, BattleKitType.QUEUE, QueueManager.loadTry),
                    QueueManager.UNRANKED_HOLDER);
        }

        private final Inventory createPremiumInventory() {
            return this.buildQueueInventory(QueueManager.premiumTitle,
                    StrikePractice.getInstance().practiceUtils.getKitSelectorSize(false, true,
                    true, BattleKitType.PREMIUM_QUEUE, QueueManager.loadTry), QueueManager.PREMIUM_HOLDER);
        }

        private final Inventory buildQueueInventory(String title, int size, InventoryHolder inventoryHolder) {
            StrikePractice plugin = StrikePractice.getInstance();
            int count = 0;
            ItemStack item = null;
            Boolean kitEditorInKitSelector = plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector");
            if (kitEditorInKitSelector) {
                count++;
                item = new ItemStack(Material.getMaterial(plugin.getConfiguration()
                        .getString("kit-selector-editor-material")));
                ItemMeta meta = item.getItemMeta();
                String kitSelectorEditorName = plugin.getConfiguration().getString("kit-selector-editor-name");
                meta.setDisplayName(CommonUtilKt.translateColors(kitSelectorEditorName));
                item.setItemMeta(meta);
            }
            ItemStack otherItem = null;
            kitEditorInKitSelector = plugin.getConfiguration().getBoolean("leave-queue-item");
            if (kitEditorInKitSelector) {
                count++;
                otherItem = new ItemStack(Material.WOOL);
                otherItem.setDurability((short) 14);
                ItemMeta meta = otherItem.getItemMeta();
                String quitItemName = plugin.getConfiguration().getString("quit-item-name");
                meta.setDisplayName(CommonUtilKt.translateColors(quitItemName));
                otherItem.setItemMeta(meta);
            }
            Inventory inventory = Bukkit.createInventory(inventoryHolder, size, title);
            if (item != null) {
                if (otherItem == null) {
                    inventory.setItem(inventory.getSize() - 1, item);
                } else {
                    inventory.setItem(inventory.getSize() - 2, item);
                }
            }
            if (otherItem != null) {
                inventory.setItem(inventory.getSize() - 1, otherItem);
            }
            this.updateInventories();
            return inventory;
        }

        private static final boolean testPredicate(Function1 $tmp0, Object argument) {
            return (Boolean) $tmp0.invoke(argument);
        }

        private static final void runAsyncUpdate() {
            QueueManager.Companion.updateInventoriesNow();
        }

        private static final ItemStack createQueueItem(
                ItemStack item, List<String> loreLines, StrikePractice plugin, UUID playerId) {
            ItemStack otherItem = item.clone();
            ItemStack currentItem = otherItem;
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                ItemMeta meta = currentItem.getItemMeta();
                ItemMeta iconMeta = meta;
                ItemStack candidateItem = currentItem;
                Iterable source = loreLines;
                ItemMeta loreMeta = iconMeta;
                boolean loopFlag = false;
                Iterable loreSource = source;
                ArrayList lore = new ArrayList(CollectionsKt.collectionSizeOrDefault(source, 10));
                boolean mappingFlag = false;
                for (Object rawString : loreSource) {
                    String line = (String) rawString;
                    ArrayList formattedLines = lore;
                    formattedLines.add(plugin.getPlaceholders().replacePlaceholders(player, line, "", false));
                }
                source = lore;
                loreMeta = loreMeta;
                loopFlag = false;
                loreSource = source;
                lore = new ArrayList();
                mappingFlag = false;
                for (Object rawString : loreSource) {
                    String text = (String) rawString;
                    if (!StringsKt.contains(text, "[display=false]", false)) {
                        lore.add(rawString);
                    }
                }
                loreMeta.setLore(lore);
                candidateItem.setItemMeta(meta);
            }
            return otherItem;
        }
    }
}
