package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.Menu;
import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.event.inventory.ClickType;

public class BackAction extends StrikeAction {
    public BackAction(Menu menu, ClickType... clickTypes) {
        super(menu::goBack, clickTypes);
    }
}
