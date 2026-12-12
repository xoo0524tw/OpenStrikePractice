package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class ChatAction extends StrikeAction {
    public ChatAction(Player player, String message, ClickType... clickTypes) {
        super(() -> player.chat(message), clickTypes);
    }
}
