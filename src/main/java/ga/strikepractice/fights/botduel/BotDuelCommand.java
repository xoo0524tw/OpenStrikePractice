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

import java.util.Objects;
import java.util.Set;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class BotDuelCommand implements CommandExecutor, Listener {
    private final StrikePractice plugin;

    public BotDuelCommand(StrikePractice plugin) {
        checkNotNullParameter(plugin, "plugin");
        this.plugin = plugin;
    }

    @EventHandler
    public final void onClick(InventoryClickEvent event) {
        checkNotNullParameter(event, "e");
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        HumanEntity humanEntity = event.getWhoClicked();
        Objects.requireNonNull(humanEntity, "null cannot be cast to non-null type org.bukkit.entity.Player");
        Player player = (Player) humanEntity;
        InventoryHolder inventoryHolder = event.getInventory().getHolder();
        if (!(inventoryHolder instanceof BotDuelHolder)) {
            return;
        }

        String title = event.getView().getTitle();
        String inventoryTitle = this.plugin.getConfiguration().getString("inventory-title");
        if (!Objects.equals(title, CommonUtilKt.translateColors(inventoryTitle))) {
            return;
        }

        if (event.getClickedInventory() == null
                || Objects.equals(event.getClickedInventory(), player.getInventory())) {
            return;
        }
        if (!ItemStackUtil.isValid(event.getCurrentItem())) {
            return;
        }

        event.setCancelled(true);
        ItemMeta meta = event.getCurrentItem().getItemMeta();
        if ((meta != null ? meta.hasDisplayName() : false) && event.getSlot() == event.getInventory().getSize() - 1) {
            Boolean kitEditorInKitSelector =
                    this.plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector");
            if (kitEditorInKitSelector) {
                this.plugin.getPlayerKitsHandler().openKitEditor(player);
                return;
            }
        }
        BattleKit kit = BattleKit.getKit(player, event.getCurrentItem(), false);
        BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(player).getCustomKit();
        if (customKit != null) {
            String kitName = customKit.getName();
            ItemStack clickedItem = event.getCurrentItem();
            ItemMeta clickedMeta = clickedItem == null ? null : clickedItem.getItemMeta();
            inventoryTitle = clickedMeta == null ? null : clickedMeta.getDisplayName();
            if (Objects.equals(kitName, inventoryTitle)) {
                kit = customKit;
            }
        }
        if (kit == null) {
            player.sendMessage(ChatColor.RED.toString()
                    + "Error: invalid kit.. please try another kit and contact admins!");
            return;
        }
        if (event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT) {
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

    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        checkNotNullParameter(sender, "p");
        checkNotNullParameter(cmd, "cmd");
        checkNotNullParameter(label, "label");
        checkNotNullParameter(args, "args");
        if (!(sender instanceof Player)) {
            return true;
        }
        if (PvPEvent.isInEvent((Player) sender) || AbstractFight.getCurrentFight((Player) sender) != null) {
            this.plugin.sendMessage(sender, "you-can-not-duel-now");
            return true;
        }
        if (Party.getParty((Player) sender) != null) {
            this.plugin.sendMessage(sender, "can-not-do-while-in-party");
            return true;
        }
        if (!this.plugin.citizens) {
            sender.sendMessage(ChatColor.RED.toString()
                    + "Bot fights are disabled because Citizens plugin is not installed!");
            return true;
        }
        Integer normalizedArgument = args.length == 0 || args[0] == null ? null : StringsKt.toIntOrNull(args[0]);
        BattleKit kit = null;
        SPDebugger.Companion.debug("Custom rounds in /botduel command: " + normalizedArgument);
        if (args.length > 1) {
            kit = StrikePractice.getAPI().getKit(args[1]);
            SPDebugger.debug("Kit in /botduel command: " + (kit != null ? kit.getName() : null));
        }
        if (!supportsKitType(kit, BattleKitType.BOT_FIGHT) && !supportsKitType(kit, BattleKitType.ANY)) {
            this.plugin.practiceUtils.openKitSelector((Player) sender,
                    new BotDuelHolder(normalizedArgument != null ? normalizedArgument : -1),
                    BattleKitType.BOT_FIGHT);
            return true;
        }
        BattleKitType[] battleKitTypes = new BattleKitType[] {BattleKitType.BOT_FIGHT, BattleKitType.ANY};
        BattleKit selectedKit = RandomKitHelper.selectRandomKit(kit, false, battleKitTypes);
        BotDuel botDuel = new BotDuel(this.plugin, (Player) sender, selectedKit);
        if (normalizedArgument != null && normalizedArgument > 0) {
            botDuel.setBestOf(new BestOf(normalizedArgument));
        }
        ArenaSelector.open((Player) sender, selectedKit,
                arena -> BotDuelCommand.selectArenaAndOpenDifficulty(botDuel, sender, arena));
        return true;
    }

    private static final void selectArenaAndOpenDifficulty(BotDuel botDuel, Player player, Arena arena) {
        checkNotNullParameter(botDuel, "$botDuel");
        checkNotNullParameter(player, "$p");
        botDuel.setArena(arena);
        DifficultySelector.open(player, botDuel);
    }

    private static final void selectArenaAndOpenDifficulty(BotDuel botDuel, CommandSender sender, Arena arena) {
        checkNotNullParameter(botDuel, "$botDuel");
        checkNotNullParameter(sender, "$p");
        botDuel.setArena(arena);
        DifficultySelector.open((Player) sender, botDuel);
    }

    private static boolean supportsKitType(BattleKit kit, BattleKitType type) {
        Set<?> types = kit == null ? null : kit.getKitTypes();
        return types != null && types.contains(type);
    }
}
