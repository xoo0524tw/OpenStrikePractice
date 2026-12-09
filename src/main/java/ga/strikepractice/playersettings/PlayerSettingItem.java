package ga.strikepractice.playersettings;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public interface PlayerSettingItem {

    void onClick(Player var1);

    ItemStack getItem(Player var1);

    int getSlot();

    boolean isAdminOnly();
}
