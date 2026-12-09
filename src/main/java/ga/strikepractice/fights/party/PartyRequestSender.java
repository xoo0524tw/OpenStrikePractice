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

    public PartyRequestSender(StrikePractice var1) {
        this.plugin = var1;
    }

    private static void sendPartyDuelRequest(
            Player var0,
            Party var1,
            Player var2,
            Party var3,
            BattleKit var4,
            BattleKit var5,
            StrikePractice var6) {
        PartyVsParty var7 = new PartyVsParty(var6, var1, var3, var5);
        BattleKit var8 = var4;
        BattleKit var9 = var6.getPlayerKitsHandler().getPlayerKits(var0).getCustomKit();
        ArenaSelector.open(
                var0,
                var5,
                var8x -> {
                    var7.setArena(var8x);
                    FightRequest.addPartyRequest(var2, new PartyVsPartyRequest(var1, var3, var7));
                    if (var7.getKit().equals(var9)) {
                        UUID var9x = KitPreview.registerTempKit(var9);
                        for (String var11 : var3.getMembersNames()) {
                            Player var12 = Bukkit.getPlayer(var11);
                            if (var12 != null) {
                                var6.sendMessage(
                                        var12,
                                        "party-wants-duel-with-custom-kit",
                                        MapUtil.mapOf(
                                                "<player>",
                                                var0.getName(),
                                                "<sender>",
                                                var0.getName(),
                                                "<target>",
                                                var2.getName(),
                                                "<kit>",
                                                var9.getFancyName(),
                                                "<arena>",
                                                var8x == null ? "random" : var8x.getDisplayName(),
                                                "<combo>",
                                                var9.isCombo(),
                                                "<horse>",
                                                var9.isHorse(),
                                                "<bow>",
                                                var9.isOnlyBow(),
                                                "<inventoryid>",
                                                var9x));
                            }
                        }
                    } else {
                        for (String var14 : var3.getMembersNames()) {
                            Player var15 = Bukkit.getPlayer(var14);
                            if (var15 != null) {
                                var6.sendMessage(
                                        var15,
                                        "party-wants-duel",
                                        MapUtil.mapOf(
                                                "<player>",
                                                var0.getName(),
                                                "<sender>",
                                                var0.getName(),
                                                "<target>",
                                                var2.getName(),
                                                "<kit>",
                                                var8.getFancyName(),
                                                "<arena>",
                                                var8x == null ? "random" : var8x.getDisplayName(),
                                                "<combo>",
                                                var8.isRandomKit() ? "random" : var8.isCombo(),
                                                "<horse>",
                                                var8.isRandomKit() ? "random" : var8.isHorse(),
                                                "<bow>",
                                                var8.isRandomKit() ? "random" : var8.isOnlyBow()));
                            }
                        }
                    }
                    var0.closeInventory();
                    var6.sendMessage(
                            var0,
                            "request-sent",
                            MapUtil.mapOf(
                                    "<player>",
                                    var0.getName(),
                                    "<target>",
                                    var2.getName(),
                                    "<sender>",
                                    var0.getName(),
                                    "<kit>",
                                    var8.getFancyName(),
                                    "<arena>",
                                    var8x != null ? var8x.getDisplayName() : "random"));
                });
    }

    public static void handlePartyDuelCommand(Player var0, String[] var1, StrikePractice var2) {
        Party var3 = Party.getParty(var0);
        if (var3 != null) {
            if (!var3.getOwner().equals(var0.getName())) {
                var2.sendMessage(var0, "not-own-party");
            } else if (!var3.isInFight() && !PvPEvent.isInEvent(var0)) {
                for (String var5 : var3.getMembersNames()) {
                    Player var6 = Bukkit.getPlayer(var5);
                    if (var6 != null) {
                        if (AbstractFight.getCurrentFight(var6) != null
                                || PvPEvent.isInEvent(var6)) {
                            var0.sendMessage(
                                    ChatColor.RED
                                            + "Can't start! The player "
                                            + var5
                                            + " is in a duel!");
                            return;
                        }
                    } else {
                        var3.getMembersNames().remove(var5);
                    }
                }
                if (var1.length != 0) {
                    if (var1.length == 1) {
                        open(var0, var2);
                    } else {
                        if (var1.length == 2) {
                            Player var10 = Bukkit.getPlayer(var1[1]);
                            if (var10 == null) {
                                var0.sendMessage(
                                        ChatColor.RED + "Player not found or not in party.");
                                open(var0, var2);
                                return;
                            }
                            Party var12 = Party.getParty(var10);
                            if (var12 == null) {
                                var0.sendMessage(
                                        ChatColor.RED + "Player not found or not in party.");
                                open(var0, var2);
                                return;
                            }
                            if (var3.equals(var12) || var12.getOwner().equals(var3.getOwner())) {
                                var0.sendMessage(
                                        ChatColor.RED + "You cannot fight your own party!");
                                return;
                            }
                            if (var3.isInFight() || var12.isInFight()) {
                                var2.sendMessage(var0, "in-fight");
                                return;
                            }
                            for (PartyVsPartyRequest var8 :
                                    FightRequest.getPartyRequestsForPlayer(var0)) {
                                PartyVsParty var9 = (PartyVsParty) var8.getFight();
                                if (var9.p2.equals(var8.getDueled())
                                        && var9.p1.equals(var8.getDueler())
                                        && !var8.hasExpired()) {
                                    if (var9.canStart()) {
                                        var9.start();
                                    } else {
                                        DefaultArena.sendNoArenasMessage(var0);
                                    }
                                    return;
                                }
                            }
                            var2.practiceUtils.openKitSelector(
                                    var0,
                                    new PartyVsPartyHolder(var3, var12),
                                    BattleKitType.PARTY_VS_PARTY);
                        } else {
                            Player var11 = Bukkit.getPlayer(var1[1]);
                            if (var11 == null) {
                                var2.sendMessage(var0, "not-online");
                                return;
                            }
                            Party var13 = Party.getParty(var11);
                            if (var13 == null) {
                                var2.sendMessage(var0, "does-not-have-party");
                                return;
                            }
                            if (!var13.getOwner().equals(var11.getName())) {
                                var0.sendMessage(
                                        ChatColor.RED + "That player is not a party leader!");
                                return;
                            }
                            if (var3.equals(var13) || var13.getOwner().equals(var3.getOwner())) {
                                var0.sendMessage(
                                        ChatColor.RED + "You cannot fight your own party!");
                                return;
                            }
                            if (var3.isInFight() || var13.isInFight()) {
                                var2.sendMessage(var0, "in-fight");
                                return;
                            }
                            String var15 = var1[2];
                            BattleKit var16 = StrikePractice.getAPI().getKit(var15);
                            if (var16 == null
                                    || var16.isElo()
                                    || !var16.getKitTypes().contains(BattleKitType.PARTY_VS_PARTY)
                                            && !var16.getKitTypes().contains(BattleKitType.ANY)) {
                                var0.sendMessage(ChatColor.RED + "Invalid kit for party vs party!");
                                return;
                            }
                            BattleKit var17 =
                                    RandomKitHelper.selectRandomKit(
                                            var16,
                                            false,
                                            BattleKitType.PARTY_VS_PARTY,
                                            BattleKitType.ANY);
                            sendPartyDuelRequest(var0, var3, var11, var13, var16, var17, var2);
                        }
                    }
                }
            } else {
                var2.sendMessage(var0, "can-not-do-party-commands");
            }
        }
    }

    private static void open(Player var0, StrikePractice var1) {
        Inventory var2 =
                Bukkit.createInventory(
                        null,
                        54,
                        CommonUtil.translateColors(
                                var1.getConfiguration().getString("party.inventory-title")));
        int var3 = 0;
        String var4 =
                CommonUtil.translateColors(
                        var1.getConfiguration().getString("party.in-match-party"));
        String var5 =
                CommonUtil.translateColors(
                        var1.getConfiguration().getString("party.not-in-match-party"));
        String var6 = var1.getConfiguration().getString("party.member");
        String var7 = var6 == null ? null : CommonUtil.translateColors(var6);
        int var8 = var1.getConfiguration().getInt("party.show-members-limit");
        for (Player var10 : Bukkit.getOnlinePlayers()) {
            Party var11 = Party.getParty(var10);
            if (var11 != null && var11.getOwner().equals(var10.getName())) {
                Set var12 = var11.getMembersNames();
                ItemStack var13 = new ItemStack(Material.SKULL_ITEM);
                var13.setAmount(var12.size());
                ItemMeta var14 = var13.getItemMeta();
                ArrayList var15 = new ArrayList(var12.size());
                if (var7 != null) {
                    int var16 = 0;
                    for (String var18 : (Iterable<String>) (var12)) {
                        Player var19 = Bukkit.getPlayer(var18);
                        if (var19 != null) {
                            var16++;
                            var15.add(var7.replace("<name>", var19.getName()));
                            if (var16 == var8 && var12.size() - 1 > var16) {
                                String var20 =
                                        var1.getConfiguration()
                                                .getString("party.show-members-limit-reached");
                                if (var20 != null) {
                                    var15.add(
                                            CommonUtil.translateColors(
                                                    var20.replace(
                                                            "<more_members>",
                                                            var11.getMembersNames().size()
                                                                    - var16
                                                                    + "")));
                                }
                                break;
                            }
                        }
                    }
                }
                var14.setLore(var15);
                if (var10.getName().equals(var0.getName())) {
                    var13.setDurability((short) 1);
                    var14.setDisplayName(
                            CommonUtil.translateColors(
                                            var1.getConfiguration().getString("party.your-party"))
                                    .replace("<player>", var10.getName()));
                } else if (var11.isInFight()) {
                    var13.setDurability((short) 0);
                    var14.setDisplayName(var4.replace("<name>", var10.getName()));
                } else {
                    var13.setDurability((short) 3);
                    var14.setDisplayName(var5.replace("<name>", var10.getName()));
                }
                var13.setItemMeta(var14);
                var2.addItem(new ItemStack[] {var13});
                if (++var3 == 44) {
                    break;
                }
            }
        }
        for (PartyAction var22 : PartyActionsManager.getPartyActionsManager().getPartyActions()) {
            var2.setItem(var22.getSlot(), var22.getIcon());
        }
        var0.openInventory(var2);
    }

    @EventHandler
    public void onClick(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player
                && ItemStackUtil.isValid(var1.getCurrentItem())) {
            Player var2 = (Player) var1.getWhoClicked();
            if (var1.getView()
                    .getTitle()
                    .equals(
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("party.inventory-title")))) {
                var1.setCancelled(true);
                Party var3 = Party.getParty(var2);
                if (var3 != null) {
                    if (!var3.getOwner().equals(var2.getName())) {
                        this.plugin.sendMessage(var2, "not-own-party");
                        return;
                    }
                    if (!var3.getMembersNames().isEmpty()
                            && var1.getCurrentItem().getItemMeta().hasDisplayName()) {
                        PartyAction var4 =
                                PartyActionsManager.getPartyActionsManager()
                                        .byIcon(var1.getCurrentItem());
                        if (var4 != null) {
                            var4.execute(var3);
                            return;
                        }
                        if (var1.getCurrentItem().getType().equals(Material.SKULL_ITEM)
                                && var1.getCurrentItem().getItemMeta().hasLore()) {
                            String var5 =
                                    CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("party.member"));
                            String[] var6 = var5.split("<name>");
                            String var7 =
                                    (String) var1.getCurrentItem().getItemMeta().getLore().get(0);
                            if (var6.length > 0) {
                                var7 = var7.replace(var6[0], "");
                            }
                            if (var6.length > 1) {
                                var7 = var7.replace(var6[1], "");
                            }
                            Player var8 = Bukkit.getPlayer(var7);
                            if (var8 == null) {
                                var2.closeInventory();
                                return;
                            }
                            Party var9 = Party.getParty(var8);
                            if (var9 == var3 || var9 == null) {
                                var2.closeInventory();
                                return;
                            }
                            if (!var9.isInFight()) {
                                this.plugin.practiceUtils.openKitSelector(
                                        var2,
                                        new PartyVsPartyHolder(var3, var9),
                                        BattleKitType.PARTY_VS_PARTY);
                            } else {
                                this.plugin.sendMessage(var2, "can-not-duel-that-party");
                                var2.closeInventory();
                            }
                        }
                    }
                }
            } else if (var1.getView().getTitle().equals(ChatColor.GREEN + "Open Parties")) {
                var1.setCancelled(true);
                if (Party.getParty(var2) != null) {
                    this.plugin.sendMessage(var2, "can-not-do-while-in-party");
                    var2.closeInventory();
                    return;
                }
                if (PvPEvent.isInEvent(var2) || AbstractFight.getCurrentFight(var2) != null) {
                    this.plugin.sendMessage(var2, "can-not-do-party-commands");
                    return;
                }
                String var10 =
                        CommonUtil.translateColors(
                                this.plugin.getConfiguration().getString("party.member"));
                String[] var15 = var10.split("<name>");
                ItemMeta var20 = var1.getCurrentItem().getItemMeta();
                if (var20 == null || !var20.hasLore()) {
                    return;
                }
                List var25 = var20.getLore();
                if (var25 == null || var25.isEmpty()) {
                    return;
                }
                String var30 = (String) var25.get(0);
                if (var15.length > 0) {
                    var30 = var30.replace(var15[0], "");
                }
                Player var35 = Bukkit.getPlayer(var30);
                if (var35 == null || Party.getParty(var35) == null) {
                    var2.closeInventory();
                    return;
                }
                var2.chat("/party join " + var30);
            }
            if (var1.getInventory().getHolder() == null) {
                return;
            }
            if (var1.getView()
                    .getTitle()
                    .equals(
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("inventory-title")))) {
                var1.setCancelled(true);
                if (var1.getCurrentItem().getItemMeta().hasDisplayName()
                        && var1.getSlot() == var1.getInventory().getSize() - 1
                        && this.plugin
                                .getConfiguration()
                                .getBoolean("kit-editor-in-kit-selector")) {
                    this.plugin.getPlayerKitsHandler().openKitEditor(var2);
                    return;
                }
                if (var1.getInventory().getHolder() instanceof PartyFFAHolder) {
                    PartyFFAHolder var11 = (PartyFFAHolder) var1.getInventory().getHolder();
                    if (var11.getParty().getOwner().equals(var2.getName())) {
                        BattleKit var16 = BattleKit.getKit(var2, var1.getCurrentItem(), false);
                        BattleKit var21 =
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var2)
                                        .getCustomKit();
                        if (var21 != null && var1.getCurrentItem().equals(var21.getIcon())) {
                            var16 = var21;
                        } else if (var16 == null) {
                            var2.sendMessage(
                                    ChatColor.RED
                                            + "Error: invalid kit.. please try another kit and contact admins!");
                            return;
                        }
                        if ((var1.getClick() == ClickType.SHIFT_LEFT
                                        || var1.getClick() == ClickType.SHIFT_RIGHT)
                                && this.plugin
                                        .getConfiguration()
                                        .getBoolean("preview.shift-click-preview")) {
                            KitPreview.openPreview(var2, var16, this.plugin);
                            return;
                        }
                        Party var26 = Party.getParty(var2);
                        if (var26.getMembersNames().size() < 2) {
                            this.plugin.sendMessage(var2, "not-enough-players");
                            var2.closeInventory();
                            return;
                        }
                        BattleKit var31 =
                                RandomKitHelper.selectRandomKit(
                                        var16, false, BattleKitType.PARTY_FFA, BattleKitType.ANY);
                        PartyFFA var36 = new PartyFFA(this.plugin, var26, var31);
                        ArenaSelector.open(
                                var2,
                                var31,
                                var3x -> {
                                    if (!var26.isInFight()) {
                                        var36.setArena(var3x);
                                        if (var36.canStart()) {
                                            var36.start();
                                            var2.closeInventory();
                                        } else {
                                            DefaultArena.sendNoArenasMessage(var2);
                                        }
                                    }
                                });
                    }
                } else if (var1.getInventory().getHolder() instanceof PartySplitHolder) {
                    PartySplitHolder var12 = (PartySplitHolder) var1.getInventory().getHolder();
                    if (var12.getParty().getOwner().equals(var2.getName())) {
                        BattleKit var17 = BattleKit.getKit(var2, var1.getCurrentItem(), false);
                        BattleKit var22 =
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var2)
                                        .getCustomKit();
                        if (var22 != null && var1.getCurrentItem().equals(var22.getIcon())) {
                            var17 = var22;
                        } else if (var17 == null) {
                            var2.sendMessage(
                                    ChatColor.RED
                                            + "Error: invalid kit.. please try another kit and contact admins!");
                            return;
                        }
                        if ((var1.getClick() == ClickType.SHIFT_LEFT
                                        || var1.getClick() == ClickType.SHIFT_RIGHT)
                                && this.plugin
                                        .getConfiguration()
                                        .getBoolean("preview.shift-click-preview")) {
                            KitPreview.openPreview(var2, var17, this.plugin);
                            return;
                        }
                        Party var27 = var12.getParty();
                        if (var27.getMembersNames().size() < 2) {
                            this.plugin.sendMessage(var2, "not-enough-players");
                            var2.closeInventory();
                            return;
                        }
                        BattleKit var32 =
                                RandomKitHelper.selectRandomKit(
                                        var17, false, BattleKitType.PARTY_SPLIT, BattleKitType.ANY);
                        ArenaSelector.open(
                                var2,
                                var32,
                                var4x -> {
                                    if (!var27.isInFight()) {
                                        PartySplit var5x =
                                                new PartySplit(this.plugin, var27, var32);
                                        var5x.setArena(var4x);
                                        if (var5x.canStart()) {
                                            var5x.start();
                                            var2.closeInventory();
                                        } else {
                                            DefaultArena.sendNoArenasMessage(var2);
                                        }
                                    }
                                });
                    }
                } else if (var1.getInventory().getHolder() instanceof PartyVsBotsHolder) {
                    var1.setCancelled(true);
                    PartyVsBotsHolder var13 = (PartyVsBotsHolder) var1.getInventory().getHolder();
                    if (!var13.getParty().getOwner().equals(var2.getName())) {
                        return;
                    }
                    BattleKit var18 = BattleKit.getKit(var2, var1.getCurrentItem(), false);
                    BattleKit var23 =
                            this.plugin.getPlayerKitsHandler().getPlayerKits(var2).getCustomKit();
                    if (var23 != null && var1.getCurrentItem().equals(var23.getIcon())) {
                        var18 = var23;
                    } else if (var18 == null) {
                        var2.sendMessage(
                                ChatColor.RED
                                        + "Error: invalid kit.. please try another kit and contact admins!");
                        return;
                    }
                    if ((var1.getClick() == ClickType.SHIFT_LEFT
                                    || var1.getClick() == ClickType.SHIFT_RIGHT)
                            && this.plugin
                                    .getConfiguration()
                                    .getBoolean("preview.shift-click-preview")) {
                        KitPreview.openPreview(var2, var18, this.plugin);
                        return;
                    }
                    BattleKit var28 =
                            RandomKitHelper.selectRandomKit(
                                    var18, false, BattleKitType.BOT_FIGHT, BattleKitType.ANY);
                    PartyVsBots var33 = new PartyVsBots(this.plugin, var13.getParty(), var28);
                    ArenaSelector.open(
                            var2,
                            var18,
                            var3x -> {
                                if (var13.getParty() != null) {
                                    var33.setArena(var3x);
                                    DifficultySelector.open(var2, var33);
                                }
                            });
                } else if (var1.getInventory().getHolder() instanceof PartyVsPartyHolder) {
                    var1.setCancelled(true);
                    PartyVsPartyHolder var14 = (PartyVsPartyHolder) var1.getInventory().getHolder();
                    if (!var14.getParty().getOwner().equals(var2.getName())) {
                        return;
                    }
                    Player var19 = Bukkit.getPlayer(var14.getParty2().getOwner());
                    Party var24 = Party.getParty(var19);
                    Party var29 = Party.getParty(var2);
                    if (var24 != null && !var24.isInFight() && !var29.isInFight()) {
                        BattleKit var34 = BattleKit.getKit(var2, var1.getCurrentItem(), false);
                        BattleKit var37 =
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var2)
                                        .getCustomKit();
                        if (var37 != null && var1.getCurrentItem().equals(var37.getIcon())) {
                            var34 = var37;
                        }
                        if (var34 == null) {
                            var2.sendMessage(
                                    ChatColor.RED
                                            + "Error: invalid kit, please try other kits and contact admins!");
                            return;
                        }
                        if ((var1.getClick() == ClickType.SHIFT_LEFT
                                        || var1.getClick() == ClickType.SHIFT_RIGHT)
                                && this.plugin
                                        .getConfiguration()
                                        .getBoolean("preview.shift-click-preview")) {
                            KitPreview.openPreview(var2, var37, this.plugin);
                            return;
                        }
                        BattleKit var38 =
                                RandomKitHelper.selectRandomKit(
                                        var34,
                                        false,
                                        BattleKitType.PARTY_VS_PARTY,
                                        BattleKitType.ANY);
                        sendPartyDuelRequest(var2, var29, var19, var24, var34, var38, this.plugin);
                    } else {
                        this.plugin.sendMessage(var2, "in-fight");
                    }
                }
            }
        }
    }
}
