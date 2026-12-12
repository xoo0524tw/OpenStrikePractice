package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class CloseAction extends StrikeAction {
    public CloseAction(Player player, ClickType... clickTypes) {
        super(player::closeInventory, clickTypes);
    }
}
