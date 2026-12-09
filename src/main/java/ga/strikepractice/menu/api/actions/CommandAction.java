package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class CommandAction extends StrikeAction {
    public CommandAction(Player var1, String var2, ClickType... var3) {
        super(() -> var1.performCommand(var2), var3);
    }
}
