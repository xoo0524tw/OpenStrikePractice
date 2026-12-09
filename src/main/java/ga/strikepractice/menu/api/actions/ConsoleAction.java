package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.Bukkit;
import org.bukkit.event.inventory.ClickType;

public class ConsoleAction extends StrikeAction {
    public ConsoleAction(String var1, ClickType... var2) {
        super(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), var1), var2);
    }
}
