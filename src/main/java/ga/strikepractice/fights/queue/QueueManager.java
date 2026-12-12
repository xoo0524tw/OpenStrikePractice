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

import kotlin.jvm.functions.Function1;
import kotlin.text.Regex;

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
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.Map;
import java.util.Objects;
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
                if ("leave".equalsIgnoreCase(subcommand)) {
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
                Set<BattleKitType> members = new LinkedHashSet<>(Arrays.asList(battleKitTypes));
                if (kit != null) {
                    Set<BattleKitType> kitTypes = kit.getKitTypes();
                    boolean valid;
                    if (kitTypes instanceof Collection && ((Collection) kitTypes).isEmpty()) {
                        valid = false;
                    } else {
                        Iterator<BattleKitType> kitTypeIterator = kitTypes.iterator();
                        while (true) {
                            if (!kitTypeIterator.hasNext()) {
                                valid = false;
                                break;
                            }
                            Object kitTypeEntry = kitTypeIterator.next();
                            BattleKitType battleKitType = (BattleKitType) kitTypeEntry;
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
    public final void onQuit(PlayerQuitEvent event) {
        QueueManager.Companion companion = Companion;
        Player player = event.getPlayer();
        companion.leaveQueue(player, true);
        if (openInventories.remove(event.getPlayer().getUniqueId()) != null) {
            SPDebugger.debug(event.getPlayer().getName() + " removed from queue view (quit)");
        }
    }

    @EventHandler
    public final void onInventoryClose(InventoryCloseEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        if (openInventories.remove(playerId) != null) {
            SPDebugger.debug(event.getPlayer().getName() + " removed from queue view (close)");
        }
    }

    @EventHandler
    public final void onDeath(PlayerDeathEvent event) {
        QueueManager.Companion companion = Companion;
        Player entity = event.getEntity();
        companion.leaveQueue(entity, true);
    }

    @EventHandler
    public final void onInventoryClick(InventoryClickEvent event) {
        ItemStack clickedItem = event.getCurrentItem();
        if (!(clickedItem != null && event.getInventory() != null && event.getView().getTitle() != null)) {
            return;
        }

        boolean premium = Objects.equals(event.getInventory().getHolder(), PREMIUM_HOLDER);
        boolean unrankedOrPremium = premium || Objects.equals(event.getInventory().getHolder(), UNRANKED_HOLDER);
        if (!(unrankedOrPremium || Objects.equals(event.getInventory().getHolder(), RANKED_HOLDER))) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player && ItemStackUtil.isValid(event.getCurrentItem()))) {
            return;
        }

        HumanEntity humanEntity = event.getWhoClicked();
        Objects.requireNonNull(humanEntity, "null cannot be cast to non-null type org.bukkit.entity.Player");
        Player player = (Player) humanEntity;
        if (Objects.equals(event.getClickedInventory(), player.getInventory())) {
            return;
        }

        Boolean leaveQueueItem = this.plugin.getConfiguration().getBoolean("leave-queue-item");
        if (leaveQueueItem && clickedItem.getType() == Material.WOOL
                && clickedItem.getItemMeta().hasDisplayName()
                && event.getSlot() == event.getInventory().getSize() - 1) {
            this.plugin.sendMessage((CommandSender) player, "left-queue");
            Companion.leaveQueue(player, false);
            StrikePractice.getInstance().practiceUtils.giveSpawnItems(player);
        } else {
            if (clickedItem.getItemMeta().hasDisplayName()
                    && event.getSlot() == event.getInventory().getSize() - (leaveQueueItem ? 2 : 1)) {
                Boolean kitEditorInKitSelector =
                        this.plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector");
                if (kitEditorInKitSelector) {
                    this.plugin.getPlayerKitsHandler().openKitEditor(player);
                    return;
                }
            }
            List<BattleKit> kits = BattleKit.getKits(clickedItem);
            Iterator<BattleKit> kitIterator = kits.iterator();
            Object matchedKit;
            while (true) {
                if (kitIterator.hasNext()) {
                    Object kitCandidate = kitIterator.next();
                    BattleKit kit = (BattleKit) kitCandidate;
                    if (unrankedOrPremium != kit.isElo()) {
                        continue;
                    }
                    matchedKit = kitCandidate;
                    break;
                }
                matchedKit = null;
                break;
            }
            BattleKit kit = (BattleKit) matchedKit;
            if (kit == null) {
                player.sendMessage(CommonUtilKt.translateColors("&cInvalid kit!"));
            } else {
                if (event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT) {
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

    public final void tryJoinQueue(Player player, BattleKit kit, boolean premium) {
        int ping = this.plugin.getNMSProvider().getAccess().getPing(player);
        if (kit == null) {
            player.sendMessage(ChatColor.RED.toString() + "Error: invalid kit... try another kit and contact admins!");
        } else if (!DefaultPlayerStats.getStats().containsKey(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED.toString() + "Please try again!");
        } else {
            DefaultPlayerStats stats = DefaultPlayerStats.getStats(player.getUniqueId());
            PlayerStats playerStats = stats;
            if (kit.isElo() && !premium) {
                Boolean limitRankeds = this.plugin.getConfiguration().getBoolean("limit-rankeds");
                if (limitRankeds && playerStats.getRankedsLeft() <= 0) {
                    this.plugin.sendMessage((CommandSender) player, "no-rankeds-left");
                    return;
                }
            }
            if (!kit.isElo() && !premium) {
                Boolean limitUnrankeds = this.plugin.getConfiguration().getBoolean("limit-unrankeds");
                if (limitUnrankeds && playerStats.getUnrankedsLeft() <= 0) {
                    this.plugin.sendMessage((CommandSender) player, "no-unrankeds-left");
                    return;
                }
            }
            if (premium && playerStats.getPremiumMatches() <= 0) {
                this.plugin.sendMessage((CommandSender) player, "no-premium-matches-left");
            } else {
                if (kit.isElo()) {
                    Integer maxRankedQueuePing = this.plugin.getConfiguration().getInt("max-ranked-queue-ping");
                    if (ping > maxRankedQueuePing.intValue()) {
                        this.plugin.sendMessage((CommandSender) player, "queue-ping-limit",
                                Collections.singletonMap("<ping>", ping));
                        return;
                    }
                }
                if (player.hasMetadata("StrikePracticeQueueFightsCooldown")
                        && !PermissionsManager.hasPermission((CommandSender) player, Permission.COOLDOWN_BYPASS)) {
                    Boolean queueCooldown = this.plugin.getConfiguration().getBoolean("queue-cooldown");
                    if (queueCooldown) {
                        MetadataValue metadataValue =
                                this.plugin.getMetadata((Metadatable) player, "StrikePracticeQueueFightsCooldown");
                        if ((metadataValue != null ? metadataValue.value() : null) != null) {
                            int queueCooldownTime = this.plugin.getConfiguration().getInt("queue-cooldown-time")
                                    * 1000;
                            if (metadataValue.asLong() + queueCooldownTime > System.currentTimeMillis()) {
                                this.plugin.sendMessage((CommandSender) player, "queue-cooldown",
                                        Collections.singletonMap("<time>", (metadataValue.asLong()
                                        + queueCooldownTime - System.currentTimeMillis()) / 1000));
                                PlayerInventory.Companion.closeInventorySafe((HumanEntity) player);
                                return;
                            }
                        }
                    }
                }
                if (kit.isElo() && player.hasMetadata("StrikePracticeQueueFightsCooldown")
                        && !PermissionsManager.hasPermission((CommandSender) player, Permission.COOLDOWN_BYPASS)) {
                    Boolean eloQueueCooldown = this.plugin.getConfiguration().getBoolean("elo-queue-cooldown");
                    if (eloQueueCooldown) {
                        MetadataValue metadataValue =
                                this.plugin.getMetadata((Metadatable) player, "StrikePracticeQueueFightsCooldown");
                        if ((metadataValue != null ? metadataValue.value() : null) != null) {
                            int eloQueueCooldownTime =
                                    this.plugin.getConfiguration().getInt("elo-queue-cooldown-time") * 1000;
                            if (metadataValue.asLong() + eloQueueCooldownTime > System.currentTimeMillis()) {
                                this.plugin.sendMessage((CommandSender) player, "elo-queue-cooldown",
                                        Collections.singletonMap("<time>", (metadataValue.asLong()
                                        + eloQueueCooldownTime - System.currentTimeMillis()) / 1000));
                                PlayerInventory.Companion.closeInventorySafe((HumanEntity) player);
                                return;
                            }
                        }
                    }
                }
                Companion.leaveQueue(player, false);
                if (kit.isElo()) {
                    int kills = DefaultPlayerStats.getStats(player.getUniqueId()).getKills();
                    Integer rankedKillsRequired = this.plugin.getConfiguration().getInt("ranked.kills-required");
                    boolean hasPermission =
                            PermissionsManager.hasPermission((CommandSender) player, Permission.QUEUE_BYPASS);
                    if (kills < rankedKillsRequired && !hasPermission) {
                        StrikePractice plugin = this.plugin;
                        CommandSender sender = (CommandSender) player;
                        Map<String, Object> tokens = new LinkedHashMap<>();
                        tokens.put("<kills>", kills);
                        tokens.put("<needed>", rankedKillsRequired - kills);
                        tokens.put("<required>", rankedKillsRequired);
                        plugin.sendMessage(sender, "ranked-kills-required", tokens);
                        return;
                    }
                    if (PermissionsManager.hasPermission((CommandSender) player, Permission.ADMIN)
                            && kills < rankedKillsRequired) {
                        player.sendMessage("§7[SP] Bypassing 'ranked.kills-required' with " + Permission.QUEUE_BYPASS);
                    }
                }
                this.joinQueue(player, kit, premium);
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
                Collections.singletonMap("<kit>", kit.getFancyName()));
        if (kit.isElo()) {
            DuelQueueRunnable duelQueueRunnable = new DuelQueueRunnable(this.plugin, player, kit, premium);
            Collection<DuelQueueRunnable> queuedDuels = unrankedQueue.computeIfAbsent(kit,
                    ignoredKit -> java.util.Collections.newSetFromMap(new ConcurrentHashMap<>(4)));
            queuedDuels.add(duelQueueRunnable);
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
                Map<BattleKit, String> waitingPlayers = eloQueue;
                String name = player.getName();
                waitingPlayers.put(kit, name);
                Companion.updateInventories();
                player.setMetadata("StrikePracticeWaitingQueue",
                        (MetadataValue) (new FixedMetadataValue((Plugin) this.plugin, System.currentTimeMillis())));
                this.plugin.practiceUtils.giveSpawnItems(player);
            }
        }
        ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
    }

    private final void openModernMenu(Player player, String label) {
        if ("ranked".equalsIgnoreCase(label)) {
            new RankedMenu(player).openAsync();
        } else {
            String lowerCase = label.toLowerCase(Locale.ROOT);
            if (lowerCase.contains("premium")) {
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
        Inventory inventory = null;
        if ("ranked".equalsIgnoreCase(label) && this.plugin.getConfiguration().getBoolean("separate-queues")) {
            inventory = Companion.createRankedInventory();
        } else {
            String lowerCase = label.toLowerCase(Locale.ROOT);
            if (lowerCase.contains("premium")) {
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

        Map<UUID, Inventory> queueInventories = openInventories;
        UUID playerId = player.getUniqueId();
        queueInventories.put(playerId, inventory);
        player.openInventory(inventory);
        Companion.updateInventories();
    }

    private static final Collection invokeFunction(Function1 callback, Object argument) {
        return (Collection<DuelQueueRunnable>) callback.invoke(argument);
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
        Objects.requireNonNull(queueInventoryTitle,
                "getInstance().configurat…(\"queue-inventory-title\") must not be null");
        unrankedTitle = CommonUtilKt.translateColors(queueInventoryTitle);
        queueInventoryTitle = StrikePractice.getInstance().getConfiguration()
                .getString("ranked-queue-inventory-title");
        Objects.requireNonNull(queueInventoryTitle,
                "getInstance().configurat…d-queue-inventory-title\") must not be null");
        rankedTitle = CommonUtilKt.translateColors(queueInventoryTitle);
        queueInventoryTitle = StrikePractice.getInstance().getConfiguration()
                .getString("premium-queue-inventory-title");
        Objects.requireNonNull(queueInventoryTitle,
                "getInstance().configurat…m-queue-inventory-title\") must not be null");
        premiumTitle = CommonUtilKt.translateColors(queueInventoryTitle);
        StrikePractice plugin = StrikePractice.getInstance();
        int extraSlots = 0;
        Boolean kitEditorInKitSelector = plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector");
        Objects.requireNonNull(kitEditorInKitSelector,
                "plugin.configuration.get…-editor-in-kit-selector\") must not be null");
        if (kitEditorInKitSelector) {
            extraSlots++;
        }
        Boolean leaveQueueItem = plugin.getConfiguration().getBoolean("leave-queue-item");
        Objects.requireNonNull(leaveQueueItem,
                "plugin.configuration.get…olean(\"leave-queue-item\") must not be null");
        if (leaveQueueItem) {
            extraSlots++;
        }
        loadTry = extraSlots;
    }

    public static final class Companion {
        private Companion() {}

        public final void leaveQueue(final Player player, boolean closeInventory) {
            boolean removed = QueueManager.eloQueue.entrySet()
                    .removeIf(queueEntry -> Objects.equals(queueEntry.getValue(), player.getName()));
            DuelQueueRunnable duelQueueRunnable = DuelQueueRunnable.getRanked(player);
            if (duelQueueRunnable != null) {
                removed = true;
                Collection<DuelQueueRunnable> queuedPlayers = QueueManager.unrankedQueue.get(duelQueueRunnable.getKit());
                if (queuedPlayers != null) {
                    queuedPlayers.remove(duelQueueRunnable);
                }
            }
            if (closeInventory) {
                PlayerInventory.Companion.closeInventorySafe((HumanEntity) player);
            }
            if (!removed) {
                return;
            }

            player.removeMetadata("StrikePracticeWaitingQueue", (Plugin) StrikePractice.getInstance());
            player.removeMetadata("StrikePracticeRankedQueue", (Plugin) StrikePractice.getInstance());
            ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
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

        public final boolean isQueueKit(BattleKit kit) {
            return (kit.getKitTypes().contains(BattleKitType.ANY) || kit.getKitTypes().contains(BattleKitType.QUEUE)
                    || kit.getKitTypes().contains(BattleKitType.PREMIUM_QUEUE)) && kit.getIcon() != null;
        }

        private final void updateInventoriesNow() {
            StrikePractice plugin = StrikePractice.getInstance();
            String rawTemplate = plugin.getConfiguration().getString("in-queue");
            String queueTemplate = CommonUtilKt.translateColors(rawTemplate);
            rawTemplate = plugin.getConfiguration().getString("in-match");
            String matchTemplate = CommonUtilKt.translateColors(rawTemplate);
            Boolean changeIconAmount = plugin.getConfiguration().getBoolean("change-icon-amount");
            Boolean separateQueues = plugin.getConfiguration().getBoolean("separate-queues");
            List<BattleKit> availableKits = plugin.kits;
            List<BattleKit> queueKits = new ArrayList<>();
            for (BattleKit kit : availableKits) {
                if (QueueManager.Companion.isQueueKit(kit)) {
                    queueKits.add(kit);
                }
            }
            Set<BattleKit> uniqueKits = new LinkedHashSet<>(queueKits);
            Map<BattleKit, Integer> regularFightCounts = new HashMap<>(uniqueKits.size());
            Map<BattleKit, Integer> premiumFightCounts = new HashMap<>(uniqueKits.size());
            for (Player player : Bukkit.getOnlinePlayers()) {
                Fight fight = AbstractFight.getCurrentFight(player);
                if (fight instanceof Duel && ((Duel) fight).isQueue()) {
                    BattleKit kit = ((Duel) fight).getKit();
                    if (((Duel) fight).isPremiumQueue()) {
                        Integer previousCount = premiumFightCounts.get(kit);
                        Integer updatedCount = (previousCount != null ? previousCount : 0) + 1;
                        premiumFightCounts.put(kit, updatedCount);
                    } else {
                        Integer oldCount = regularFightCounts.get(kit);
                        Integer newCount = (oldCount != null ? oldCount : 0) + 1;
                        regularFightCounts.put(kit, newCount);
                    }
                }
            }
            int rankedSlot = 0;
            int premiumSlot = 0;
            int regularSlot = 0;
            for (BattleKit kit : uniqueKits) {
                try {
                    ItemStack icon = kit.getIcon().clone();
                    ItemMeta meta = icon.getItemMeta();
                    List<String> loreLines = new ArrayList<>(4);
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
                        icon.setAmount(displayCount + 1);
                    }
                    CharSequence queueText = queueTemplate;
                    Regex newlinePattern = new Regex("\\\\n");
                    int splitLimit = 0;
                    Collection<String> queueSegments = newlinePattern.split(queueText, splitLimit);
                    String[] queueParts = queueSegments.toArray(new String[0]);
                    int lineIndex = 0;
                    for (int lineCount = queueParts.length; lineIndex < lineCount; lineIndex++) {
                        String line = queueParts[lineIndex];
                        CharSequence segmentText = line;
                        Regex splitPattern = new Regex(".split");
                        int segmentLimit = 0;
                        Collection<String> segments = splitPattern.split(segmentText, segmentLimit);
                        String[] queueTokens = segments.toArray(new String[0]);
                        int segmentIndex = 0;
                        for (int segmentCount = queueTokens.length;
                        segmentIndex < segmentCount;
                        segmentIndex++) {
                            String segment = queueTokens[segmentIndex];
                            String formattedSegment = segment.replace("<players>", String.valueOf(displayCount));
                            String kitName = kit.getFancyName();
                            loreLines.add(formattedSegment.replace("<kit>", kitName));
                        }
                    }
                    int playingCount = ((Number) regularFightCounts.getOrDefault(kit, 0)).intValue();
                    CharSequence matchText = matchTemplate;
                    Regex matchNewline = new Regex("\\\\n");
                    int lineLimit = 0;
                    Collection<String> matchSegments = matchNewline.split(matchText, lineLimit);
                    String[] matchParts = matchSegments.toArray(new String[0]);
                    int matchIndex = 0;
                    for (int matchCount = matchParts.length;
                    matchIndex < matchCount;
                    matchIndex++) {
                        String loreLine = matchParts[matchIndex];
                        CharSequence partText = loreLine;
                        Regex partPattern = new Regex(".split");
                        int partLimit = 0;
                        Collection<String> partsList = partPattern.split(partText, partLimit);
                        String[] parts = partsList.toArray(new String[0]);
                        int partIndex = 0;
                        for (int partCount = parts.length; partIndex < partCount; partIndex++) {
                            String part = parts[partIndex];
                            String formattedPart =
                                    part.replace("<players>", String.valueOf(playingCount));
                            String kitName = kit.getFancyName();
                            formattedPart = formattedPart.replace("<kit>", kitName);
                            kitName = kit.getName();
                            loreLines.add(formattedPart.replace("<raw_kit>", kitName));
                        }
                    }
                    List<String> expandedLore = new ArrayList<>(loreLines.size());
                    for (String text : loreLines) {
                        expandedLore.add(plugin.getPlaceholders().doCommonPlaceholders(null, text, ""));
                    }
                    List<String> visibleLore = new ArrayList<>();
                    for (String line : expandedLore) {
                        if (!line.contains("[display=false]")) {
                            visibleLore.add(line);
                        }
                    }
                    meta.setLore(visibleLore);
                    icon.setItemMeta(meta);
                    Set<BattleKitType> kitTypes = kit.getKitTypes();
                    if (kit.isElo() && kitTypes.contains(BattleKitType.PREMIUM_QUEUE)) {
                        icon.setAmount(QueueManager.Companion.getQueuedCount(kit, true) + 1);
                        Map<UUID, Inventory> openInventories = QueueManager.openInventories;
                        for (Entry<UUID, Inventory> entry : openInventories.entrySet()) {
                            if (Objects.equals(entry.getValue().getHolder(),
                                    QueueManager.PREMIUM_HOLDER)) {
                                entry.getValue().setItem(premiumSlot,
                                        createQueueItem(icon, loreLines, plugin, entry.getKey()));
                            }
                        }
                        premiumSlot++;
                    }
                    if (kitTypes.contains(BattleKitType.QUEUE) || kitTypes.contains(BattleKitType.ANY)) {
                        if (separateQueues && kit.isElo()) {
                            Map<UUID, Inventory> openInventories = QueueManager.openInventories;
                            for (Entry<UUID, Inventory> entry : openInventories.entrySet()) {
                                if (Objects.equals(entry.getValue().getHolder(),
                                        QueueManager.UNRANKED_HOLDER)) {
                                    entry.getValue().setItem(rankedSlot, createQueueItem(icon,
                                        loreLines, plugin, entry.getKey()));
                                }
                            }
                            rankedSlot++;
                        } else {
                            Map<UUID, Inventory> openInventories = QueueManager.openInventories;
                            for (Entry<UUID, Inventory> entry : openInventories.entrySet()) {
                                if (Objects.equals(entry.getValue().getHolder(),
                                        QueueManager.RANKED_HOLDER)) {
                                    entry.getValue().setItem(regularSlot,
                                        createQueueItem(icon, loreLines, plugin, entry.getKey()));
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
            Map<UUID, Inventory> openInventories = QueueManager.openInventories;
            for (Entry<UUID, Inventory> entry : openInventories.entrySet()) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) {
                    player.updateInventory();
                }
            }
        }

        private final int getQueuedCount(BattleKit kit, boolean premium) {
            Collection<DuelQueueRunnable> queuedDuels = QueueManager.unrankedQueue.get(kit);
            int count;
            if (queuedDuels != null) {
                if (queuedDuels instanceof Collection && queuedDuels.isEmpty()) {
                    count = 0;
                } else {
                    int matchingCount = 0;
                    for (Object queueEntry : queuedDuels) {
                        DuelQueueRunnable duelQueueRunnable = (DuelQueueRunnable) queueEntry;
                        if ((duelQueueRunnable.isPremium() == premium) && (++matchingCount < 0)) {
                            throw new ArithmeticException("Count overflow has happened.");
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

        private static final boolean testPredicate(Function1 callback, Object argument) {
            return (Boolean) callback.invoke(argument);
        }

        private static final void runAsyncUpdate() {
            QueueManager.Companion.updateInventoriesNow();
        }

        private static final ItemStack createQueueItem(
                ItemStack item, List<String> loreLines, StrikePractice plugin, UUID playerId) {
            ItemStack otherItem = item.clone();
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                ItemMeta meta = otherItem.getItemMeta();
                List<String> expandedLore = new ArrayList<>(loreLines.size());
                for (String line : loreLines) {
                    expandedLore.add(plugin.getPlaceholders().replacePlaceholders(player, line, "", false));
                }
                List<String> visibleLore = new ArrayList<>();
                for (String line : expandedLore) {
                    if (!line.contains("[display=false]")) {
                        visibleLore.add(line);
                    }
                }
                meta.setLore(visibleLore);
                otherItem.setItemMeta(meta);
            }
            return otherItem;
        }
    }
}
