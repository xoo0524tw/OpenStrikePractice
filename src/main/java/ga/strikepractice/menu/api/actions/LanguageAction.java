package ga.strikepractice.menu.api.actions;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class LanguageAction extends StrikeAction {
    public LanguageAction(StrikePractice var1, Player var2, String var3, ClickType... var4) {
        super(() -> var1.sendMessage(var2, var3), var4);
    }
}
