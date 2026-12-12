package ga.strikepractice.menu.api.actions;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class LanguageAction extends StrikeAction {
    public LanguageAction(StrikePractice plugin, Player player, String messageKey, ClickType... clickTypes) {
        super(() -> plugin.sendMessage(player, messageKey), clickTypes);
    }
}
