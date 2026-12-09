package ga.strikepractice.playersettings;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerSettingsInventoryListener implements Listener {
    @EventHandler
    public void onClick(InventoryClickEvent var1) {
        PlayerSettingsInventory.settingsInventory.executeClick(var1);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        PlayerSettingsInventory.settingsInventory.clickCooldowns.remove(
                var1.getPlayer().getUniqueId());
    }
}
