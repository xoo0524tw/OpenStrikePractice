package ga.strikepractice.menu.api.actions;

import ga.strikepractice.menu.api.StrikeAction;
import ga.strikepractice.utils.CommonUtil;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class MessageAction extends StrikeAction {
    public MessageAction(Player var1, String var2, ClickType... var3) {
        super(() -> var1.sendMessage(CommonUtil.translateColors(var2)), var3);
    }
}
