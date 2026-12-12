package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class CommandAction extends StrikeAction {
    public CommandAction(Player player, String command, ClickType... clickTypes) {
        super(() -> player.performCommand(command), clickTypes);
    }
}
