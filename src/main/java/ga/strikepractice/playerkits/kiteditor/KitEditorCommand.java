package ga.strikepractice.playerkits.kiteditor;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.SerializableLocation;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class KitEditorCommand implements CommandExecutor {
    private final StrikePractice plugin;

    public KitEditorCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (args.length > 0 && (args[0].toLowerCase().contains("editing")
                    || args[0].toLowerCase().contains("place"))
                    && PermissionsManager.hasPermission(player, Permission.ADMIN)) {
                this.plugin.getConfiguration().set("editing-place",
                        new SerializableLocation(player.getLocation()).toString());
                this.plugin.saveConfig();
                player.sendMessage(ChatColor.GREEN + "You have set the new editing place!");
            }
            if (args.length > 0 && KitEditorManager.isEditing(player)) {
                if (args[0].equalsIgnoreCase("leave")) {
                    KitEditorManager.leaveEditor(player);
                    return true;
                }
                if (args[0].equalsIgnoreCase("save")) {
                    BattleKit kitEditing = KitEditorManager.getKitEditing(player);
                    ItemStack icon = kitEditing.getIcon().clone();
                    ItemMeta meta = icon.getItemMeta();
                    meta.setDisplayName(KitEditorGUI.getKitDisplayName(kitEditing, 1));
                    icon.setItemMeta(meta);
                    KitEditorManager.saveEditedKit(player, kitEditing, kitEditing.getName() + "-1", icon);
                    return true;
                }
                if (args[0].equalsIgnoreCase("reset")) {
                    KitEditorManager.resetKit(player);
                    return true;
                }
            }
            if (KitEditorManager.isEditing(player)) {
                this.plugin.sendMessage(player, "can-not-do-command");
            } else if (PvPEvent.isInEvent(player) || AbstractFight.getCurrentFight(player) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-match");
            } else if (Party.getParty(player) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-party");
            } else if (args.length > 0) {
                BattleKit kit = StrikePractice.getAPI().getKit(args[0]);
                if (kit != null && kit.isEditable()) {
                    KitEditorManager.startEditing(player, kit);
                } else {
                    this.plugin.getPlayerKitsHandler().openKitEditor(player);
                }
            } else {
                this.plugin.getPlayerKitsHandler().openKitEditor(player);
            }
        }
        return true;
    }
}
