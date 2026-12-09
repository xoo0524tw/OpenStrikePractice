package ga.strikepractice.fights.duel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.arenaselector.ArenaSelector;
import ga.strikepractice.fights.requests.DuelRequest;
import ga.strikepractice.fights.requests.FightRequest;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.menu.impl.duel.DuelMenu;
import ga.strikepractice.party.Party;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.signgui.SignGUI;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;

public class DuelRequestSender implements CommandExecutor, Listener {

    private final StrikePractice plugin;

    public static final String cooldown = "StrikePracticeDuelCooldown";

    public DuelRequestSender(StrikePractice var1) {
        this.plugin = var1;
    }

    private boolean checkRequestCooldown(Player var1) {
        long var2 = this.plugin.getConfiguration().getLong("request-cooldown");
        if (var1.hasMetadata("StrikePracticeDuelCooldown")) {
            MetadataValue var4 = this.plugin.getMetadata(var1, "StrikePracticeDuelCooldown");
            if (var4 != null
                    && var4.value() != null
                    && var4.asLong() + var2 > System.currentTimeMillis()) {
                return false;
            }
        }
        var1.setMetadata(
                "StrikePracticeDuelCooldown",
                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
        return true;
    }

    private int getCooldownLeft(Player var1) {
        long var2 = this.plugin.getConfiguration().getLong("request-cooldown");
        if (var1.hasMetadata("StrikePracticeDuelCooldown")) {
            MetadataValue var4 = this.plugin.getMetadata(var1, "StrikePracticeDuelCooldown");
            if (var4 != null
                    && var4.value() != null
                    && var4.asLong() + var2 > System.currentTimeMillis()) {
                return (int) ((var4.asLong() + var2 - System.currentTimeMillis()) / 1000L);
            }
        }
        return 0;
    }

    @EventHandler
    public void onClick(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player) {
            if (var1.getClickedInventory() != null) {
                Player var2 = (Player) var1.getWhoClicked();
                if (var1.getView()
                        .getTitle()
                        .equals(
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("duel-inventory-pending")))) {
                    if (var1.getClickedInventory() == null
                            || var1.getClickedInventory().equals(var2.getInventory())) {
                        return;
                    }
                    if (ItemStackUtil.isValid(var1.getCurrentItem())) {
                        var1.setCancelled(true);
                        if (var1.getCurrentItem().getItemMeta().hasDisplayName()
                                && var1.getSlot() != var1.getInventory().getSize() - 1) {
                            String var3 =
                                    ChatColor.stripColor(
                                            var1.getCurrentItem().getItemMeta().getDisplayName());
                            if (var3.length() > 0) {
                                if (var2.getName().equals(var3)) {
                                    return;
                                }
                                Player var4 = Bukkit.getPlayer(var3);
                                if (var4 == null) {
                                    this.plugin.sendMessage(var2, "not-online");
                                    return;
                                }
                                if (PvPEvent.isInEvent(var4)
                                        || AbstractFight.isInFight(var4)
                                        || PvPEvent.isInEvent(var2)
                                        || AbstractFight.isInFight(var2)
                                        || KitEditorManager.isEditing(var2)
                                        || KitEditorManager.isEditing(var4)) {
                                    this.plugin.sendMessage(var2, "can-not-duel-that-player");
                                    return;
                                }
                                Collection var5 = FightRequest.getDuelRequestsForPlayer(var2);
                                for (DuelRequest var7 : (Iterable<DuelRequest>) (var5)) {
                                    if (!var7.hasExpired()
                                            && var7.getDueled().equals(var2.getName())) {
                                        Duel var8 = (Duel) var7.getFight();
                                        if (var8.getP1().equals(var4.getName())
                                                && var8.getP2().equals(var2.getName())
                                                && var8.getKit() != null) {
                                            if (this.plugin
                                                    .getSpectatorHandler()
                                                    .isSpectator(var2)) {
                                                this.plugin
                                                        .getSpectatorHandler()
                                                        .removeSpectator(var2, false);
                                            }
                                            if (this.plugin
                                                    .getSpectatorHandler()
                                                    .isSpectator(var4)) {
                                                this.plugin
                                                        .getSpectatorHandler()
                                                        .removeSpectator(var4, false);
                                            }
                                            var8.handleStart();
                                            if (var8.canStart()) {
                                                var5.remove(var7);
                                                var8.start();
                                                return;
                                            }
                                            DefaultArena.sendNoArenasMessage(var2);
                                            return;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (var1.getView()
                        .getTitle()
                        .equals(
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("duel-inventory-title")))) {
                    if (var1.getClickedInventory() != null
                            && var1.getClickedInventory().equals(var2.getInventory())) {
                        return;
                    }
                    if (ItemStackUtil.isValid(var1.getCurrentItem())) {
                        var1.setCancelled(true);
                    }
                    if (var1.getSlot() == 10) {
                        Inventory var11 =
                                Bukkit.createInventory(
                                        null,
                                        27,
                                        CommonUtil.translateColors(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("duel-inventory-pending")));
                        Collection var13 = FightRequest.getDuelRequestsForPlayer(var2);
                        ArrayList var15 = new ArrayList();
                        for (DuelRequest var19 : (Iterable<DuelRequest>) (var13)) {
                            if (!var19.hasExpired()
                                    && var19.getDueled().equals(var2.getName())
                                    && !var15.contains(var19.getDueler())
                                    && this.isAvailableForDuel(var19.getPlayerDueled())) {
                                Duel var21 = (Duel) var19.getFight();
                                var15.add(var19.getDueler());
                                ItemStack var9 =
                                        ItemStackUtil.createPlayerSkull(
                                                ChatColor.GOLD + var19.getDueler());
                                ArrayList var10 = new ArrayList();
                                var10.add(ChatColor.YELLOW + "Kit: " + var21.getKit());
                                var11.addItem(new ItemStack[] {var9});
                            }
                        }
                        var11.setItem(var11.getSize() - 1, KitPreview.createBackButton(var2));
                        var2.openInventory(var11);
                    } else if (var1.getSlot() == 13) {
                        SignGUI.open(
                                var2,
                                this.plugin.translateMessageLines(var2, "type-name", false, null),
                                var2x -> {
                                    if (var2x != null && var2x.length > 0) {
                                        String var3x = var2x[0].replace(" ", "");
                                        Player var4x = Bukkit.getPlayer(var3x);
                                        if (var4x != null) {
                                            if (var2.getName().equals(var4x.getName())) {
                                                var2.sendMessage("You cannot duel yourself.");
                                                return;
                                            }
                                            if (AbstractFight.isInFight(var4x)) {
                                                this.plugin.sendMessage(
                                                        var2, "can-not-duel-that-player");
                                            } else if (PlayerSettings.getPlayerSettings(var4x)
                                                    .isDuelRequestsDisabled()) {
                                                this.plugin.sendMessage(
                                                        var2,
                                                        "has-requests-disabled",
                                                        MapUtil.mapOf("<player>", var4x.getName()));
                                            } else {
                                                Duel var5x = new Duel(this.plugin, var2, var4x);
                                                this.plugin.practiceUtils.openKitSelector(
                                                        var2,
                                                        new DuelArenaHolder(var2, var5x),
                                                        BattleKitType.DUEL);
                                            }
                                        } else {
                                            this.plugin.sendMessage(var2, "not-online");
                                        }
                                    }
                                });
                    } else if (var1.getSlot() == 16) {
                        if (PlayerSettings.getPlayerSettings(var2).isDuelRequestsDisabled()) {
                            PlayerSettings.getPlayerSettings(var2).setDuelRequestsDisabled(false);
                            this.plugin.sendMessage(var2, "duel-requests-on");
                        } else {
                            PlayerSettings.getPlayerSettings(var2).setDuelRequestsDisabled(true);
                            this.plugin.sendMessage(var2, "duel-requests-off");
                        }
                        this.updateToggleItem(var2, var1.getInventory());
                    }
                } else if (var1.getInventory().getHolder() instanceof DuelArenaHolder
                        && ((DuelArenaHolder) var1.getInventory().getHolder())
                                .getPlayerUuid()
                                .equals(var2.getUniqueId())
                        && var1.getView()
                                .getTitle()
                                .equals(
                                        CommonUtil.translateColors(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("inventory-title")))) {
                    if (var1.getClickedInventory().equals(var2.getInventory())) {
                        return;
                    }
                    if (ItemStackUtil.isValid(var1.getCurrentItem())) {
                        var1.setCancelled(true);
                        if (var1.getCurrentItem().getItemMeta().hasDisplayName()
                                && var1.getSlot() == var1.getInventory().getSize() - 1
                                && this.plugin
                                        .getConfiguration()
                                        .getBoolean("kit-editor-in-kit-selector")) {
                            this.plugin.getPlayerKitsHandler().openKitEditor(var2);
                            return;
                        }
                        BattleKit var12 = BattleKit.getKit(var2, var1.getCurrentItem(), false);
                        BattleKit var14 =
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var2)
                                        .getCustomKit();
                        if (var14 != null && var1.getCurrentItem().equals(var14.getIcon())) {
                            var12 = var14;
                        }
                        if (var12 == null) {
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
                            KitPreview.openPreview(var2, var12, this.plugin);
                            return;
                        }
                        DuelArenaHolder var16 = (DuelArenaHolder) var1.getInventory().getHolder();
                        Duel var18 = var16.getDuel();
                        BattleKit var20 =
                                RandomKitHelper.selectRandomKit(
                                        var12, false, BattleKitType.ANY, BattleKitType.DUEL);
                        var18.setKit(var20);
                        this.openArenaSelector(var2, var18);
                    }
                }
            }
        }
    }

    private void openArenaSelector(Player var1, Duel var2) {
        ArenaSelector.open(
                var1,
                var2.getKit(),
                var3 -> {
                    Player var4 = Bukkit.getPlayer(var2.getP2());
                    if (!var2.getP1().equals(var1.getName())
                            && !var2.getP2().equals(var1.getName())) {
                        var1.closeInventory();
                    } else if (var4 == null) {
                        this.plugin.sendMessage(var1, "not-online");
                        var1.closeInventory();
                    } else if (Party.getParty(var1) != null) {
                        this.plugin.sendMessage(var1, "can-not-do-while-in-party");
                        var1.closeInventory();
                    } else if (Party.getParty(var4) != null) {
                        this.plugin.sendMessage(var1, "can-not-do-while-in-party-other-player");
                        var1.closeInventory();
                    } else if (this.checkRequestCooldown(var1)) {
                        var2.setArena(var3);
                        FightRequest.addDuelRequest(var4, new DuelRequest(var1, var4, var2));
                        sendDuelRequestMessages(var1, var4, var2.getKit(), var3);
                        var1.closeInventory();
                    } else {
                        this.plugin.sendMessage(
                                var1,
                                "cooldown-message",
                                MapUtil.mapOf("<time>", this.getCooldownLeft(var1)));
                    }
                });
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if ("dueltoggle".equalsIgnoreCase(var3)
                    || "strikepractice:dueltoggle".equalsIgnoreCase(var3)) {
                this.toggleDuelRequests(var5);
                return true;
            }
            if (PvPEvent.isInEvent(var5) || AbstractFight.isInFight(var5)) {
                this.plugin.sendMessage(var5, "you-can-not-duel-now");
                return true;
            }
            if (Party.getParty(var5) != null) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-party");
            } else if (var4.length == 0) {
                if (this.plugin.getConfiguration().getBoolean("duel-inventory")) {
                    openDuelInventory(var5, this.plugin);
                } else {
                    var5.sendMessage(
                            ChatColor.YELLOW
                                    + "/duel <player> [rounds] || /duel accept <player> || /duel deny <player> || /duel toggle || /duel requests ");
                }
            } else if (var4[0].equals("toggle")) {
                this.toggleDuelRequests(var5);
            } else if (!var4[0].equals("requests") && !var4[0].equals("settings")) {
                if (var4[0].equalsIgnoreCase("deny") && var4.length >= 2) {
                    if (var5.getName().equals(var4[1])) {
                        return true;
                    }
                    Player var14 = Bukkit.getPlayer(var4[1]);
                    if (var14 == null) {
                        this.plugin.sendMessage(var5, "not-online");
                        return true;
                    }
                    Collection var16 = FightRequest.getDuelRequestsForPlayer(var5);
                    for (DuelRequest var20 : (Iterable<DuelRequest>) (var16)) {
                        if (!var20.hasExpired()
                                && var20.getDueled().equals(var5.getName())
                                && var20.getDueler().equals(var14.getName())) {
                            var16.remove(var20);
                            this.plugin.sendMessage(
                                    var5,
                                    "duel-request-denied.receiver",
                                    MapUtil.mapOf("<player>", var14.getName()));
                            this.plugin.sendMessage(
                                    var14,
                                    "duel-request-denied.sender",
                                    MapUtil.mapOf("<player>", var5.getName()));
                            return true;
                        }
                    }
                    this.plugin.sendMessage(var5, "has-not-dueled");
                    return true;
                }
                Player var6 = Bukkit.getPlayer(var4[0]);
                if (var6 != null) {
                    if (var5.getName().equals(var6.getName())) {
                        return true;
                    }
                    if (AbstractFight.isInFight(var6) || Party.getParty(var6) != null) {
                        this.plugin.sendMessage(var5, "can-not-duel-that-player");
                    } else if (PlayerSettings.getPlayerSettings(var6).isDuelRequestsDisabled()) {
                        this.plugin.sendMessage(
                                var5,
                                "has-requests-disabled",
                                MapUtil.mapOf("<player>", var6.getName()));
                    } else {
                        int var7 = 0;
                        try {
                            var7 = var4.length > 1 ? Integer.parseInt(var4[1]) : 0;
                        } catch (Exception var12) {
                        }
                        int var8 = this.plugin.getConfiguration().getInt("duel-max-rounds");
                        if (var7 <= var8 && var7 >= 0) {
                            if (this.plugin.getConfiguration().getBoolean("modern-kit-guis")) {
                                new DuelMenu(var5, var6, var7).openAsync();
                                return true;
                            }
                            Duel var9 = new Duel(this.plugin, var5, var6);
                            var9.setBestOf(new BestOf(var7));
                            if (var4.length > 2) {
                                BattleKit var10 = StrikePractice.getAPI().getKit(var4[2]);
                                if (var10 != null
                                        && !var10.isElo()
                                        && (var10.getKitTypes().contains(BattleKitType.DUEL)
                                                || var10.getKitTypes()
                                                        .contains(BattleKitType.ANY))) {
                                    BattleKit var11 =
                                            RandomKitHelper.selectRandomKit(
                                                    var10,
                                                    false,
                                                    BattleKitType.DUEL,
                                                    BattleKitType.ANY);
                                    var9.setKit(var11);
                                    this.openArenaSelector(var5, var9);
                                    return true;
                                }
                                var5.sendMessage(ChatColor.RED + "Invalid kit!");
                            }
                            this.plugin.practiceUtils.openKitSelector(
                                    var5, new DuelArenaHolder(var5, var9), BattleKitType.DUEL);
                        } else {
                            var5.sendMessage(
                                    ChatColor.YELLOW
                                            + "/duel <player> [rounds (1-"
                                            + var8
                                            + ")] [kit]");
                        }
                    }
                } else if (!var4[0].equalsIgnoreCase("accept")) {
                    this.plugin.sendMessage(var5, "not-online");
                }
            } else {
                openDuelInventory(var5, this.plugin);
            }
            if (var4.length >= 2 && var4[0].equalsIgnoreCase("accept")) {
                if (var5.getName().equals(var4[1])) {
                    return true;
                }
                Player var13 = Bukkit.getPlayer(var4[1]);
                if (var13 == null) {
                    this.plugin.sendMessage(var5, "not-online");
                    return true;
                }
                if (Party.getParty(var5) != null) {
                    this.plugin.sendMessage(var5, "can-not-do-while-in-party");
                    var5.closeInventory();
                    return true;
                }
                if (!this.isAvailableForDuel(var13)) {
                    this.plugin.sendMessage(var5, "can-not-duel-that-player");
                    return true;
                }
                Collection var15 = FightRequest.getDuelRequestsForPlayer(var5);
                for (DuelRequest var19 : (Iterable<DuelRequest>) (var15)) {
                    if (!var19.hasExpired()
                            && var19.getDueled().equals(var5.getName())
                            && var19.getDueler().equals(var13.getName())) {
                        Duel var21 = (Duel) var19.getFight();
                        if (this.plugin.getSpectatorHandler().isSpectator(var5)) {
                            this.plugin.getSpectatorHandler().removeSpectator(var5, false);
                        }
                        if (this.plugin.getSpectatorHandler().isSpectator(var13)) {
                            this.plugin.getSpectatorHandler().removeSpectator(var13, false);
                        }
                        var21.handleStart();
                        if (var21.getBestOf().getRounds() <= 1) {
                            var21.setBestOf(new BestOf(var21.getKit().getBestOf()));
                        }
                        if (var21.canStart()) {
                            var15.remove(var19);
                            var21.start();
                            return true;
                        }
                        DefaultArena.sendNoArenasMessage(var5);
                        return true;
                    }
                }
                this.plugin.sendMessage(var5, "has-not-dueled");
            }
        }
        return true;
    }

    private void toggleDuelRequests(Player var1) {
        if (PlayerSettings.getPlayerSettings(var1).isDuelRequestsDisabled()) {
            PlayerSettings.getPlayerSettings(var1).setDuelRequestsDisabled(false);
            this.plugin.sendMessage(var1, "duel-requests-on");
        } else {
            PlayerSettings.getPlayerSettings(var1).setDuelRequestsDisabled(true);
            this.plugin.sendMessage(var1, "duel-requests-off");
        }
    }

    private boolean isAvailableForDuel(Player var1) {
        return !PvPEvent.isInEvent(var1)
                && !AbstractFight.isInFight(var1)
                && !KitEditorManager.isEditing(var1);
    }

    public static void openDuelInventory(Player var0, StrikePractice var1) {
        Inventory var2 =
                Bukkit.createInventory(
                        null,
                        27,
                        CommonUtil.translateColors(
                                var1.getConfiguration().getString("duel-inventory-title")));
        var2.setItem(
                10,
                ItemStackUtil.createItem(
                        Material.BOOK,
                        CommonUtil.translateColors(
                                var1.getConfiguration().getString("duel-inventory-pending"))));
        var2.setItem(
                13,
                ItemStackUtil.createItem(
                        Material.SIGN,
                        CommonUtil.translateColors(
                                var1.getConfiguration().getString("duel-inventory-duel"))));
        if (PlayerSettings.getPlayerSettings(var0).isDuelRequestsDisabled()) {
            var2.setItem(
                    16,
                    ItemStackUtil.createItem(
                            Material.REDSTONE_TORCH_ON,
                            CommonUtil.translateColors(
                                    var1.getConfiguration()
                                            .getString("duel-inventory-toggle-disabled"))));
        } else {
            var2.setItem(
                    16,
                    ItemStackUtil.createItem(
                            Material.TORCH,
                            CommonUtil.translateColors(
                                    var1.getConfiguration()
                                            .getString("duel-inventory-toggle-enabled"))));
        }
        var2.setItem(var2.getSize() - 1, KitPreview.createBackButton(var0));
        var0.openInventory(var2);
    }

    private void updateToggleItem(Player var1, Inventory var2) {
        if (PlayerSettings.getPlayerSettings(var1).isDuelRequestsDisabled()) {
            var2.setItem(
                    16,
                    ItemStackUtil.createItem(
                            Material.REDSTONE_TORCH_ON,
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("duel-inventory-toggle-disabled"))));
        } else {
            var2.setItem(
                    16,
                    ItemStackUtil.createItem(
                            Material.TORCH,
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("duel-inventory-toggle-enabled"))));
        }
    }

