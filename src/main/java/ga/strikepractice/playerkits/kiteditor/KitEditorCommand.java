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

    public KitEditorCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4.length > 0
                    && (var4[0].toLowerCase().contains("editing")
                            || var4[0].toLowerCase().contains("place"))
                    && PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                this.plugin
                        .getConfiguration()
                        .set(
                                "editing-place",
                                new SerializableLocation(var5.getLocation()).toString());
                this.plugin.saveConfig();
                var5.sendMessage(ChatColor.GREEN + "You have set the new editing place!");
            }
            if (var4.length > 0 && KitEditorManager.isEditing(var5)) {
                if (var4[0].equalsIgnoreCase("leave")) {
                    KitEditorManager.leaveEditor(var5);
                    return true;
                }
                if (var4[0].equalsIgnoreCase("save")) {
                    BattleKit var9 = KitEditorManager.getKitEditing(var5);
                    ItemStack var7 = var9.getIcon().clone();
                    ItemMeta var8 = var7.getItemMeta();
                    var8.setDisplayName(KitEditorGUI.getKitDisplayName(var9, 1));
                    var7.setItemMeta(var8);
                    KitEditorManager.saveEditedKit(var5, var9, var9.getName() + "-1", var7);
                    return true;
                }
                if (var4[0].equalsIgnoreCase("reset")) {
                    KitEditorManager.resetKit(var5);
                    return true;
                }
            }
            if (KitEditorManager.isEditing(var5)) {
                this.plugin.sendMessage(var5, "can-not-do-command");
            } else if (PvPEvent.isInEvent(var5) || AbstractFight.getCurrentFight(var5) != null) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-match");
            } else if (Party.getParty(var5) != null) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-party");
            } else if (var4.length > 0) {
                BattleKit var6 = StrikePractice.getAPI().getKit(var4[0]);
                if (var6 != null && var6.isEditable()) {
                    KitEditorManager.startEditing(var5, var6);
                } else {
                    this.plugin.getPlayerKitsHandler().openKitEditor(var5);
                }
            } else {
                this.plugin.getPlayerKitsHandler().openKitEditor(var5);
            }
        }
        return true;
    }
}
