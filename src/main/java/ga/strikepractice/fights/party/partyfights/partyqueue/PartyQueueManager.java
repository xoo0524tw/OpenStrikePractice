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

    public static final Map<BattleKit, Collection<PartyQueueRunnable>> rankedQueue = new ConcurrentHashMap<>();

    private static Inventory unrankedInventory;
    private static Inventory rankedInventory;
    private static int extraSlots;
    private static String rankedTitle;
    private static String unrankedTitle;
    private final StrikePractice plugin;

    public PartyQueueManager(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            Party party = Party.getParty(player);
            if (party == null || !party.getOwner().equals(player.getName())) {
                this.plugin.sendMessage(player, "not-own-party");
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("leave")) {
                for (Player currentPlayer : party.getPlayers()) {
                    this.plugin.sendMessage(currentPlayer, "left-queue");
                    leaveQueue(currentPlayer, false);
                    if (!AbstractFight.isInFight(currentPlayer)) {
                        StrikePractice.getInstance().practiceUtils.giveSpawnItems(currentPlayer);
                    }
                }
                return true;
            }
            String subcommand = args.length > 0 ? args[0] : "";
            if (this.plugin.getConfiguration().getBoolean("modern-kit-guis")) {
                this.openModernMenu(player, subcommand);
            } else {
                this.openQueueOrJoin(player, subcommand);
            }
        }
        return true;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        leaveQueue(event.getPlayer(), true);
        event.getPlayer().removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPartyDisband(PartyDisbandEvent event) {
        for (Player player : event.getParty().getPlayers()) {
            leaveQueue(player, true);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        leaveQueue(event.getEntity(), true);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        ItemStack clickedItem = event.getCurrentItem();
        if (!(clickedItem != null && event.getInventory() != null)) {
            return;
        }

        boolean rankedMenu = event.getView().getTitle().equals(rankedTitle);
        if (!(rankedMenu || event.getView().getTitle().equals(unrankedTitle))) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player && ItemStackUtil.isValid(event.getCurrentItem())
                && event.getClickedInventory() != null)) {
            return;
        }

        event.getWhoClicked().closeInventory();
        Player whoClicked = (Player) event.getWhoClicked();
        if (event.getClickedInventory().equals(whoClicked.getInventory())) {
            return;
        }

        Party party = Party.getParty(whoClicked);
        if (party == null || !party.getOwner().equals(whoClicked.getName())) {
            this.plugin.sendMessage(whoClicked, "not-own-party");
        } else if (party.getMembersNames().size() != 2) {
            this.plugin.sendMessage(whoClicked, "party-size", MapUtil.mapOf("<number>", Integer.toString(2)));
        } else {
            List<BattleKit> kits = BattleKit.getKits(clickedItem);
            BattleKit kit = null;
            for (BattleKit currentKit : (Iterable<BattleKit>) (kits)) {
                if (rankedMenu && currentKit.isElo() || !rankedMenu && !currentKit.isElo()) {
                    kit = currentKit;
                    break;
                }
            }
            if (kit == null && !kits.isEmpty()) {
                kit = kits.get(0);
            }
            if ((event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT)
                    && kit != null && this.plugin.getConfiguration().getBoolean("preview.shift-click-preview")) {
                KitPreview.openPreview(whoClicked, kit, this.plugin);
            } else if (this.canJoin(whoClicked)) {
                boolean leaveQueueItem = this.plugin.getConfiguration().getBoolean("leave-queue-item");
                if (leaveQueueItem && clickedItem.getType().equals(Material.WOOL)
                        && clickedItem.getItemMeta().hasDisplayName()
                        && event.getSlot() == event.getInventory().getSize() - 1) {
                    this.plugin.sendMessage(whoClicked, "left-queue");
                    leaveQueue(whoClicked, false);
                    StrikePractice.getInstance().practiceUtils.giveSpawnItems(whoClicked);
                } else if (clickedItem.getItemMeta().hasDisplayName()
                        && event.getSlot() == event.getInventory().getSize() - (leaveQueueItem ? 2 : 1)
                        && this.plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector")) {
                    this.plugin.getPlayerKitsHandler().openKitEditor(whoClicked);
                } else {
                    this.joinQueue(whoClicked, kit);
                }
            }
        }
    }

    public void joinQueue(Player player, BattleKit kit) {
        int ping = this.plugin.getNMSProvider().getAccess().getPing(player);
        if (kit == null) {
            player.sendMessage(ChatColor.RED + "Error: invalid kit... try another kit and contact admins!");
        } else if (!DefaultPlayerStats.getStats().containsKey(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "Please try again!");
        } else {
            DefaultPlayerStats stats = DefaultPlayerStats.getStats(player.getUniqueId());
            if (kit.isElo() && this.plugin.getConfiguration().getBoolean("limit-rankeds")
                    && stats.getRankedsLeft() <= 0) {
                this.plugin.sendMessage(player, "no-rankeds-left");
            } else if (!kit.isElo() && this.plugin.getConfiguration().getBoolean("limit-unrankeds")
                    && stats.getUnrankedsLeft() <= 0) {
                this.plugin.sendMessage(player, "no-unrankeds-left");
            } else if (kit.isElo() && ping > this.plugin.getConfiguration().getInt("max-ranked-queue-ping")) {
                this.plugin.sendMessage(player, "queue-ping-limit",
                        MapUtil.mapOf("<ping>", Integer.toString(ping)));
            } else {
                if (kit.isElo()) {
                    int kills = DefaultPlayerStats.getStats(player.getUniqueId()).getKills();
                    int rankedKillsRequired = this.plugin.getConfiguration().getInt("ranked.kills-required");
                    if (kills < rankedKillsRequired) {
                        this.plugin.sendMessage(player, "ranked-kills-required", MapUtil.mapOf("<kills>", kills,
                                "<needed>", rankedKillsRequired - kills, "<required>", rankedKillsRequired));
                        return;
                    }
                }
                Party party = Party.getParty(player);
                if (party == null || !party.getOwner().equals(player.getName())) {
                    this.plugin.sendMessage(player, "not-own-party");
                } else if (party.getMembersNames().size() != 2) {
                    this.plugin.sendMessage(player, "party-size", MapUtil.mapOf("<number>", 2));
                } else {
                    this.enqueueParty(party, kit);
                }
            }
        }
    }

    private boolean canJoin(Player player) {
        if (!AbstractFight.isInFight(player) && !PvPEvent.isInEvent(player)) {
            return true;
        }
        this.plugin.sendMessage(player, "you-can-not-duel-now");
        return false;
    }

    private void enqueueParty(Party party, BattleKit kit) {
        leaveQueue(party.getOwnerPlayer(), false);
        if (kit.isElo()) {
            PartyQueueRunnable partyQueueRunnable = new PartyQueueRunnable(this.plugin, party, kit);
            Collection<PartyQueueRunnable> queuedParties;
            if (rankedQueue.containsKey(kit)) {
                queuedParties = rankedQueue.get(kit);
            } else {
                queuedParties = Collections.newSetFromMap(new ConcurrentHashMap<>());
            }
            queuedParties.add(partyQueueRunnable);
            rankedQueue.put(kit, queuedParties);
            for (Player player : party.getPlayers()) {
                this.plugin.sendMessage(player, "waiting-for-duel", MapUtil.mapOf("<kit>", kit.getFancyName()));
                player.closeInventory();
                player.setMetadata("StrikePracticeWaiting2v2Queue",
                        new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                this.plugin.practiceUtils.giveSpawnItems(player);
            }
            updateInventories();
        } else if (unrankedQueue.containsKey(kit) && unrankedQueue.get(kit) != null) {
            Party otherParty = unrankedQueue.get(kit);
            unrankedQueue.remove(kit);
            if (otherParty.isInFight()) {
                unrankedQueue.put(kit, party);
                for (Player player : party.getPlayers()) {
                    this.plugin.sendMessage(player, "waiting-for-duel", MapUtil.mapOf("<kit>", kit.getFancyName()));
                    player.setMetadata("StrikePracticeWaiting2v2Queue",
                            new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                    this.plugin.practiceUtils.giveSpawnItems(player);
                    player.closeInventory();
                }
                updateInventories();
            } else {
                for (Player player : otherParty.getPlayers()) {
                    player.removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
                    this.plugin.practiceUtils.giveSpawnItems(player);
                }
                for (Player player : party.getPlayers()) {
                    this.plugin.sendMessage(player, "waiting-for-duel", MapUtil.mapOf("<kit>", kit.getFancyName()));
                    player.removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
                    this.plugin.practiceUtils.giveSpawnItems(player);
                    player.closeInventory();
                }
                updateInventories();
                BattleKit selectedKit =
                        RandomKitHelper.selectRandomKit(kit, false, BattleKitType.PARTY_QUEUE, BattleKitType.ANY);
                PartyVsParty partyVsParty = new PartyVsParty(this.plugin, otherParty, party, selectedKit);
                if (partyVsParty.canStart()) {
                    partyVsParty.setQueue(true);
                    partyVsParty.start();
                } else {
                    for (Player player : otherParty.getPlayers()) {
                        DefaultArena.sendNoArenasMessage(player);
                    }
                    for (Player player : party.getPlayers()) {
                        DefaultArena.sendNoArenasMessage(player);
                    }
                }
            }
        } else {
            unrankedQueue.put(kit, party);
            for (Player player : party.getPlayers()) {
                this.plugin.sendMessage(player, "waiting-for-duel", MapUtil.mapOf("<kit>", kit.getFancyName()));
                player.setMetadata("StrikePracticeWaiting2v2Queue",
                        new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                this.plugin.practiceUtils.giveSpawnItems(player);
                player.closeInventory();
            }
            updateInventories();
        }
        for (Player player : party.getPlayers()) {
            ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
        }
    }

    public static void leaveQueue(Player player, boolean closeInventory) {
        Party party = Party.getParty(player);
        if (!(party != null && !party.isInFight())) {
            return;
        }

        boolean removed = unrankedQueue.entrySet().removeIf(entry -> entry.getValue() == party);
        PartyQueueRunnable partyQueueRunnable = PartyQueueRunnable.getRanked(player);
        if (partyQueueRunnable != null) {
            removed = true;
            for (BattleKit kit : StrikePractice.getInstance().kits) {
                if (rankedQueue.containsKey(kit)) {
                    Collection<PartyQueueRunnable> queuedParties = rankedQueue.get(kit);
                    queuedParties.remove(partyQueueRunnable);
                }
            }
        }
        if (closeInventory) {
            player.closeInventory();
        }
        player.removeMetadata("StrikePracticeWaiting2v2Queue", StrikePractice.getInstance());
        player.removeMetadata("StrikePractice2v2RankedQueue", StrikePractice.getInstance());
        if (!removed) {
            return;
        }

        for (Player currentPlayer : party.getPlayers()) {
            StrikePractice.getInstance().practiceUtils.giveSpawnItems(currentPlayer);
        }
        ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
        updateInventories();
    }

    public static boolean isInQueue(Party party) {
        if (party.getMembersNames().size() != 2) {
            Player owner = party.getOwnerPlayer();
            if (owner != null && owner.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                leaveQueue(owner, true);
                return true;
            }
        }
        return false;
    }

    public static void updateInventories() {
        StrikePractice plugin = StrikePractice.getInstance();
        String inQueue = CommonUtil.translateColors(plugin.getConfiguration().getString("in-queue"));
        String inMatch = CommonUtil.translateColors(plugin.getConfiguration().getString("in-match"));
        boolean changeIconAmount = plugin.getConfiguration().getBoolean("change-icon-amount");
        boolean separateQueues = plugin.getConfiguration().getBoolean("separate-queues");
        ArrayList<BattleKit> kits = new ArrayList<>();
        for (BattleKit kit : plugin.kits) {
            if ((kit.getKitTypes().contains(BattleKitType.ANY)
                    || kit.getKitTypes().contains(BattleKitType.PARTY_QUEUE))
                    && kit.getIcon() != null && !kits.contains(kit)) {
                kits.add(kit);
            }
        }
        HashMap<BattleKit, Integer> counts = new HashMap<>();
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            Fight fight = AbstractFight.getCurrentFight(onlinePlayer);
            if (fight instanceof PartyVsParty && ((PartyVsParty) fight).isQueue()) {
                BattleKit kit = fight.getKit();
                if (kit != null) {
                    int count = 1;
                    if (counts.containsKey(kit)) {
                        count += ((Number) counts.get(kit)).intValue();
                    }
                    counts.put(kit, count);
                }
            }
        }
        int count = 0;
        int slot = 0;
        for (int index = 0; index < kits.size(); index++) {
            try {
                BattleKit kit = kits.get(index);
                if (kit.getIcon() == null) {
                    Bukkit.getLogger().warning(kit.getName() + " kit does not have a valid icon.");
                }
                ItemStack icon = kit.getIcon().clone();
                ItemMeta meta = icon.getItemMeta();
                if (meta == null) {
                    Bukkit.getLogger().warning(kit.getName() + " kit does not have a valid icon (meta).");
                }
                ArrayList<String> lines = new ArrayList<>(6);
                int rankedCount = kit.isElo() ? countRankedParties(kit, false)
                        : (unrankedQueue.get(kit) != null ? 1 : 0);
                if (changeIconAmount) {
                    icon.setAmount(rankedCount + 1);
                }
                int queuedCount = 0;
                if (kit.isElo()) {
                    queuedCount = rankedQueue.containsKey(kit) ? rankedQueue.get(kit).size() : 0;
                } else if (unrankedQueue.containsKey(kit) && unrankedQueue.get(kit) != null) {
                    queuedCount = 1;
                }
                for (String line : inQueue.split("\\\\n")) {
                    for (String segment : line.split(".split")) {
                        lines.add(segment.replace("<players>", Integer.toString(queuedCount)));
                    }
                }
                queuedCount = ((Number) counts.getOrDefault(kit, 0)).intValue();
                for (String line : inMatch.split("\\\\n")) {
                    for (String segment : line.split(".split")) {
                        if (!segment.contains("<wins_") && !segment.contains("<losses_")) {
                            lines.add(segment.replace("<players>", Integer.toString(queuedCount)));
                        }
                    }
                }
                lines.replaceAll(text -> plugin.getPlaceholders().doCommonPlaceholders(null, text, ""));
                meta.setLore(lines.stream().filter(placeholder -> !placeholder.contains("[display=false]"))
                        .collect(Collectors.toList()));
                icon.setItemMeta(meta);
                if (kit.getKitTypes().contains(BattleKitType.PARTY_QUEUE)
                        || kit.getKitTypes().contains(BattleKitType.ANY)) {
                    if (separateQueues) {
                        if (kit.isElo()) {
                            try {
                                unrankedInventory.setItem(count, icon.clone());
                            } catch (Exception ignored) {
                                updateInventoriesLater(plugin);
                                return;
                            }
                            count++;
                        } else {
                            try {
                                rankedInventory.setItem(slot, icon);
                            } catch (Exception ignored) {
                                updateInventoriesLater(plugin);
                                return;
                            }
                            slot++;
                        }
                    } else {
                        try {
                            rankedInventory.setItem(index, icon);
                        } catch (Exception ignored) {
                            updateInventoriesLater(plugin);
                            return;
                        }
                    }
                }
            } catch (Exception failure) {
                Bukkit.getLogger().warning("Party queue loading failed, kit: "
                        + (kits.get(index)).getName());
                failure.printStackTrace();
            }
        }
    }

    private static int countRankedParties(BattleKit kit, boolean ranked) {
        int count = 0;
        if (rankedQueue.containsKey(kit)) {
            Collection<PartyQueueRunnable> queuedParties = rankedQueue.get(kit);
            count = queuedParties.size();
        }
        return count;
    }

    public void openModernMenu(Player player, String label) {
        BattleKit kit = StrikePractice.getAPI().getKit(label);
        if (kit != null) {
            if (kit.getKitTypes().contains(BattleKitType.PARTY_QUEUE)
                    || kit.getKitTypes().contains(BattleKitType.ANY)) {
                if (!this.canJoin(player)) {
                    return;
                }
                this.joinQueue(player, kit);
                return;
            }
            SPDebugger.debug(kit.getName() + " does not have PARTY_QUEUE type, cannot queue with /2v2 <kit>");
        } else {
            SPDebugger.debug("/2v2 " + label + ": no such kit " + label);
        }
        if ("ranked".equalsIgnoreCase(label)) {
            new Party2v2RankedMenu(player).openAsync();
        } else {
            new Party2v2Menu(player).openAsync();
        }
    }

    public void openQueueOrJoin(Player player, String label) {
        updateInventories();
        BattleKit kit = StrikePractice.getAPI().getKit(label);
        if (kit != null) {
            if (kit.getKitTypes().contains(BattleKitType.PARTY_QUEUE)
                    || kit.getKitTypes().contains(BattleKitType.ANY)) {
                if (!this.canJoin(player)) {
                    return;
                }
                this.joinQueue(player, kit);
                return;
            }
            SPDebugger.debug(kit.getName() + " does not have PARTY_QUEUE type, cannot queue with /2v2 <kit>");
        } else {
            SPDebugger.debug("/2v2 " + label + ": no such kit " + label);
        }
        if (label.equalsIgnoreCase("ranked") && this.plugin.getConfiguration().getBoolean("separate-queues")) {
            player.openInventory(unrankedInventory);
        } else {
            player.openInventory(rankedInventory);
        }
    }

    public static void updateInventoriesLater(StrikePractice plugin) {
        if (!(extraSlots <= 50)) {
            return;
        }

        extraSlots++;
        if (rankedInventory != null) {
            for (HumanEntity humanEntity : rankedInventory.getViewers()) {
                humanEntity.closeInventory();
            }
            rankedInventory.clear();
        }
        if (unrankedInventory != null) {
            for (HumanEntity humanEntity : unrankedInventory.getViewers()) {
                humanEntity.closeInventory();
            }
            unrankedInventory.clear();
        }
        boolean separateQueues = plugin.getConfiguration().getBoolean("separate-queues");
        int count = 0;
        ItemStack item = null;
        if (plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector")) {
            count++;
            item = new ItemStack(Material.getMaterial(plugin.getConfiguration()
                    .getString("kit-selector-editor-material")));
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(CommonUtil.translateColors(
                    plugin.getConfiguration().getString("kit-selector-editor-name")));
            item.setItemMeta(meta);
        }
        ItemStack otherItem = null;
        if (plugin.getConfiguration().getBoolean("leave-queue-item")) {
            count++;
            otherItem = new ItemStack(Material.WOOL);
            otherItem.setDurability((short) 14);
            ItemMeta meta = otherItem.getItemMeta();
            meta.setDisplayName(CommonUtil.translateColors(plugin.getConfiguration().getString("quit-item-name")));
            otherItem.setItemMeta(meta);
        }
        unrankedTitle =
                CommonUtil.translateColors(plugin.getConfiguration().getString("2v2-queue-inventory-title"));
        rankedInventory = Bukkit.createInventory(null, plugin.practiceUtils.getKitSelectorSize(
                false, !separateQueues, BattleKitType.PARTY_QUEUE, count), unrankedTitle);
        if (otherItem != null) {
            rankedInventory.setItem(rankedInventory.getSize() - 1, otherItem);
        }
        if (item != null) {
            if (otherItem == null) {
                rankedInventory.setItem(rankedInventory.getSize() - 1, item);
            } else {
                rankedInventory.setItem(rankedInventory.getSize() - 2, item);
            }
        }
        if (separateQueues) {
            rankedTitle = CommonUtil.translateColors(plugin.getConfiguration()
                    .getString("2v2-ranked-queue-inventory-title"));
            unrankedInventory = Bukkit.createInventory(null, plugin.practiceUtils.getKitSelectorSize(
                    false, true, true, BattleKitType.PARTY_QUEUE, count), rankedTitle);
            if (item != null) {
                if (otherItem == null) {
                    unrankedInventory.setItem(unrankedInventory.getSize() - 1, item);
                } else {
                    unrankedInventory.setItem(unrankedInventory.getSize() - 2, item);
                }
            }
            if (otherItem != null) {
                unrankedInventory.setItem(unrankedInventory.getSize() - 1, otherItem);
            }
        }
        updateInventories();
    }
}