    public static boolean sendDuelRequestMessages(
            Player var0, Player var1, BattleKit var2, Arena var3) {
        if (var0 != null && var1 != null && var2 != null) {
            StrikePractice var4 = StrikePractice.getInstance();
            var4.sendMessage(
                    var0,
                    "request-sent",
                    MapUtil.mapOf(
                            "<player>",
                            var0.getName(),
                            "<target>",
                            var1.getName(),
                            "<sender>",
                            var0.getName(),
                            "<kit>",
                            var2.getFancyName(),
                            "<arena>",
                            var3 == null ? "random" : var3.getDisplayName(),
                            "<combo>",
                            var2.isCombo(),
                            "<horse>",
                            var2.isHorse(),
                            "<bow>",
                            var2.isOnlyBow()));
            BattleKit var5 = var4.getPlayerKitsHandler().getPlayerKits(var0).getCustomKit();
            if (var5 != null && var5.getName().equals(var2.getName())) {
                UUID var6 = KitPreview.registerTempKit(var5);
                var4.sendMessage(
                        var1,
                        "wants-duel-with-custom-kit",
                        MapUtil.mapOf(
                                "<player>",
                                var0.getName(),
                                "<sender>",
                                var0.getName(),
                                "<target>",
                                var1.getName(),
                                "<kit>",
                                var2.getFancyName(),
                                "<arena>",
                                var3 == null ? "random" : var3.getDisplayName(),
                                "<combo>",
                                var2.isCombo(),
                                "<horse>",
                                var2.isHorse(),
                                "<bow>",
                                var2.isOnlyBow(),
                                "<inventoryid>",
                                var6));
            } else {
                var4.sendMessage(
                        var1,
                        "wants-duel",
                        MapUtil.mapOf(
                                "<player>",
                                var0.getName(),
                                "<sender>",
                                var0.getName(),
                                "<target>",
                                var1.getName(),
                                "<kit>",
                                var2.getFancyName(),
                                "<arena>",
                                var3 == null ? "random" : var3.getDisplayName(),
                                "<combo>",
                                var2.isCombo(),
                                "<horse>",
                                var2.isHorse(),
                                "<bow>",
                                var2.isOnlyBow()));
            }
            int var7 = getDuelRounds(var1, var0, var2);
            if (var7 > 1) {
                var4.sendMessage(var1, "bestof-duel-request", MapUtil.mapOf("<rounds>", var7));
                var4.sendMessage(var0, "bestof-duel-request", MapUtil.mapOf("<rounds>", var7));
            }
            return true;
        } else {
            return false;
        }
    }

    private static int getDuelRounds(Player var0, Player var1, BattleKit var2) {
        Duel var3 = findPendingDuel(var0, var1);
        return var3 != null && var3.getBestOf() != null
                ? var3.getBestOf().getRounds()
                : var2.getBestOf();
    }

    private static Duel findPendingDuel(Player var0, Player var1) {
        for (DuelRequest var4 : FightRequest.getDuelRequestsForPlayer(var0)) {
            if (!var4.hasExpired() && var4.getDueled().equals(var0.getName())) {
                Duel var5 = (Duel) var4.getFight();
                if (var5.getP1().equals(var1.getName())
                        && var5.getP2().equals(var0.getName())
                        && var5.getKit() != null) {
                    return var5;
                }
            }
        }
        return null;
    }
}
