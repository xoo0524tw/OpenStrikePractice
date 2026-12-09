package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class ChatAction extends StrikeAction {
    public ChatAction(Player var1, String var2, ClickType... var3) {
        super(() -> var1.chat(var2), var3);
    }
}
