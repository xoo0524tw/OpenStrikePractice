package ga.strikepractice.playersettings;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public interface PlayerSettingItem {
    void onClick(Player player);

    ItemStack getItem(Player player);

    int getSlot();

    boolean isAdminOnly();
}
