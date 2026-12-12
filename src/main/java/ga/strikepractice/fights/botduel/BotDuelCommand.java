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

    public BotDuelCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public final void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) {
            return;
        }

        HumanEntity humanEntity = e.getWhoClicked();
        Intrinsics.checkNotNull(humanEntity, "null cannot be cast to non-null type org.bukkit.entity.Player");
        Player player = (Player) humanEntity;
        InventoryHolder inventoryHolder = e.getInventory().getHolder();
        if (!(inventoryHolder instanceof BotDuelHolder)) {
            return;
        }

        String title = e.getView().getTitle();
        String inventoryTitle = this.plugin.getConfiguration().getString("inventory-title");
        if (!Intrinsics.areEqual(title, CommonUtilKt.translateColors(inventoryTitle))) {
            return;
        }

        if (e.getClickedInventory() == null
                || Intrinsics.areEqual(e.getClickedInventory(), player.getInventory())) {
            return;
        }
        if (!ItemStackUtil.isValid(e.getCurrentItem())) {
            return;
        }

        e.setCancelled(true);
        ItemMeta meta = e.getCurrentItem().getItemMeta();
        if ((meta != null ? meta.hasDisplayName() : false) && e.getSlot() == e.getInventory().getSize() - 1) {
            Boolean kitEditorInKitSelector =
                    this.plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector");
            if (kitEditorInKitSelector) {
                this.plugin.getPlayerKitsHandler().openKitEditor(player);
                return;
            }
        }
        BattleKit kit = BattleKit.getKit(player, e.getCurrentItem(), false);
        BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(player).getCustomKit();
        if (customKit != null) {
            String kitName;
            label61: {
                kitName = customKit.getName();
                ItemStack clickedItem = e.getCurrentItem();
                if (clickedItem != null) {
                    ItemMeta clickedMeta = clickedItem.getItemMeta();
                    if (clickedMeta != null) {
                        inventoryTitle = clickedMeta.getDisplayName();
                        break label61;
                    }
                }
                inventoryTitle = null;
            }
            if (Intrinsics.areEqual(kitName, inventoryTitle)) {
                kit = customKit;
            }
        }
        if (kit == null) {
            player.sendMessage(ChatColor.RED.toString()
                    + "Error: invalid kit.. please try another kit and contact admins!");
            return;
        }
        if (e.getClick() == ClickType.SHIFT_LEFT || e.getClick() == ClickType.SHIFT_RIGHT) {
            Boolean previewShiftClickPreview =
                    this.plugin.getConfiguration().getBoolean("preview.shift-click-preview");
            if (previewShiftClickPreview) {
                KitPreview.openPreview(player, kit, this.plugin);
                return;
            }
        }
        int rounds = ((BotDuelHolder) inventoryHolder).getRounds();
        BattleKitType[] battleKitTypes = new BattleKitType[] {BattleKitType.BOT_FIGHT, BattleKitType.ANY};
        BattleKit selectedKit = RandomKitHelper.selectRandomKit(kit, false, battleKitTypes);
        BotDuel botDuel = new BotDuel(this.plugin, player, selectedKit);
        if (rounds > 0) {
            botDuel.setBestOf(new BestOf(rounds));
        }
        ArenaSelector.open(player, selectedKit,
                arena -> BotDuelCommand.selectArenaAndOpenDifficulty(botDuel, player, arena));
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
            p.sendMessage(ChatColor.RED.toString()
                    + "Bot fights are disabled because Citizens plugin is not installed!");
            return true;
        }
        String argument = (String) ArraysKt.getOrNull(args, 0);
        Integer normalizedArgument = argument != null ? StringsKt.toIntOrNull(argument) : null;
        BattleKit kit = null;
        SPDebugger.Companion companion = SPDebugger.Companion;
        SPDebugger.debug("Custom rounds in /botduel command: " + normalizedArgument);
        label118: {
            if (args.length > 1) {
                kit = StrikePractice.getAPI().getKit(args[1]);
                SPDebugger.debug("Kit in /botduel command: " + (kit != null ? kit.getName() : null));
                boolean hasKitType;
                label89: {
                    if (kit != null) {
                        Set kitTypes = kit.getKitTypes();
                        if (kitTypes != null) {
                            hasKitType = kitTypes.contains(BattleKitType.BOT_FIGHT);
                            break label89;
                        }
                    }
                    hasKitType = false;
                }
                if (hasKitType) {
                    break label118;
                }
                boolean matchesType;
                label83: {
                    if (kit != null) {
                        Set kitTypes = kit.getKitTypes();
                        if (kitTypes != null) {
                            matchesType = kitTypes.contains(BattleKitType.ANY);
                            break label83;
                        }
                    }
                    matchesType = false;
                }
                if (matchesType) {
                    break label118;
                }
            }
            this.plugin.practiceUtils.openKitSelector((Player) p,
                    new BotDuelHolder(normalizedArgument != null ? normalizedArgument : -1),
                    BattleKitType.BOT_FIGHT);
            return true;
        }
        BattleKitType[] battleKitTypes = new BattleKitType[] {BattleKitType.BOT_FIGHT, BattleKitType.ANY};
        BattleKit selectedKit = RandomKitHelper.selectRandomKit(kit, false, battleKitTypes);
        BotDuel botDuel = new BotDuel(this.plugin, (Player) p, selectedKit);
        if (normalizedArgument != null && normalizedArgument > 0) {
            botDuel.setBestOf(new BestOf(normalizedArgument));
        }
        ArenaSelector.open((Player) p, selectedKit,
                arena -> BotDuelCommand.selectArenaAndOpenDifficulty(botDuel, p, arena));
        return true;
    }

    private static final void selectArenaAndOpenDifficulty(BotDuel $botDuel, Player $p, Arena arena) {
        $botDuel.setArena(arena);
        DifficultySelector.open($p, $botDuel);
    }

    private static final void selectArenaAndOpenDifficulty(BotDuel $botDuel, CommandSender $p, Arena arena) {
        $botDuel.setArena(arena);
        DifficultySelector.open((Player) $p, $botDuel);
    }
}
