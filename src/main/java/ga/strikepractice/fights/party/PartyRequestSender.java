package ga.strikepractice.fights.party;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.arenaselector.ArenaSelector;
import ga.strikepractice.fights.party.actions.PartyAction;
import ga.strikepractice.fights.party.actions.PartyActionsManager;
import ga.strikepractice.fights.party.holders.PartyFFAHolder;
import ga.strikepractice.fights.party.holders.PartySplitHolder;
import ga.strikepractice.fights.party.holders.PartyVsBotsHolder;
import ga.strikepractice.fights.party.holders.PartyVsPartyHolder;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.fights.requests.FightRequest;
import ga.strikepractice.fights.requests.PartyVsPartyRequest;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.npc.DifficultySelector;
import ga.strikepractice.party.Party;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class PartyRequestSender implements Listener {
    private final StrikePractice plugin;

    public PartyRequestSender(StrikePractice plugin) {
        this.plugin = plugin;
    }

    private static void sendPartyDuelRequest(Player firstPlayer, Party firstParty, Player secondPlayer,
            Party secondParty, BattleKit firstKit, BattleKit secondKit, StrikePractice plugin) {
        PartyVsParty partyVsParty = new PartyVsParty(plugin, firstParty, secondParty, secondKit);
        BattleKit kit = firstKit;
        BattleKit customKit = plugin.getPlayerKitsHandler().getPlayerKits(firstPlayer).getCustomKit();
        ArenaSelector.open(firstPlayer, secondKit, arena -> {
            partyVsParty.setArena(arena);
            FightRequest.addPartyRequest(secondPlayer,
                    new PartyVsPartyRequest(firstParty, secondParty, partyVsParty));
            if (partyVsParty.getKit().equals(customKit)) {
                UUID playerId = KitPreview.registerTempKit(customKit);
                for (String playerName : secondParty.getMembersNames()) {
                    Player player = Bukkit.getPlayer(playerName);
                    if (player != null) {
                        plugin.sendMessage(player, "party-wants-duel-with-custom-kit", MapUtil.mapOf("<player>",
                                firstPlayer.getName(), "<sender>", firstPlayer.getName(), "<target>",
                                secondPlayer.getName(), "<kit>", customKit.getFancyName(), "<arena>",
                                arena == null ? "random" : arena.getDisplayName(),
                                "<combo>", customKit.isCombo(), "<horse>", customKit.isHorse(),
                                "<bow>", customKit.isOnlyBow(), "<inventoryid>", playerId));
                    }
                }
            } else {
                for (String playerName : secondParty.getMembersNames()) {
                    Player player = Bukkit.getPlayer(playerName);
                    if (player != null) {
                        plugin.sendMessage(player, "party-wants-duel", MapUtil.mapOf("<player>",
                                firstPlayer.getName(), "<sender>", firstPlayer.getName(),
                                "<target>", secondPlayer.getName(), "<kit>", kit.getFancyName(), "<arena>",
                                arena == null ? "random" : arena.getDisplayName(),
                                "<combo>", kit.isRandomKit() ? "random" : kit.isCombo(),
                                "<horse>", kit.isRandomKit() ? "random" : kit.isHorse(),
                                "<bow>", kit.isRandomKit() ? "random" : kit.isOnlyBow()));
                    }
                }
            }
            firstPlayer.closeInventory();
            plugin.sendMessage(firstPlayer, "request-sent", MapUtil.mapOf("<player>",
                    firstPlayer.getName(), "<target>", secondPlayer.getName(),
                    "<sender>", firstPlayer.getName(), "<kit>", kit.getFancyName(), "<arena>",
                    arena != null ? arena.getDisplayName() : "random"));
        });
    }

    public static void handlePartyDuelCommand(Player player, String[] args, StrikePractice plugin) {
        Party party = Party.getParty(player);
        if (party == null) {
            return;
        }

        if (!party.getOwner().equals(player.getName())) {
            plugin.sendMessage(player, "not-own-party");
        } else if (!party.isInFight() && !PvPEvent.isInEvent(player)) {
            for (String playerName : party.getMembersNames()) {
                Player targetPlayer = Bukkit.getPlayer(playerName);
                if (targetPlayer != null) {
                    if (AbstractFight.getCurrentFight(targetPlayer) != null || PvPEvent.isInEvent(targetPlayer)) {
                        player.sendMessage(ChatColor.RED + "Can't start! The player "
                                + playerName + " is in a duel!");
                        return;
                    }
                } else {
                    party.getMembersNames().remove(playerName);
                }
            }
            if (args.length == 0) {
                return;
            }

            if (args.length == 1) {
                open(player, plugin);
            } else {
                if (args.length == 2) {
                    Player targetPlayer = Bukkit.getPlayer(args[1]);
                    if (targetPlayer == null) {
                        player.sendMessage(ChatColor.RED + "Player not found or not in party.");
                        open(player, plugin);
                        return;
                    }
                    Party otherParty = Party.getParty(targetPlayer);
                    if (otherParty == null) {
                        player.sendMessage(ChatColor.RED + "Player not found or not in party.");
                        open(player, plugin);
                        return;
                    }
                    if (party.equals(otherParty) || otherParty.getOwner().equals(party.getOwner())) {
                        player.sendMessage(ChatColor.RED + "You cannot fight your own party!");
                        return;
                    }
                    if (party.isInFight() || otherParty.isInFight()) {
                        plugin.sendMessage(player, "in-fight");
                        return;
                    }
                    for (PartyVsPartyRequest partyVsPartyRequest : FightRequest.getPartyRequestsForPlayer(player)) {
                        PartyVsParty partyVsParty = (PartyVsParty) partyVsPartyRequest.getFight();
                        if (partyVsParty.p2.equals(partyVsPartyRequest.getDueled())
                                && partyVsParty.p1.equals(partyVsPartyRequest.getDueler())
                                && !partyVsPartyRequest.hasExpired()) {
                            if (partyVsParty.canStart()) {
                                partyVsParty.start();
                            } else {
                                DefaultArena.sendNoArenasMessage(player);
                            }
                            return;
                        }
                    }
                    plugin.practiceUtils.openKitSelector(player, new PartyVsPartyHolder(party, otherParty),
                            BattleKitType.PARTY_VS_PARTY);
                } else {
                    Player targetPlayer = Bukkit.getPlayer(args[1]);
                    if (targetPlayer == null) {
                        plugin.sendMessage(player, "not-online");
                        return;
                    }
                    Party otherParty = Party.getParty(targetPlayer);
                    if (otherParty == null) {
                        plugin.sendMessage(player, "does-not-have-party");
                        return;
                    }
                    if (!otherParty.getOwner().equals(targetPlayer.getName())) {
                        player.sendMessage(ChatColor.RED + "That player is not a party leader!");
                        return;
                    }
                    if (party.equals(otherParty) || otherParty.getOwner().equals(party.getOwner())) {
                        player.sendMessage(ChatColor.RED + "You cannot fight your own party!");
                        return;
                    }
                    if (party.isInFight() || otherParty.isInFight()) {
                        plugin.sendMessage(player, "in-fight");
                        return;
                    }
                    String kitName = args[2];
                    BattleKit kit = StrikePractice.getAPI().getKit(kitName);
                    if (kit == null || kit.isElo() || !kit.getKitTypes().contains(BattleKitType.PARTY_VS_PARTY)
                            && !kit.getKitTypes().contains(BattleKitType.ANY)) {
                        player.sendMessage(ChatColor.RED + "Invalid kit for party vs party!");
                        return;
                    }
                    BattleKit selectedKit = RandomKitHelper.selectRandomKit(
                            kit, false, BattleKitType.PARTY_VS_PARTY, BattleKitType.ANY);
                    sendPartyDuelRequest(player, party, targetPlayer, otherParty, kit, selectedKit, plugin);
                }
            }
        } else {
            plugin.sendMessage(player, "can-not-do-party-commands");
        }
    }

    private static void open(Player player, StrikePractice plugin) {
        Inventory inventory = Bukkit.createInventory(null, 54,
                CommonUtil.translateColors(plugin.getConfiguration().getString("party.inventory-title")));
        int count = 0;
        String partyInMatchParty =
                CommonUtil.translateColors(plugin.getConfiguration().getString("party.in-match-party"));
        String partyNotInMatchParty =
                CommonUtil.translateColors(plugin.getConfiguration().getString("party.not-in-match-party"));
        String partyMember = plugin.getConfiguration().getString("party.member");
        String title = partyMember == null ? null : CommonUtil.translateColors(partyMember);
        int partyShowMembersLimit = plugin.getConfiguration().getInt("party.show-members-limit");
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            Party party = Party.getParty(onlinePlayer);
            if (party != null && party.getOwner().equals(onlinePlayer.getName())) {
                Set<String> membersNames = party.getMembersNames();
                ItemStack item = new ItemStack(Material.SKULL_ITEM);
                item.setAmount(membersNames.size());
                ItemMeta meta = item.getItemMeta();
                ArrayList<String> lore = new ArrayList<>(membersNames.size());
                if (title != null) {
                    int slot = 0;
                    for (String playerName : (Iterable<String>) (membersNames)) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            slot++;
                            lore.add(title.replace("<name>", targetPlayer.getName()));
                            if (slot == partyShowMembersLimit && membersNames.size() - 1 > slot) {
                                String partyShowMembersLimitReached =
                                        plugin.getConfiguration().getString("party.show-members-limit-reached");
                                if (partyShowMembersLimitReached != null) {
                                    lore.add(CommonUtil.translateColors(partyShowMembersLimitReached.replace(
                                        "<more_members>", party.getMembersNames().size() - slot + "")));
                                }
                                break;
                            }
                        }
                    }
                }
                meta.setLore(lore);
                if (onlinePlayer.getName().equals(player.getName())) {
                    item.setDurability((short) 1);
                    meta.setDisplayName(CommonUtil.translateColors(
                            plugin.getConfiguration().getString("party.your-party"))
                            .replace("<player>", onlinePlayer.getName()));
                } else if (party.isInFight()) {
                    item.setDurability((short) 0);
                    meta.setDisplayName(partyInMatchParty.replace("<name>", onlinePlayer.getName()));
                } else {
                    item.setDurability((short) 3);
                    meta.setDisplayName(partyNotInMatchParty.replace("<name>", onlinePlayer.getName()));
                }
                item.setItemMeta(meta);
                inventory.addItem(new ItemStack[] {item});
                if (++count == 44) {
                    break;
                }
            }
        }
        for (PartyAction partyAction : PartyActionsManager.getPartyActionsManager().getPartyActions()) {
            inventory.setItem(partyAction.getSlot(), partyAction.getIcon());
        }
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player && ItemStackUtil.isValid(event.getCurrentItem()))) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        if (event.getView().getTitle().equals(CommonUtil.translateColors(this.plugin.getConfiguration()
                .getString("party.inventory-title")))) {
            event.setCancelled(true);
            Party party = Party.getParty(whoClicked);
            if (party != null) {
                if (!party.getOwner().equals(whoClicked.getName())) {
                    this.plugin.sendMessage(whoClicked, "not-own-party");
                    return;
                }
                if (!party.getMembersNames().isEmpty() && event.getCurrentItem().getItemMeta().hasDisplayName()) {
                    PartyAction partyAction = PartyActionsManager.getPartyActionsManager()
                            .byIcon(event.getCurrentItem());
                    if (partyAction != null) {
                        partyAction.execute(party);
                        return;
                    }
                    if (event.getCurrentItem().getType().equals(Material.SKULL_ITEM)
                            && event.getCurrentItem().getItemMeta().hasLore()) {
                        String partyMember = CommonUtil.translateColors(
                                this.plugin.getConfiguration().getString("party.member"));
                        String[] parts = partyMember.split("<name>");
                        String playerName = event.getCurrentItem().getItemMeta().getLore().get(0);
                        if (parts.length > 0) {
                            playerName = playerName.replace(parts[0], "");
                        }
                        if (parts.length > 1) {
                            playerName = playerName.replace(parts[1], "");
                        }
                        Player player = Bukkit.getPlayer(playerName);
                        if (player == null) {
                            whoClicked.closeInventory();
                            return;
                        }
                        Party otherParty = Party.getParty(player);
                        if (otherParty == party || otherParty == null) {
                            whoClicked.closeInventory();
                            return;
                        }
                        if (!otherParty.isInFight()) {
                            this.plugin.practiceUtils.openKitSelector(whoClicked,
                                    new PartyVsPartyHolder(party, otherParty), BattleKitType.PARTY_VS_PARTY);
                        } else {
                            this.plugin.sendMessage(whoClicked, "can-not-duel-that-party");
                            whoClicked.closeInventory();
                        }
                    }
                }
            }
        } else if (event.getView().getTitle().equals(ChatColor.GREEN + "Open Parties")) {
            event.setCancelled(true);
            if (Party.getParty(whoClicked) != null) {
                this.plugin.sendMessage(whoClicked, "can-not-do-while-in-party");
                whoClicked.closeInventory();
                return;
            }
            if (PvPEvent.isInEvent(whoClicked) || AbstractFight.getCurrentFight(whoClicked) != null) {
                this.plugin.sendMessage(whoClicked, "can-not-do-party-commands");
                return;
            }
            String partyMember =
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("party.member"));
            String[] parts = partyMember.split("<name>");
            ItemMeta meta = event.getCurrentItem().getItemMeta();
            if (meta == null || !meta.hasLore()) {
                return;
            }
            List<String> lore = meta.getLore();
            if (lore == null || lore.isEmpty()) {
                return;
            }
            String playerName = lore.get(0);
            if (parts.length > 0) {
                playerName = playerName.replace(parts[0], "");
            }
            Player player = Bukkit.getPlayer(playerName);
            if (player == null || Party.getParty(player) == null) {
                whoClicked.closeInventory();
                return;
            }
            whoClicked.chat("/party join " + playerName);
        }
        if (event.getInventory().getHolder() == null) {
            return;
        }
        if (!event.getView().getTitle()
                .equals(CommonUtil.translateColors(this.plugin.getConfiguration().getString("inventory-title")))) {
            return;
        }

        event.setCancelled(true);
        if (event.getCurrentItem().getItemMeta().hasDisplayName()
                && event.getSlot() == event.getInventory().getSize() - 1
                && this.plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector")) {
            this.plugin.getPlayerKitsHandler().openKitEditor(whoClicked);
            return;
        }
        if (event.getInventory().getHolder() instanceof PartyFFAHolder) {
            PartyFFAHolder partyFFAHolder = (PartyFFAHolder) event.getInventory().getHolder();
            if (!partyFFAHolder.getParty().getOwner().equals(whoClicked.getName())) {
                return;
            }

            BattleKit kit = BattleKit.getKit(whoClicked, event.getCurrentItem(), false);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            if (customKit != null && event.getCurrentItem().equals(customKit.getIcon())) {
                kit = customKit;
            } else if (kit == null) {
                whoClicked.sendMessage(ChatColor.RED
                        + "Error: invalid kit.. please try another kit and contact admins!");
                return;
            }
            if ((event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT)
                    && this.plugin.getConfiguration().getBoolean("preview.shift-click-preview")) {
                KitPreview.openPreview(whoClicked, kit, this.plugin);
                return;
            }
            Party party = Party.getParty(whoClicked);
            if (party.getMembersNames().size() < 2) {
                this.plugin.sendMessage(whoClicked, "not-enough-players");
                whoClicked.closeInventory();
                return;
            }
            BattleKit selectedKit =
                    RandomKitHelper.selectRandomKit(kit, false, BattleKitType.PARTY_FFA, BattleKitType.ANY);
            PartyFFA partyFFA = new PartyFFA(this.plugin, party, selectedKit);
            ArenaSelector.open(whoClicked, selectedKit, arena -> {
                if (!party.isInFight()) {
                    partyFFA.setArena(arena);
                    if (partyFFA.canStart()) {
                        partyFFA.start();
                        whoClicked.closeInventory();
                    } else {
                        DefaultArena.sendNoArenasMessage(whoClicked);
                    }
                }
            });
        } else if (event.getInventory().getHolder() instanceof PartySplitHolder) {
            PartySplitHolder partySplitHolder = (PartySplitHolder) event.getInventory().getHolder();
            if (!partySplitHolder.getParty().getOwner().equals(whoClicked.getName())) {
                return;
            }

            BattleKit kit = BattleKit.getKit(whoClicked, event.getCurrentItem(), false);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            if (customKit != null && event.getCurrentItem().equals(customKit.getIcon())) {
                kit = customKit;
            } else if (kit == null) {
                whoClicked.sendMessage(ChatColor.RED
                        + "Error: invalid kit.. please try another kit and contact admins!");
                return;
            }
            if ((event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT)
                    && this.plugin.getConfiguration().getBoolean("preview.shift-click-preview")) {
                KitPreview.openPreview(whoClicked, kit, this.plugin);
                return;
            }
            Party party = partySplitHolder.getParty();
            if (party.getMembersNames().size() < 2) {
                this.plugin.sendMessage(whoClicked, "not-enough-players");
                whoClicked.closeInventory();
                return;
            }
            BattleKit selectedKit =
                    RandomKitHelper.selectRandomKit(kit, false, BattleKitType.PARTY_SPLIT, BattleKitType.ANY);
            ArenaSelector.open(whoClicked, selectedKit, arena -> {
                if (!party.isInFight()) {
                    PartySplit partySplit = new PartySplit(this.plugin, party, selectedKit);
                    partySplit.setArena(arena);
                    if (partySplit.canStart()) {
                        partySplit.start();
                        whoClicked.closeInventory();
                    } else {
                        DefaultArena.sendNoArenasMessage(whoClicked);
                    }
                }
            });
        } else if (event.getInventory().getHolder() instanceof PartyVsBotsHolder) {
            event.setCancelled(true);
            PartyVsBotsHolder partyVsBotsHolder = (PartyVsBotsHolder) event.getInventory().getHolder();
            if (!partyVsBotsHolder.getParty().getOwner().equals(whoClicked.getName())) {
                return;
            }
            BattleKit kit = BattleKit.getKit(whoClicked, event.getCurrentItem(), false);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            if (customKit != null && event.getCurrentItem().equals(customKit.getIcon())) {
                kit = customKit;
            } else if (kit == null) {
                whoClicked.sendMessage(ChatColor.RED
                        + "Error: invalid kit.. please try another kit and contact admins!");
                return;
            }
            if ((event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT)
                    && this.plugin.getConfiguration().getBoolean("preview.shift-click-preview")) {
                KitPreview.openPreview(whoClicked, kit, this.plugin);
                return;
            }
            BattleKit selectedKit =
                    RandomKitHelper.selectRandomKit(kit, false, BattleKitType.BOT_FIGHT, BattleKitType.ANY);
            PartyVsBots partyVsBots = new PartyVsBots(this.plugin, partyVsBotsHolder.getParty(), selectedKit);
            ArenaSelector.open(whoClicked, kit, arena -> {
                if (partyVsBotsHolder.getParty() != null) {
                    partyVsBots.setArena(arena);
                    DifficultySelector.open(whoClicked, partyVsBots);
                }
            });
        } else if (event.getInventory().getHolder() instanceof PartyVsPartyHolder) {
            event.setCancelled(true);
            PartyVsPartyHolder partyVsPartyHolder = (PartyVsPartyHolder) event.getInventory().getHolder();
            if (!partyVsPartyHolder.getParty().getOwner().equals(whoClicked.getName())) {
                return;
            }
            Player player = Bukkit.getPlayer(partyVsPartyHolder.getParty2().getOwner());
            Party party = Party.getParty(player);
            Party otherParty = Party.getParty(whoClicked);
            if (party != null && !party.isInFight() && !otherParty.isInFight()) {
                BattleKit kit = BattleKit.getKit(whoClicked, event.getCurrentItem(), false);
                BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
                if (customKit != null && event.getCurrentItem().equals(customKit.getIcon())) {
                    kit = customKit;
                }
                if (kit == null) {
                    whoClicked.sendMessage(ChatColor.RED
                            + "Error: invalid kit, please try other kits and contact admins!");
                    return;
                }
                if ((event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT)
                        && this.plugin.getConfiguration().getBoolean("preview.shift-click-preview")) {
                    KitPreview.openPreview(whoClicked, customKit, this.plugin);
                    return;
                }
                BattleKit selectedKit = RandomKitHelper.selectRandomKit(
                        kit, false, BattleKitType.PARTY_VS_PARTY, BattleKitType.ANY);
                sendPartyDuelRequest(whoClicked, otherParty, player, party, kit, selectedKit, this.plugin);
            } else {
                this.plugin.sendMessage(whoClicked, "in-fight");
            }
        }
    }
}
