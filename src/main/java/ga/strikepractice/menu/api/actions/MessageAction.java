package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.StrikeAction;
import ga.strikepractice.utils.CommonUtil;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class MessageAction extends StrikeAction {
    public MessageAction(Player player, String message, ClickType... clickTypes) {
        super(() -> player.sendMessage(CommonUtil.translateColors(message)), clickTypes);
    }
}
