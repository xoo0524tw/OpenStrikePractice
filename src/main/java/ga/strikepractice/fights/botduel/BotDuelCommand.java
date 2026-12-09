package ga.strikepractice.fights.botduel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.arenaselector.ArenaSelector;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.npc.DifficultySelector;
import ga.strikepractice.party.Party;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.utils.CommonUtilKt;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;

import kotlin.collections.ArraysKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Set;

public final class BotDuelCommand implements CommandExecutor, Listener {

    private final StrikePractice plugin;

    public BotDuelCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public final void onClick(InventoryClickEvent e) {
        if (e.getWhoClicked() instanceof Player) {
            HumanEntity var10000 = e.getWhoClicked();
            Intrinsics.checkNotNull(
                    var10000, "null cannot be cast to non-null type org.bukkit.entity.Player");
            Player var2 = (Player) var10000;
            InventoryHolder var3 = e.getInventory().getHolder();
            if (var3 instanceof BotDuelHolder) {
                String var10 = e.getView().getTitle();
                String var10001 = this.plugin.getConfiguration().getString("inventory-title");
                if (Intrinsics.areEqual(var10, CommonUtilKt.translateColors(var10001))) {
                    if (e.getClickedInventory() == null
                            || Intrinsics.areEqual(e.getClickedInventory(), var2.getInventory())) {
                        return;
                    }
                    if (ItemStackUtil.isValid(e.getCurrentItem())) {
                        e.setCancelled(true);
                        ItemMeta var11 = e.getCurrentItem().getItemMeta();
                        if ((var11 != null ? var11.hasDisplayName() : false)
                                && e.getSlot() == e.getInventory().getSize() - 1) {
                            Boolean var12 =
                                    this.plugin
                                            .getConfiguration()
                                            .getBoolean("kit-editor-in-kit-selector");
                            if (var12) {
                                this.plugin.getPlayerKitsHandler().openKitEditor(var2);
                                return;
                            }
                        }
                        BattleKit var4 = BattleKit.getKit(var2, e.getCurrentItem(), false);
                        BattleKit var5 =
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var2)
                                        .getCustomKit();
                        if (var5 != null) {
                            String var13;
                            label61:
                            {
                                var13 = var5.getName();
                                ItemStack var15 = e.getCurrentItem();
                                if (var15 != null) {
                                    ItemMeta var16 = var15.getItemMeta();
                                    if (var16 != null) {
                                        var10001 = var16.getDisplayName();
                                        break label61;
                                    }
                                }
                                var10001 = null;
                            }
                            if (Intrinsics.areEqual(var13, var10001)) {
                                var4 = var5;
                            }
                        }
                        if (var4 == null) {
                            var2.sendMessage(
                                    ChatColor.RED.toString()
                                            + "Error: invalid kit.. please try another kit and contact admins!");
                            return;
                        }
                        if (e.getClick() == ClickType.SHIFT_LEFT
                                || e.getClick() == ClickType.SHIFT_RIGHT) {
                            Boolean var14 =
                                    this.plugin
                                            .getConfiguration()
                                            .getBoolean("preview.shift-click-preview");
                            if (var14) {
                                KitPreview.openPreview(var2, var4, this.plugin);
                                return;
                            }
                        }
                        int var6 = ((BotDuelHolder) var3).getRounds();
                        BattleKitType[] var8 =
                                new BattleKitType[] {BattleKitType.BOT_FIGHT, BattleKitType.ANY};
                        BattleKit var7 = RandomKitHelper.selectRandomKit(var4, false, var8);
                        BotDuel var9 = new BotDuel(this.plugin, var2, var7);
                        if (var6 > 0) {
                            var9.setBestOf(new BestOf(var6));
                        }
                        ArenaSelector.open(
                                var2,
                                var7,
                                var2x ->
                                        BotDuelCommand.selectArenaAndOpenDifficulty(
                                                var9, var2, var2x));
                    }
                }
            }
        }
    }

    public boolean onCommand(CommandSender p, Command cmd, String label, String[] args) {
        if (!(p instanceof Player)) {
            return true;
        }
        if (PvPEvent.isInEvent((Player) p) || AbstractFight.getCurrentFight((Player) p) != null) {
            this.plugin.sendMessage(p, "you-can-not-duel-now");
            return true;
        }
        if (Party.getParty((Player) p) != null) {
            this.plugin.sendMessage(p, "can-not-do-while-in-party");
            return true;
        }
        if (!this.plugin.citizens) {
            p.sendMessage(
                    ChatColor.RED.toString()
                            + "Bot fights are disabled because Citizens plugin is not installed!");
            return true;
        }
        String var10000 = (String) ArraysKt.getOrNull(args, 0);
        Integer var5 = var10000 != null ? StringsKt.toIntOrNull(var10000) : null;
        BattleKit var6 = null;
        SPDebugger.Companion var7 = SPDebugger.Companion;
        SPDebugger.debug("Custom rounds in /botduel command: " + var5);
        label118:
        {
            if (args.length > 1) {
                var6 = StrikePractice.getAPI().getKit(args[1]);
                SPDebugger.debug(
                        "Kit in /botduel command: " + (var6 != null ? var6.getName() : null));
                boolean var26;
                label89:
                {
                    if (var6 != null) {
                        Set var25 = var6.getKitTypes();
                        if (var25 != null) {
                            var26 = var25.contains(BattleKitType.BOT_FIGHT);
                            break label89;
                        }
                    }
                    var26 = false;
                }
                if (var26) {
                    break label118;
                }
                boolean var28;
                label83:
                {
                    if (var6 != null) {
                        Set var27 = var6.getKitTypes();
                        if (var27 != null) {
                            var28 = var27.contains(BattleKitType.ANY);
                            break label83;
                        }
                    }
                    var28 = false;
                }
                if (var28) {
                    break label118;
                }
            }
            this.plugin.practiceUtils.openKitSelector(
                    (Player) p,
                    new BotDuelHolder(var5 != null ? var5 : -1),
                    BattleKitType.BOT_FIGHT);
            return true;
        }
        BattleKitType[] var17 = new BattleKitType[] {BattleKitType.BOT_FIGHT, BattleKitType.ANY};
        BattleKit var15 = RandomKitHelper.selectRandomKit(var6, false, var17);
        BotDuel var18 = new BotDuel(this.plugin, (Player) p, var15);
        if (var5 != null && var5 > 0) {
            var18.setBestOf(new BestOf(var5));
        }
        ArenaSelector.open(
                (Player) p,
                var15,
                var2x -> BotDuelCommand.selectArenaAndOpenDifficulty(var18, p, var2x));
        return true;
    }

    private static final void selectArenaAndOpenDifficulty(
            BotDuel $botDuel, Player $p, Arena var2) {
        $botDuel.setArena(var2);
        DifficultySelector.open($p, $botDuel);
    }

    private static final void selectArenaAndOpenDifficulty(
            BotDuel $botDuel, CommandSender $p, Arena var2) {
        $botDuel.setArena(var2);
        DifficultySelector.open((Player) $p, $botDuel);
    }
}
