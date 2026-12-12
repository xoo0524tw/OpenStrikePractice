package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.Bukkit;
import org.bukkit.event.inventory.ClickType;

public class ConsoleAction extends StrikeAction {
    public ConsoleAction(String command, ClickType... clickTypes) {
        super(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command), clickTypes);
    }
}
