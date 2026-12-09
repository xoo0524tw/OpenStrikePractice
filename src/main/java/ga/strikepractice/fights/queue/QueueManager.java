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

    public static Map<BattleKit, Collection<DuelQueueRunnable>> unrankedQueue =
            new ConcurrentHashMap<>();

    private static final Map<UUID, Inventory> openInventories = new ConcurrentHashMap<>();

    private static String unrankedTitle;

    private static String rankedTitle;

    private static String premiumTitle;

    private static final InventoryHolder RANKED_HOLDER = QueueManager::getUnrankedInventory;

    private static final InventoryHolder UNRANKED_HOLDER = QueueManager::is;

    private static final InventoryHolder PREMIUM_HOLDER = QueueManager::getRankedInventory;

    private static final int loadTry;

    public QueueManager(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player) {
            if (args.length != 0) {
                String var5 = args[0];
                if (StringsKt.equals(var5, "leave", true)) {
                    this.plugin.sendMessage(sender, "left-queue");
                    Companion.leaveQueue((Player) sender, false);
                    if (!AbstractFight.isInFight((Player) sender)) {
                        StrikePractice.getInstance().practiceUtils.giveSpawnItems((Player) sender);
                    }
                    return true;
                }
                BattleKit var6 = StrikePractice.getAPI().getKit(var5);
                BattleKitType[] var8 =
                        new BattleKitType[] {
                            BattleKitType.ANY, BattleKitType.QUEUE, BattleKitType.PREMIUM_QUEUE
                        };
                Set var7 = SetsKt.setOf(var8);
                if (var6 != null) {
                    Set var10000 = var6.getKitTypes();
                    Set var14 = var10000;
                    boolean var15;
                    if (var14 instanceof Collection && ((Collection) var14).isEmpty()) {
                        var15 = false;
                    } else {
                        Iterator var10 = var14.iterator();
                        while (true) {
                            if (!var10.hasNext()) {
                                var15 = false;
                                break;
                            }
                            Object var11 = var10.next();
                            BattleKitType var12 = (BattleKitType) var11;
                            if (var7.contains(var12)) {
                                var15 = true;
                                break;
                            }
                        }
                    }
                    if (var15) {
                        if (this.canJoin((Player) sender)) {
                            this.tryJoinQueue(
                                    (Player) sender,
                                    var6,
                                    var6.getKitTypes().contains(BattleKitType.PREMIUM_QUEUE));
                        }
                        return true;
                    }
                }
            }
            Boolean var16 = this.plugin.getConfiguration().getBoolean("modern-kit-guis");
            if (var16) {
                this.openModernMenu((Player) sender, label);
            } else {
                this.openLegacyMenu((Player) sender, label);
            }
        }
        return true;
    }

    @EventHandler
    public final void onQuit(PlayerQuitEvent e) {
        QueueManager.Companion var10000 = Companion;
        Player var10001 = e.getPlayer();
        var10000.leaveQueue(var10001, true);
        if (openInventories.remove(e.getPlayer().getUniqueId()) != null) {
            SPDebugger.debug(e.getPlayer().getName() + " removed from queue view (quit)");
        }
    }

    @EventHandler
    public final void onInventoryClose(InventoryCloseEvent e) {
        UUID var2 = e.getPlayer().getUniqueId();
        if (openInventories.remove(var2) != null) {
            SPDebugger.debug(e.getPlayer().getName() + " removed from queue view (close)");
        }
    }

    @EventHandler
    public final void onDeath(PlayerDeathEvent e) {
        QueueManager.Companion var10000 = Companion;
        Player var10001 = e.getEntity();
        var10000.leaveQueue(var10001, true);
    }

    @EventHandler
    public final void onInventoryClick(InventoryClickEvent e) {
        ItemStack var2 = e.getCurrentItem();
        if (var2 != null && e.getInventory() != null && e.getView().getTitle() != null) {
            boolean var3 = Intrinsics.areEqual(e.getInventory().getHolder(), PREMIUM_HOLDER);
            boolean var4 =
                    var3 || Intrinsics.areEqual(e.getInventory().getHolder(), UNRANKED_HOLDER);
            if (var4 || Intrinsics.areEqual(e.getInventory().getHolder(), RANKED_HOLDER)) {
                e.setCancelled(true);
                if (e.getWhoClicked() instanceof Player
                        && ItemStackUtil.isValid(e.getCurrentItem())) {
                    HumanEntity var10000 = e.getWhoClicked();
                    Intrinsics.checkNotNull(
                            var10000,
                            "null cannot be cast to non-null type org.bukkit.entity.Player");
                    Player var5 = (Player) var10000;
                    if (!Intrinsics.areEqual(e.getClickedInventory(), var5.getInventory())) {
                        Boolean var6 =
                                this.plugin.getConfiguration().getBoolean("leave-queue-item");
                        if (var6
                                && var2.getType() == Material.WOOL
                                && var2.getItemMeta().hasDisplayName()
                                && e.getSlot() == e.getInventory().getSize() - 1) {
                            this.plugin.sendMessage((CommandSender) var5, "left-queue");
                            Companion.leaveQueue(var5, false);
                            StrikePractice.getInstance().practiceUtils.giveSpawnItems(var5);
                        } else {
                            if (var2.getItemMeta().hasDisplayName()
                                    && e.getSlot() == e.getInventory().getSize() - (var6 ? 2 : 1)) {
                                Boolean var14 =
                                        this.plugin
                                                .getConfiguration()
                                                .getBoolean("kit-editor-in-kit-selector");
                                if (var14) {
                                    this.plugin.getPlayerKitsHandler().openKitEditor(var5);
                                    return;
                                }
                            }
                            List var15 = BattleKit.getKits(var2);
                            Iterable var8 = var15;
                            Iterator var10 = var8.iterator();
                            Object var16;
                            while (true) {
                                if (var10.hasNext()) {
                                    Object var11 = var10.next();
                                    BattleKit var12 = (BattleKit) var11;
                                    if (var4 != var12.isElo()) {
                                        continue;
                                    }
                                    var16 = var11;
                                    break;
                                }
                                var16 = null;
                                break;
                            }
                            BattleKit var7 = (BattleKit) var16;
                            if (var7 == null) {
                                var5.sendMessage(CommonUtilKt.translateColors("&cInvalid kit!"));
                            } else {
                                if (e.getClick() == ClickType.SHIFT_LEFT
                                        || e.getClick() == ClickType.SHIFT_RIGHT) {
                                    Boolean var17 =
                                            this.plugin
                                                    .getConfiguration()
                                                    .getBoolean("preview.shift-click-preview");
                                    if (var17) {
                                        KitPreview.openPreview(var5, var7, this.plugin);
                                        return;
                                    }
                                }
                                if (this.canJoin(var5)) {
                                    this.tryJoinQueue(var5, var7, var3);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public final void tryJoinQueue(Player p, BattleKit var2, boolean var3) {
        int var4 = this.plugin.getNMSProvider().getAccess().getPing(p);
        if (var2 == null) {
            p.sendMessage(
                    ChatColor.RED.toString()
                            + "Error: invalid kit... try another kit and contact admins!");
        } else if (!DefaultPlayerStats.getStats().containsKey(p.getUniqueId())) {
            p.sendMessage(ChatColor.RED.toString() + "Please try again!");
        } else {
            DefaultPlayerStats var10000 = DefaultPlayerStats.getStats(p.getUniqueId());
            PlayerStats var5 = var10000;
            if (var2.isElo() && !var3) {
                Boolean var14 = this.plugin.getConfiguration().getBoolean("limit-rankeds");
                if (var14 && var5.getRankedsLeft() <= 0) {
                    this.plugin.sendMessage((CommandSender) p, "no-rankeds-left");
                    return;
                }
            }
            if (!var2.isElo() && !var3) {
                Boolean var15 = this.plugin.getConfiguration().getBoolean("limit-unrankeds");
                if (var15 && var5.getUnrankedsLeft() <= 0) {
                    this.plugin.sendMessage((CommandSender) p, "no-unrankeds-left");
                    return;
                }
            }
            if (var3 && var5.getPremiumMatches() <= 0) {
                this.plugin.sendMessage((CommandSender) p, "no-premium-matches-left");
            } else {
                if (var2.isElo()) {
                    Integer var10001 =
                            this.plugin.getConfiguration().getInt("max-ranked-queue-ping");
                    if (var4 > var10001.intValue()) {
                        this.plugin.sendMessage(
                                (CommandSender) p,
                                "queue-ping-limit",
                                MapsKt.mapOf(TuplesKt.to("<ping>", var4)));
                        return;
                    }
                }
                if (p.hasMetadata("StrikePracticeQueueFightsCooldown")
                        && !PermissionsManager.hasPermission(
                                (CommandSender) p, Permission.COOLDOWN_BYPASS)) {
                    Boolean var16 = this.plugin.getConfiguration().getBoolean("queue-cooldown");
                    if (var16) {
                        MetadataValue var6 =
                                this.plugin.getMetadata(
                                        (Metadatable) p, "StrikePracticeQueueFightsCooldown");
                        if ((var6 != null ? var6.value() : null) != null) {
                            int var7 =
                                    this.plugin.getConfiguration().getInt("queue-cooldown-time")
                                            * 1000;
                            if (var6.asLong() + var7 > System.currentTimeMillis()) {
                                this.plugin.sendMessage(
                                        (CommandSender) p,
                                        "queue-cooldown",
                                        MapsKt.mapOf(
                                                TuplesKt.to(
                                                        "<time>",
                                                        (var6.asLong()
                                                                        + var7
                                                                        - System
                                                                                .currentTimeMillis())
                                                                / 1000)));
                                PlayerInventory.Companion.closeInventorySafe((HumanEntity) p);
                                return;
                            }
                        }
                    }
                }
                if (var2.isElo()
                        && p.hasMetadata("StrikePracticeQueueFightsCooldown")
                        && !PermissionsManager.hasPermission(
                                (CommandSender) p, Permission.COOLDOWN_BYPASS)) {
                    Boolean var17 = this.plugin.getConfiguration().getBoolean("elo-queue-cooldown");
                    if (var17) {
                        MetadataValue var10 =
                                this.plugin.getMetadata(
                                        (Metadatable) p, "StrikePracticeQueueFightsCooldown");
                        if ((var10 != null ? var10.value() : null) != null) {
                            int var12 =
                                    this.plugin.getConfiguration().getInt("elo-queue-cooldown-time")
                                            * 1000;
                            if (var10.asLong() + var12 > System.currentTimeMillis()) {
                                this.plugin.sendMessage(
                                        (CommandSender) p,
                                        "elo-queue-cooldown",
                                        MapsKt.mapOf(
                                                TuplesKt.to(
                                                        "<time>",
                                                        (var10.asLong()
                                                                        + var12
                                                                        - System
                                                                                .currentTimeMillis())
                                                                / 1000)));
                                PlayerInventory.Companion.closeInventorySafe((HumanEntity) p);
                                return;
                            }
                        }
                    }
                }
                Companion.leaveQueue(p, false);
                if (var2.isElo()) {
                    int var11 = DefaultPlayerStats.getStats(p.getUniqueId()).getKills();
                    Integer var13 = this.plugin.getConfiguration().getInt("ranked.kills-required");
                    boolean var8 =
                            PermissionsManager.hasPermission(
                                    (CommandSender) p, Permission.QUEUE_BYPASS);
                    if (var11 < var13 && !var8) {
                        StrikePractice var18 = this.plugin;
                        CommandSender var19 = (CommandSender) p;
                        Pair[] var9 =
                                new Pair[] {
                                    TuplesKt.to("<kills>", var11),
                                    TuplesKt.to("<needed>", var13 - var11),
                                    TuplesKt.to("<required>", var13)
                                };
                        var18.sendMessage(var19, "ranked-kills-required", MapsKt.mapOf(var9));
                        return;
                    }
                    if (PermissionsManager.hasPermission((CommandSender) p, Permission.ADMIN)
                            && var11 < var13) {
                        p.sendMessage(
                                "§7[SP] Bypassing 'ranked.kills-required' with "
                                        + Permission.QUEUE_BYPASS);
                    }
                }
                this.joinQueue(p, var2, var3);
            }
        }
    }

    private final boolean canJoin(Player var1) {
        if (AbstractFight.isInFight(var1) || PvPEvent.isInEvent(var1)) {
            this.plugin.sendMessage((CommandSender) var1, "you-can-not-duel-now");
            return false;
        } else if (Party.getParty(var1) != null) {
            this.plugin.sendMessage((CommandSender) var1, "can-not-do-while-in-party");
            return false;
        } else {
            return true;
        }
    }

    private final void joinQueue(Player var1, BattleKit var2, boolean var3) {
        this.plugin.sendMessage(
                (CommandSender) var1,
                "waiting-for-duel",
                MapsKt.mapOf(TuplesKt.to("<kit>", var2.getFancyName())));
        if (var2.isElo()) {
            DuelQueueRunnable var4 = new DuelQueueRunnable(this.plugin, var1, var2, var3);
            Object var10000 =
                    unrankedQueue.computeIfAbsent(
                            var2,
                            k -> java.util.Collections.newSetFromMap(new ConcurrentHashMap<>(4)));
            Collection var5 = (Collection) var10000;
            var5.add(var4);
            PlayerInventory.Companion.closeInventorySafe((HumanEntity) var1);
            var1.setMetadata(
                    "StrikePracticeWaitingQueue",
                    (MetadataValue)
                            (new FixedMetadataValue(
                                    (Plugin) this.plugin, System.currentTimeMillis())));
            this.plugin.practiceUtils.giveSpawnItems(var1);
            Companion.updateInventories();
        } else {
            String var8 = eloQueue.get(var2);
            if (var8 != null && Bukkit.getPlayer(var8) != null) {
                eloQueue.remove(var2);
                Player var10 = Bukkit.getPlayer(var8);
                var10.removeMetadata("StrikePracticeWaitingQueue", (Plugin) this.plugin);
                this.plugin.practiceUtils.giveSpawnItems(var10);
                var1.removeMetadata("StrikePracticeWaitingQueue", (Plugin) this.plugin);
                this.plugin.practiceUtils.giveSpawnItems(var1);
                Companion.updateInventories();
                PlayerInventory.Companion.closeInventorySafe((HumanEntity) var1);
                BattleKit var11 =
                        RandomKitHelper.selectRandomKit(var2, QueueManager::isUnrankedQueueKit);
                Duel var7 = new Duel(this.plugin, var10, var1, var11);
                if (var7.canStart()) {
                    var7.setQueue(true);
                    var7.start();
                } else {
                    DefaultArena.sendNoArenasMessage(var1);
                    DefaultArena.sendNoArenasMessage(var10);
                }
            } else {
                PlayerInventory.Companion.closeInventorySafe((HumanEntity) var1);
                Map var9 = eloQueue;
                String var12 = var1.getName();
                String var6 = var12;
                var9.put(var2, var6);
                Companion.updateInventories();
                var1.setMetadata(
                        "StrikePracticeWaitingQueue",
                        (MetadataValue)
                                (new FixedMetadataValue(
                                        (Plugin) this.plugin, System.currentTimeMillis())));
                this.plugin.practiceUtils.giveSpawnItems(var1);
            }
        }
        ScoreboardUpdater.addUpdateNextTick(var1.getUniqueId());
    }

    private final void openModernMenu(Player var1, String var2) {
        if (StringsKt.equals("ranked", var2, true)) {
            new RankedMenu(var1).openAsync();
        } else {
            String var10000 = var2.toLowerCase(Locale.ROOT);
            if (StringsKt.contains(var10000, "premium", false)) {
                if (PermissionsManager.hasPermission(
                        (CommandSender) var1, Permission.PREMIUM_QUEUE)) {
                    new PremiumMenu(var1).openAsync();
                } else {
                    StringBuilder var10001 = new StringBuilder().append(this.plugin.getPrefix());
                    String var10002 =
                            this.plugin.getConfiguration().getString("premium-permission-message");
                    var1.sendMessage(
                            var10001.append(CommonUtilKt.translateColors(var10002)).toString());
                }
                return;
            }
            new UnrankedMenu(var1).openAsync();
        }
    }

    private final void openLegacyMenu(Player var1, String var2) {
        Inventory var3;
        label22:
        {
            var3 = null;
            if (StringsKt.equals(var2, "ranked", true)) {
                Boolean var10000 = this.plugin.getConfiguration().getBoolean("separate-queues");
                if (var10000) {
                    var3 = Companion.createRankedInventory();
                    break label22;
                }
            }
            String var5 = var2.toLowerCase(Locale.ROOT);
            if (StringsKt.contains(var5, "premium", false)) {
                if (PermissionsManager.hasPermission(
                        (CommandSender) var1, Permission.PREMIUM_QUEUE)) {
                    var3 = Companion.createPremiumInventory();
                } else {
                    StringBuilder var10001 = new StringBuilder().append(this.plugin.getPrefix());
                    String var10002 =
                            this.plugin.getConfiguration().getString("premium-permission-message");
                    var1.sendMessage(
                            var10001.append(CommonUtilKt.translateColors(var10002)).toString());
                }
            } else {
                var3 = Companion.createUnrankedInventory();
            }
        }
        if (var3 != null) {
            Map var4 = openInventories;
            UUID var6 = var1.getUniqueId();
            var4.put(var6, var3);
            var1.openInventory(var3);
            Companion.updateInventories();
        }
    }

    private static final Collection invokeFunction(Function1 $tmp0, Object var1) {
        return (Collection<DuelQueueRunnable>) $tmp0.invoke(var1);
    }

    private static final boolean isUnrankedQueueKit(BattleKit var0) {
        QueueManager.Companion var10000 = Companion;
        return var10000.isQueueKit(var0)
                && !var0.isElo()
                && !var0.getKitTypes().contains(BattleKitType.PREMIUM_QUEUE);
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

    public static final void leaveQueue(Player var0, boolean var1) {
        Companion.leaveQueue(var0, var1);
    }

    public static final void updateInventories() {
        Companion.updateInventories();
    }

    public static final boolean isQueueKit(BattleKit var0) {
        return Companion.isQueueKit(var0);
    }

    static {
        String var10000 =
                StrikePractice.getInstance().getConfiguration().getString("queue-inventory-title");
        Intrinsics.checkNotNullExpressionValue(
                var10000, "getInstance().configurat…(\"queue-inventory-title\")");
        unrankedTitle = CommonUtilKt.translateColors(var10000);
        var10000 =
                StrikePractice.getInstance()
                        .getConfiguration()
                        .getString("ranked-queue-inventory-title");
        Intrinsics.checkNotNullExpressionValue(
                var10000, "getInstance().configurat…d-queue-inventory-title\")");
        rankedTitle = CommonUtilKt.translateColors(var10000);
        var10000 =
                StrikePractice.getInstance()
                        .getConfiguration()
                        .getString("premium-queue-inventory-title");
        Intrinsics.checkNotNullExpressionValue(
                var10000, "getInstance().configurat…m-queue-inventory-title\")");
        premiumTitle = CommonUtilKt.translateColors(var10000);
        QueueManager.Companion var0 = Companion;
        boolean var1 = false;
        StrikePractice var2 = StrikePractice.getInstance();
        int var3 = 0;
        Boolean var6 = var2.getConfiguration().getBoolean("kit-editor-in-kit-selector");
        Intrinsics.checkNotNullExpressionValue(
                var6, "plugin.configuration.get…-editor-in-kit-selector\")");
        if (var6) {
            var3++;
        }
        Boolean var7 = var2.getConfiguration().getBoolean("leave-queue-item");
        Intrinsics.checkNotNullExpressionValue(
                var7, "plugin.configuration.get…olean(\"leave-queue-item\")");
        if (var7) {
            var3++;
        }
        loadTry = var3;
    }

    public static final class Companion {

        private Companion() {}

        public final void leaveQueue(final Player p, boolean var2) {
            boolean var3 =
                    QueueManager.eloQueue
                            .entrySet()
                            .removeIf(e -> Intrinsics.areEqual(e.getValue(), p.getName()));
            DuelQueueRunnable var4 = DuelQueueRunnable.getRanked(p);
            if (var4 != null) {
                var3 = true;
                Collection var5 = QueueManager.unrankedQueue.get(var4.getKit());
                if (var5 != null) {
                    var5.remove(var4);
                }
            }
            if (var2) {
                PlayerInventory.Companion.closeInventorySafe((HumanEntity) p);
            }
            if (var3) {
                p.removeMetadata(
                        "StrikePracticeWaitingQueue", (Plugin) StrikePractice.getInstance());
                p.removeMetadata(
                        "StrikePracticeRankedQueue", (Plugin) StrikePractice.getInstance());
                ScoreboardUpdater.addUpdateNextTick(p.getUniqueId());
                this.updateInventories();
            }
        }

        public final void updateInventories() {
            Boolean var10000 =
                    StrikePractice.getInstance()
                            .getConfiguration()
                            .getBoolean("no-async-inventories");
            if (var10000) {
                this.updateInventoriesNow();
            } else {
                Scheduler.runTaskLaterAsynchronously(() -> runAsyncUpdate(), 1L);
            }
        }

        public final boolean isQueueKit(BattleKit k) {
            return (k.getKitTypes().contains(BattleKitType.ANY)
                            || k.getKitTypes().contains(BattleKitType.QUEUE)
                            || k.getKitTypes().contains(BattleKitType.PREMIUM_QUEUE))
                    && k.getIcon() != null;
        }

        private final void updateInventoriesNow() {
            StrikePractice var1 = StrikePractice.getInstance();
            String var10000 = var1.getConfiguration().getString("in-queue");
            String var2 = CommonUtilKt.translateColors(var10000);
            var10000 = var1.getConfiguration().getString("in-match");
            String var3 = CommonUtilKt.translateColors(var10000);
            Boolean var4 = var1.getConfiguration().getBoolean("change-icon-amount");
            Boolean var5 = var1.getConfiguration().getBoolean("separate-queues");
            List var135 = var1.kits;
            Iterable var7 = var135;
            Iterable var9 = var7;
            ArrayList var10 = new ArrayList();
            int var11 = 0;
            for (Object var13 : var9) {
                BattleKit var14 = (BattleKit) var13;
                QueueManager.Companion var136 = QueueManager.Companion;
                if (var136.isQueueKit(var14)) {
                    var10.add(var13);
                }
            }
            Set var6 = CollectionsKt.toSet(var10);
            Map var35 = new HashMap(var6.size());
            Map var36 = new HashMap(var6.size());
            Collection var137 = Bukkit.getOnlinePlayers();
            var9 = var137;
            for (Object var43 : var9) {
                Player var46 = (Player) var43;
                Fight var52 = AbstractFight.getCurrentFight(var46);
                if (var52 instanceof Duel && ((Duel) var52).isQueue()) {
                    BattleKit var16 = ((Duel) var52).getKit();
                    if (((Duel) var52).isPremiumQueue()) {
                        Map var17 = var36;
                        BattleKit var18 = var16;
                        Integer var138 = (Integer) var36.get(var16);
                        Integer var19 = (var138 != null ? var138 : 0) + 1;
                        var17.put(var18, var19);
                    } else {
                        Map var57 = var35;
                        BattleKit var60 = var16;
                        Integer var139 = (Integer) var35.get(var16);
                        Integer var62 = (var139 != null ? var139 : 0) + 1;
                        var57.put(var60, var62);
                    }
                }
            }
            int var38 = 0;
            int var40 = 0;
            var11 = 0;
            Iterable var44 = var6;
            boolean var47 = false;
            for (Object var53 : var44) {
                BattleKit var55 = (BattleKit) var53;
                try {
                    ItemStack var140 = var55.getIcon().clone();
                    ItemStack var61 = var140;
                    ItemMeta var63 = var61.getItemMeta();
                    List var20 = new ArrayList(4);
                    int var141;
                    if (var55.isElo()) {
                        QueueManager.Companion var142 = QueueManager.Companion;
                        var141 = var142.getQueuedCount(var55, false);
                    } else {
                        String var21 = QueueManager.eloQueue.get(var55);
                        var141 = var21 != null && Bukkit.getPlayer(var21) != null ? 1 : 0;
                    }
                    int var22 = var141;
                    if (var4) {
                        var61.setAmount(var22 + 1);
                    }
                    CharSequence var23 = var2;
                    Regex var24 = new Regex("\\\\n");
                    int var25 = 0;
                    Collection var66 = var24.split(var23, var25);
                    Collection var82 = var66;
                    String[] var64 = (String[]) var82.toArray(new String[0]);
                    int var67 = 0;
                    for (int var73 = var64.length; var67 < var73; var67++) {
                        String var83 = var64[var67];
                        CharSequence var26 = var83;
                        Regex var27 = new Regex(".split");
                        int var28 = 0;
                        Collection var92 = var27.split(var26, var28);
                        Collection var110 = var92;
                        String[] var29 = (String[]) var110.toArray(new String[0]);
                        int var93 = 0;
                        for (int var101 = var29.length; var93 < var101; var93++) {
                            String var111 = var29[var93];
                            String var10001 =
                                    StringsKt.replace(
                                            var111, "<players>", String.valueOf(var22), false);
                            String var10003 = var55.getFancyName();
                            var20.add(StringsKt.replace(var10001, "<kit>", var10003, false));
                        }
                    }
                    int var65 = ((Number) var35.getOrDefault(var55, 0)).intValue();
                    CharSequence var74 = var3;
                    Regex var84 = new Regex("\\\\n");
                    int var120 = 0;
                    Collection var75 = var84.split(var74, var120);
                    boolean var85 = false;
                    Collection var121 = var75;
                    String[] var68 = (String[]) var121.toArray(new String[0]);
                    int var76 = 0;
                    for (int var86 = var68.length; var76 < var86; var76++) {
                        String var122 = var68[var76];
                        CharSequence var102 = var122;
                        Regex var112 = new Regex(".split");
                        int var30 = 0;
                        Collection var103 = var112.split(var102, var30);
                        Collection var128 = var103;
                        String[] var94 = (String[]) var128.toArray(new String[0]);
                        int var104 = 0;
                        for (int var114 = var94.length; var104 < var114; var104++) {
                            String var129 = var94[var104];
                            String var144 =
                                    StringsKt.replace(
                                            var129, "<players>", String.valueOf(var65), false);
                            String var146 = var55.getFancyName();
                            var144 = StringsKt.replace(var144, "<kit>", var146, false);
                            var146 = var55.getName();
                            var20.add(StringsKt.replace(var144, "<raw_kit>", var146, false));
                        }
                    }
                    Iterable var69 = var20;
                    ItemMeta var31 = var63;
                    Iterable var87 = var69;
                    ArrayList var123 =
                            new ArrayList(CollectionsKt.collectionSizeOrDefault(var69, 10));
                    boolean var95 = false;
                    for (Object var115 : var87) {
                        String var130 = (String) var115;
                        ArrayList var32 = var123;
                        var32.add(var1.getPlaceholders().doCommonPlaceholders(null, var130, ""));
                    }
                    List var70 = var123;
                    var31 = var31;
                    Iterable var88 = var70;
                    ArrayList var124 = new ArrayList();
                    var95 = false;
                    for (Object var116 : var88) {
                        String var131 = (String) var116;
                        if (!StringsKt.contains(var131, "[display=false]", false)) {
                            var124.add(var116);
                        }
                    }
                    var31.setLore(var124);
                    var61.setItemMeta(var63);
                    Set var71 = var55.getKitTypes();
                    if (var55.isElo() && var71.contains(BattleKitType.PREMIUM_QUEUE)) {
                        var61.setAmount(QueueManager.Companion.getQueuedCount(var55, true) + 1);
                        Map var79 = QueueManager.openInventories;
                        var85 = false;
                        for (Entry var97 : (Iterable<Entry>) (var79.entrySet())) {
                            Entry var107 = var97;
                            if (Intrinsics.areEqual(
                                    ((Inventory) var107.getValue()).getHolder(),
                                    QueueManager.PREMIUM_HOLDER)) {
                                ((Inventory) var107.getValue())
                                        .setItem(
                                                var40,
                                                createQueueItem(
                                                        var61,
                                                        var20,
                                                        var1,
                                                        (UUID) var107.getKey()));
                            }
                        }
                        var40++;
                    }
                    if (var71.contains(BattleKitType.QUEUE) || var71.contains(BattleKitType.ANY)) {
                        if (var5 && var55.isElo()) {
                            Map var81 = QueueManager.openInventories;
                            var85 = false;
                            for (Entry var99 : (Iterable<Entry>) (var81.entrySet())) {
                                Entry var109 = var99;
                                if (Intrinsics.areEqual(
                                        ((Inventory) var109.getValue()).getHolder(),
                                        QueueManager.UNRANKED_HOLDER)) {
                                    ((Inventory) var109.getValue())
                                            .setItem(
                                                    var38,
                                                    createQueueItem(
                                                            var61,
                                                            var20,
                                                            var1,
                                                            (UUID) var109.getKey()));
                                }
                            }
                            var38++;
                        } else {
                            Map var80 = QueueManager.openInventories;
                            var85 = false;
                            for (Entry var98 : (Iterable<Entry>) (var80.entrySet())) {
                                Entry var108 = var98;
                                if (Intrinsics.areEqual(
                                        ((Inventory) var108.getValue()).getHolder(),
                                        QueueManager.RANKED_HOLDER)) {
                                    ((Inventory) var108.getValue())
                                            .setItem(
                                                    var11,
                                                    createQueueItem(
                                                            var61,
                                                            var20,
                                                            var1,
                                                            (UUID) var108.getKey()));
                                }
                            }
                            var11++;
                        }
                    }
                } catch (Exception var34) {
                    Bukkit.getLogger()
                            .warning("Error processing queue update for kit " + var55.getName());
                    var34.printStackTrace();
                }
            }
            Map var45 = QueueManager.openInventories;
            var47 = false;
            for (Entry var54 : (Iterable<Entry>) (var45.entrySet())) {
                Entry var56 = var54;
                Player var143 = Bukkit.getPlayer((UUID) var56.getKey());
                if (var143 != null) {
                    var143.updateInventory();
                }
            }
        }

        private final int getQueuedCount(BattleKit var1, boolean var2) {
            Collection var10000 = QueueManager.unrankedQueue.get(var1);
            int var10;
            if (var10000 != null) {
                Collection var3 = var10000;
                if (var3 instanceof Collection && ((Collection) var3).isEmpty()) {
                    var10 = 0;
                } else {
                    int var5 = 0;
                    for (Object var7 : var3) {
                        DuelQueueRunnable var8 = (DuelQueueRunnable) var7;
                        if (var8.isPremium() == var2) {
                            if (++var5 < 0) {
                                CollectionsKt.throwCountOverflow();
                            }
                        }
                    }
                    var10 = var5;
                }
            } else {
                var10 = 0;
            }
            return var10;
        }

        private final Inventory createUnrankedInventory() {
            StrikePractice var1 = StrikePractice.getInstance();
            return this.buildQueueInventory(
                    QueueManager.unrankedTitle,
                    var1.practiceUtils.getKitSelectorSize(
                            false,
                            !var1.getConfiguration().getBoolean("separate-queues"),
                            BattleKitType.QUEUE,
                            QueueManager.loadTry),
                    QueueManager.RANKED_HOLDER);
        }

        private final Inventory createRankedInventory() {
            return this.buildQueueInventory(
                    QueueManager.rankedTitle,
                    StrikePractice.getInstance()
                            .practiceUtils
                            .getKitSelectorSize(
                                    false, true, true, BattleKitType.QUEUE, QueueManager.loadTry),
                    QueueManager.UNRANKED_HOLDER);
        }

        private final Inventory createPremiumInventory() {
            return this.buildQueueInventory(
                    QueueManager.premiumTitle,
                    StrikePractice.getInstance()
                            .practiceUtils
                            .getKitSelectorSize(
                                    false,
                                    true,
                                    true,
                                    BattleKitType.PREMIUM_QUEUE,
                                    QueueManager.loadTry),
                    QueueManager.PREMIUM_HOLDER);
        }

        private final Inventory buildQueueInventory(String var1, int var2, InventoryHolder var3) {
            StrikePractice var4 = StrikePractice.getInstance();
            int var5 = 0;
            ItemStack var6 = null;
            Boolean var10000 = var4.getConfiguration().getBoolean("kit-editor-in-kit-selector");
            if (var10000) {
                var5++;
                var6 =
                        new ItemStack(
                                Material.getMaterial(
                                        var4.getConfiguration()
                                                .getString("kit-selector-editor-material")));
                ItemMeta var7 = var6.getItemMeta();
                String var10001 = var4.getConfiguration().getString("kit-selector-editor-name");
                var7.setDisplayName(CommonUtilKt.translateColors(var10001));
                var6.setItemMeta(var7);
            }
            ItemStack var10 = null;
            var10000 = var4.getConfiguration().getBoolean("leave-queue-item");
            if (var10000) {
                var5++;
                var10 = new ItemStack(Material.WOOL);
                var10.setDurability((short) 14);
                ItemMeta var8 = var10.getItemMeta();
                String var13 = var4.getConfiguration().getString("quit-item-name");
                var8.setDisplayName(CommonUtilKt.translateColors(var13));
                var10.setItemMeta(var8);
            }
            Inventory var11 = Bukkit.createInventory(var3, var2, var1);
            if (var6 != null) {
                if (var10 == null) {
                    var11.setItem(var11.getSize() - 1, var6);
                } else {
                    var11.setItem(var11.getSize() - 2, var6);
                }
            }
            if (var10 != null) {
                var11.setItem(var11.getSize() - 1, var10);
            }
            this.updateInventories();
            return var11;
        }

        private static final boolean testPredicate(Function1 $tmp0, Object var1) {
            return (Boolean) $tmp0.invoke(var1);
        }

        private static final void runAsyncUpdate() {
            QueueManager.Companion.updateInventoriesNow();
        }

        private static final ItemStack createQueueItem(
                ItemStack var0, List<String> var1, StrikePractice var2, UUID var3) {
            ItemStack var4 = var0.clone();
            ItemStack var5 = var4;
            Player var7 = Bukkit.getPlayer(var3);
            if (var7 != null) {
                ItemMeta var8 = var5.getItemMeta();
                ItemMeta var9 = var8;
                ItemStack var10 = var5;
                Iterable var12 = var1;
                ItemMeta var13 = var9;
                boolean var14 = false;
                Iterable var15 = var12;
                ArrayList var16 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var12, 10));
                boolean var17 = false;
                for (Object var19 : var15) {
                    String var20 = (String) var19;
                    ArrayList var21 = var16;
                    var21.add(var2.getPlaceholders().replacePlaceholders(var7, var20, "", false));
                }
                var12 = var16;
                var13 = var13;
                var14 = false;
                var15 = var12;
                var16 = new ArrayList();
                var17 = false;
                for (Object var30 : var15) {
                    String var31 = (String) var30;
                    if (!StringsKt.contains(var31, "[display=false]", false)) {
                        var16.add(var30);
                    }
                }
                var13.setLore(var16);
                var10.setItemMeta(var8);
            }
            return var4;
        }
    }
}
