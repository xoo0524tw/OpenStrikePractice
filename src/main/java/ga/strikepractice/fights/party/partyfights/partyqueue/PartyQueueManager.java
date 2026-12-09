package ga.strikepractice.fights.party.partyfights.partyqueue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.events.PartyDisbandEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.menu.impl.party.Party2v2Menu;
import ga.strikepractice.menu.impl.party.Party2v2RankedMenu;
import ga.strikepractice.party.Party;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.scoreboard.ScoreboardUpdater;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.CommandCompleter;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@CommandCompleter(firstArgument = "leave")
public class PartyQueueManager implements CommandExecutor, Listener {

    public static final String WAITING_2V2_QUEUE_META = "StrikePracticeWaiting2v2Queue";

    public static final Map<BattleKit, Party> unrankedQueue = new ConcurrentHashMap<>();

    public static final Map<BattleKit, Collection<PartyQueueRunnable>> rankedQueue =
            new ConcurrentHashMap<>();

    private static Inventory unrankedInventory;

    private static Inventory rankedInventory;

    private static int extraSlots;

    private static String rankedTitle;

    private static String unrankedTitle;

    private final StrikePractice plugin;

    public PartyQueueManager(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            Party var6 = Party.getParty(var5);
            if (var6 == null || !var6.getOwner().equals(var5.getName())) {
                this.plugin.sendMessage(var5, "not-own-party");
                return true;
            }
            if (var4.length > 0 && var4[0].equalsIgnoreCase("leave")) {
                for (Player var8 : var6.getPlayers()) {
                    this.plugin.sendMessage(var8, "left-queue");
                    leaveQueue(var8, false);
                    if (!AbstractFight.isInFight(var8)) {
                        StrikePractice.getInstance().practiceUtils.giveSpawnItems(var8);
                    }
                }
                return true;
            }
            String var7 = var4.length > 0 ? var4[0] : "";
            if (this.plugin.getConfiguration().getBoolean("modern-kit-guis")) {
                this.openModernMenu(var5, var7);
            } else {
                this.openQueueOrJoin(var5, var7);
            }
        }
        return true;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        leaveQueue(var1.getPlayer(), true);
        var1.getPlayer().removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPartyDisband(PartyDisbandEvent var1) {
        for (Player var3 : var1.getParty().getPlayers()) {
            leaveQueue(var3, true);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent var1) {
        leaveQueue(var1.getEntity(), true);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent var1) {
        ItemStack var2 = var1.getCurrentItem();
        if (var2 != null && var1.getInventory() != null) {
            boolean var3 = var1.getView().getTitle().equals(rankedTitle);
            if (var3 || var1.getView().getTitle().equals(unrankedTitle)) {
                var1.setCancelled(true);
                if (var1.getWhoClicked() instanceof Player
                        && ItemStackUtil.isValid(var1.getCurrentItem())
                        && var1.getClickedInventory() != null) {
                    var1.getWhoClicked().closeInventory();
                    Player var4 = (Player) var1.getWhoClicked();
                    if (!var1.getClickedInventory().equals(var4.getInventory())) {
                        Party var5 = Party.getParty(var4);
                        if (var5 == null || !var5.getOwner().equals(var4.getName())) {
                            this.plugin.sendMessage(var4, "not-own-party");
                        } else if (var5.getMembersNames().size() != 2) {
                            this.plugin.sendMessage(
                                    var4,
                                    "party-size",
                                    MapUtil.mapOf("<number>", Integer.toString(2)));
                        } else {
                            List var6 = BattleKit.getKits(var2);
                            BattleKit var7 = null;
                            for (BattleKit var9 : (Iterable<BattleKit>) (var6)) {
                                if (var3 && var9.isElo() || !var3 && !var9.isElo()) {
                                    var7 = var9;
                                    break;
                                }
                            }
                            if (var7 == null && !var6.isEmpty()) {
                                var7 = (BattleKit) var6.get(0);
                            }
                            if ((var1.getClick() == ClickType.SHIFT_LEFT
                                            || var1.getClick() == ClickType.SHIFT_RIGHT)
                                    && var7 != null
                                    && this.plugin
                                            .getConfiguration()
                                            .getBoolean("preview.shift-click-preview")) {
                                KitPreview.openPreview(var4, var7, this.plugin);
                            } else if (this.canJoin(var4)) {
                                boolean var10 =
                                        this.plugin
                                                .getConfiguration()
                                                .getBoolean("leave-queue-item");
                                if (var10
                                        && var2.getType().equals(Material.WOOL)
                                        && var2.getItemMeta().hasDisplayName()
                                        && var1.getSlot() == var1.getInventory().getSize() - 1) {
                                    this.plugin.sendMessage(var4, "left-queue");
                                    leaveQueue(var4, false);
                                    StrikePractice.getInstance().practiceUtils.giveSpawnItems(var4);
                                } else if (var2.getItemMeta().hasDisplayName()
                                        && var1.getSlot()
                                                == var1.getInventory().getSize() - (var10 ? 2 : 1)
                                        && this.plugin
                                                .getConfiguration()
                                                .getBoolean("kit-editor-in-kit-selector")) {
                                    this.plugin.getPlayerKitsHandler().openKitEditor(var4);
                                } else {
                                    this.joinQueue(var4, var7);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public void joinQueue(Player var1, BattleKit var2) {
        int var3 = this.plugin.getNMSProvider().getAccess().getPing(var1);
        if (var2 == null) {
            var1.sendMessage(
                    ChatColor.RED + "Error: invalid kit... try another kit and contact admins!");
        } else if (!DefaultPlayerStats.getStats().containsKey(var1.getUniqueId())) {
            var1.sendMessage(ChatColor.RED + "Please try again!");
        } else {
            DefaultPlayerStats var4 = DefaultPlayerStats.getStats(var1.getUniqueId());
            if (var2.isElo()
                    && this.plugin.getConfiguration().getBoolean("limit-rankeds")
                    && var4.getRankedsLeft() <= 0) {
                this.plugin.sendMessage(var1, "no-rankeds-left");
            } else if (!var2.isElo()
                    && this.plugin.getConfiguration().getBoolean("limit-unrankeds")
                    && var4.getUnrankedsLeft() <= 0) {
                this.plugin.sendMessage(var1, "no-unrankeds-left");
            } else if (var2.isElo()
                    && var3 > this.plugin.getConfiguration().getInt("max-ranked-queue-ping")) {
                this.plugin.sendMessage(
                        var1, "queue-ping-limit", MapUtil.mapOf("<ping>", Integer.toString(var3)));
            } else {
                if (var2.isElo()) {
                    int var5 = DefaultPlayerStats.getStats(var1.getUniqueId()).getKills();
                    int var6 = this.plugin.getConfiguration().getInt("ranked.kills-required");
                    if (var5 < var6) {
                        this.plugin.sendMessage(
                                var1,
                                "ranked-kills-required",
                                MapUtil.mapOf(
                                        "<kills>",
                                        var5,
                                        "<needed>",
                                        var6 - var5,
                                        "<required>",
                                        var6));
                        return;
                    }
                }
                Party var7 = Party.getParty(var1);
                if (var7 == null || !var7.getOwner().equals(var1.getName())) {
                    this.plugin.sendMessage(var1, "not-own-party");
                } else if (var7.getMembersNames().size() != 2) {
                    this.plugin.sendMessage(var1, "party-size", MapUtil.mapOf("<number>", 2));
                } else {
                    this.enqueueParty(var7, var2);
                }
            }
        }
    }

    private boolean canJoin(Player var1) {
        if (!AbstractFight.isInFight(var1) && !PvPEvent.isInEvent(var1)) {
            return true;
        }
        this.plugin.sendMessage(var1, "you-can-not-duel-now");
        return false;
    }

    private void enqueueParty(Party var1, BattleKit var2) {
        leaveQueue(var1.getOwnerPlayer(), false);
        if (var2.isElo()) {
            PartyQueueRunnable var3 = new PartyQueueRunnable(this.plugin, var1, var2);
            Collection var4;
            if (rankedQueue.containsKey(var2)) {
                var4 = rankedQueue.get(var2);
            } else {
                var4 = Collections.newSetFromMap(new ConcurrentHashMap());
            }
            var4.add(var3);
            rankedQueue.put(var2, var4);
            for (Player var6 : var1.getPlayers()) {
                this.plugin.sendMessage(
                        var6, "waiting-for-duel", MapUtil.mapOf("<kit>", var2.getFancyName()));
                var6.closeInventory();
                var6.setMetadata(
                        "StrikePracticeWaiting2v2Queue",
                        new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                this.plugin.practiceUtils.giveSpawnItems(var6);
            }
            updateInventories();
        } else if (unrankedQueue.containsKey(var2) && unrankedQueue.get(var2) != null) {
            Party var9 = unrankedQueue.get(var2);
            unrankedQueue.remove(var2);
            if (var9.isInFight()) {
                unrankedQueue.put(var2, var1);
                for (Player var17 : var1.getPlayers()) {
                    this.plugin.sendMessage(
                            var17, "waiting-for-duel", MapUtil.mapOf("<kit>", var2.getFancyName()));
                    var17.setMetadata(
                            "StrikePracticeWaiting2v2Queue",
                            new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                    this.plugin.practiceUtils.giveSpawnItems(var17);
                    var17.closeInventory();
                }
                updateInventories();
            } else {
                for (Player var18 : var9.getPlayers()) {
                    var18.removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
                    this.plugin.practiceUtils.giveSpawnItems(var18);
                }
                for (Player var19 : var1.getPlayers()) {
                    this.plugin.sendMessage(
                            var19, "waiting-for-duel", MapUtil.mapOf("<kit>", var2.getFancyName()));
                    var19.removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
                    this.plugin.practiceUtils.giveSpawnItems(var19);
                    var19.closeInventory();
                }
                updateInventories();
                BattleKit var15 =
                        RandomKitHelper.selectRandomKit(
                                var2, false, BattleKitType.PARTY_QUEUE, BattleKitType.ANY);
                PartyVsParty var20 = new PartyVsParty(this.plugin, var9, var1, var15);
                if (var20.canStart()) {
                    var20.setQueue(true);
                    var20.start();
                } else {
                    for (Player var7 : var9.getPlayers()) {
                        DefaultArena.sendNoArenasMessage(var7);
                    }
                    for (Player var23 : var1.getPlayers()) {
                        DefaultArena.sendNoArenasMessage(var23);
                    }
                }
            }
        } else {
            unrankedQueue.put(var2, var1);
            for (Player var11 : var1.getPlayers()) {
                this.plugin.sendMessage(
                        var11, "waiting-for-duel", MapUtil.mapOf("<kit>", var2.getFancyName()));
                var11.setMetadata(
                        "StrikePracticeWaiting2v2Queue",
                        new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                this.plugin.practiceUtils.giveSpawnItems(var11);
                var11.closeInventory();
            }
            updateInventories();
        }
        for (Player var16 : var1.getPlayers()) {
            ScoreboardUpdater.addUpdateNextTick(var16.getUniqueId());
        }
    }

    public static void leaveQueue(Player var0, boolean var1) {
        Party var2 = Party.getParty(var0);
        if (var2 != null && !var2.isInFight()) {
            boolean var3 = unrankedQueue.entrySet().removeIf(var1x -> var1x.getValue() == var2);
            PartyQueueRunnable var4 = PartyQueueRunnable.getRanked(var0);
            if (var4 != null) {
                var3 = true;
                for (BattleKit var6 : StrikePractice.getInstance().kits) {
                    if (rankedQueue.containsKey(var6)) {
                        Collection var7 = rankedQueue.get(var6);
                        var7.remove(var4);
                    }
                }
            }
            if (var1) {
                var0.closeInventory();
            }
            var0.removeMetadata("StrikePracticeWaiting2v2Queue", StrikePractice.getInstance());
            var0.removeMetadata("StrikePractice2v2RankedQueue", StrikePractice.getInstance());
            if (var3) {
                for (Player var9 : var2.getPlayers()) {
                    StrikePractice.getInstance().practiceUtils.giveSpawnItems(var9);
                }
                ScoreboardUpdater.addUpdateNextTick(var0.getUniqueId());
                updateInventories();
            }
        }
    }

    public static boolean isInQueue(Party var0) {
        if (var0.getMembersNames().size() != 2) {
            Player var1 = var0.getOwnerPlayer();
            if (var1 != null && var1.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                leaveQueue(var1, true);
                return true;
            }
        }
        return false;
    }

    public static void updateInventories() {
        StrikePractice var0 = StrikePractice.getInstance();
        String var1 = CommonUtil.translateColors(var0.getConfiguration().getString("in-queue"));
        String var2 = CommonUtil.translateColors(var0.getConfiguration().getString("in-match"));
        boolean var3 = var0.getConfiguration().getBoolean("change-icon-amount");
        boolean var4 = var0.getConfiguration().getBoolean("separate-queues");
        ArrayList var5 = new ArrayList();
        for (BattleKit var7 : var0.kits) {
            if ((var7.getKitTypes().contains(BattleKitType.ANY)
                            || var7.getKitTypes().contains(BattleKitType.PARTY_QUEUE))
                    && var7.getIcon() != null
                    && !var5.contains(var7)) {
                var5.add(var7);
            }
        }
        HashMap var28 = new HashMap();
        for (Player var8 : Bukkit.getOnlinePlayers()) {
            Fight var9 = AbstractFight.getCurrentFight(var8);
            if (var9 instanceof PartyVsParty && ((PartyVsParty) var9).isQueue()) {
                BattleKit var10 = var9.getKit();
                if (var10 != null) {
                    int var11 = 1;
                    if (var28.containsKey(var10)) {
                        var11 += ((Number) var28.get(var10)).intValue();
                    }
                    var28.put(var10, var11);
                }
            }
        }
        int var30 = 0;
        int var31 = 0;
        for (int var32 = 0; var32 < var5.size(); var32++) {
            try {
                BattleKit var33 = (BattleKit) var5.get(var32);
                if (var33.getIcon() == null) {
                    Bukkit.getLogger()
                            .warning(var33.getName() + " kit does not have a valid icon.");
                }
                ItemStack var34 = var33.getIcon().clone();
                ItemMeta var12 = var34.getItemMeta();
                if (var12 == null) {
                    Bukkit.getLogger()
                            .warning(var33.getName() + " kit does not have a valid icon (meta).");
                }
                ArrayList<String> var13 = new ArrayList<>(6);
                int var14 =
                        var33.isElo()
                                ? countRankedParties(var33, false)
                                : (unrankedQueue.get(var33) != null ? 1 : 0);
                if (var3) {
                    var34.setAmount(var14 + 1);
                }
                int var15 = 0;
                if (var33.isElo()) {
                    var15 = rankedQueue.containsKey(var33) ? rankedQueue.get(var33).size() : 0;
                } else if (unrankedQueue.containsKey(var33) && unrankedQueue.get(var33) != null) {
                    var15 = 1;
                }
                for (String var19 : var1.split("\\\\n")) {
                    for (String var23 : var19.split(".split")) {
                        var13.add(var23.replace("<players>", Integer.toString(var15)));
                    }
                }
                var15 = ((Number) var28.getOrDefault(var33, 0)).intValue();
                for (String var39 : var2.split("\\\\n")) {
                    for (String var43 : var39.split(".split")) {
                        if (!var43.contains("<wins_") && !var43.contains("<losses_")) {
                            var13.add(var43.replace("<players>", Integer.toString(var15)));
                        }
                    }
                }
                var13.replaceAll(
                        var1x -> var0.getPlaceholders().doCommonPlaceholders(null, var1x, ""));
                var12.setLore(
                        var13.stream()
                                .filter(var0x -> !var0x.contains("[display=false]"))
                                .collect(Collectors.toList()));
                var34.setItemMeta(var12);
                if (var33.getKitTypes().contains(BattleKitType.PARTY_QUEUE)
                        || var33.getKitTypes().contains(BattleKitType.ANY)) {
                    if (var4) {
                        if (var33.isElo()) {
                            try {
                                unrankedInventory.setItem(var30, var34.clone());
                            } catch (Exception var26) {
                                updateInventoriesLater(var0);
                                return;
                            }
                            var30++;
                        } else {
                            try {
                                rankedInventory.setItem(var31, var34);
                            } catch (Exception var25) {
                                updateInventoriesLater(var0);
                                return;
                            }
                            var31++;
                        }
                    } else {
                        try {
                            rankedInventory.setItem(var32, var34);
                        } catch (Exception var24) {
                            updateInventoriesLater(var0);
                            return;
                        }
                    }
                }
            } catch (Exception var27) {
                Bukkit.getLogger()
                        .warning(
                                "Party queue loading failed, kit: "
                                        + ((BattleKit) var5.get(var32)).getName());
                var27.printStackTrace();
            }
        }
    }

    private static int countRankedParties(BattleKit var0, boolean var1) {
        int var2 = 0;
        if (rankedQueue.containsKey(var0)) {
            Collection var3 = rankedQueue.get(var0);
            var2 = var3.size();
        }
        return var2;
    }

    public void openModernMenu(Player var1, String var2) {
        BattleKit var3 = StrikePractice.getAPI().getKit(var2);
        if (var3 != null) {
            if (var3.getKitTypes().contains(BattleKitType.PARTY_QUEUE)
                    || var3.getKitTypes().contains(BattleKitType.ANY)) {
                if (!this.canJoin(var1)) {
                    return;
                }
                this.joinQueue(var1, var3);
                return;
            }
            SPDebugger.debug(
                    var3.getName()
                            + " does not have PARTY_QUEUE type, cannot queue with /2v2 <kit>");
        } else {
            SPDebugger.debug("/2v2 " + var2 + ": no such kit " + var2);
        }
        if ("ranked".equalsIgnoreCase(var2)) {
            new Party2v2RankedMenu(var1).openAsync();
        } else {
            new Party2v2Menu(var1).openAsync();
        }
    }

    public void openQueueOrJoin(Player var1, String var2) {
        updateInventories();
        BattleKit var3 = StrikePractice.getAPI().getKit(var2);
        if (var3 != null) {
            if (var3.getKitTypes().contains(BattleKitType.PARTY_QUEUE)
                    || var3.getKitTypes().contains(BattleKitType.ANY)) {
                if (!this.canJoin(var1)) {
                    return;
                }
                this.joinQueue(var1, var3);
                return;
            }
            SPDebugger.debug(
                    var3.getName()
                            + " does not have PARTY_QUEUE type, cannot queue with /2v2 <kit>");
        } else {
            SPDebugger.debug("/2v2 " + var2 + ": no such kit " + var2);
        }
        if (var2.equalsIgnoreCase("ranked")
                && this.plugin.getConfiguration().getBoolean("separate-queues")) {
            var1.openInventory(unrankedInventory);
        } else {
            var1.openInventory(rankedInventory);
        }
    }

    public static void updateInventoriesLater(StrikePractice var0) {
        if (extraSlots <= 50) {
            extraSlots++;
            if (rankedInventory != null) {
                for (HumanEntity var2 : rankedInventory.getViewers()) {
                    var2.closeInventory();
                }
                rankedInventory.clear();
            }
            if (unrankedInventory != null) {
                for (HumanEntity var8 : unrankedInventory.getViewers()) {
                    var8.closeInventory();
                }
                unrankedInventory.clear();
            }
            boolean var7 = var0.getConfiguration().getBoolean("separate-queues");
            int var9 = 0;
            ItemStack var3 = null;
            if (var0.getConfiguration().getBoolean("kit-editor-in-kit-selector")) {
                var9++;
                var3 =
                        new ItemStack(
                                Material.getMaterial(
                                        var0.getConfiguration()
                                                .getString("kit-selector-editor-material")));
                ItemMeta var4 = var3.getItemMeta();
                var4.setDisplayName(
                        CommonUtil.translateColors(
                                var0.getConfiguration().getString("kit-selector-editor-name")));
                var3.setItemMeta(var4);
            }
            ItemStack var10 = null;
            if (var0.getConfiguration().getBoolean("leave-queue-item")) {
                var9++;
                var10 = new ItemStack(Material.WOOL);
                var10.setDurability((short) 14);
                ItemMeta var5 = var10.getItemMeta();
                var5.setDisplayName(
                        CommonUtil.translateColors(
                                var0.getConfiguration().getString("quit-item-name")));
                var10.setItemMeta(var5);
            }
            unrankedTitle =
                    CommonUtil.translateColors(
                            var0.getConfiguration().getString("2v2-queue-inventory-title"));
            rankedInventory =
                    Bukkit.createInventory(
                            null,
                            var0.practiceUtils.getKitSelectorSize(
                                    false, !var7, BattleKitType.PARTY_QUEUE, var9),
                            unrankedTitle);
            if (var10 != null) {
                rankedInventory.setItem(rankedInventory.getSize() - 1, var10);
            }
            if (var3 != null) {
                if (var10 == null) {
                    rankedInventory.setItem(rankedInventory.getSize() - 1, var3);
                } else {
                    rankedInventory.setItem(rankedInventory.getSize() - 2, var3);
                }
            }
            if (var7) {
                rankedTitle =
                        CommonUtil.translateColors(
                                var0.getConfiguration()
                                        .getString("2v2-ranked-queue-inventory-title"));
                unrankedInventory =
                        Bukkit.createInventory(
                                null,
                                var0.practiceUtils.getKitSelectorSize(
                                        false, true, true, BattleKitType.PARTY_QUEUE, var9),
                                rankedTitle);
                if (var3 != null) {
                    if (var10 == null) {
                        unrankedInventory.setItem(unrankedInventory.getSize() - 1, var3);
                    } else {
                        unrankedInventory.setItem(unrankedInventory.getSize() - 2, var3);
                    }
                }
                if (var10 != null) {
                    unrankedInventory.setItem(unrankedInventory.getSize() - 1, var10);
                }
            }
            updateInventories();
        }
    }
}
