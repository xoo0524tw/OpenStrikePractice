package ga.strikepractice.playersettings;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerSettingsInventoryListener implements Listener {
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        PlayerSettingsInventory.settingsInventory.executeClick(event);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        PlayerSettingsInventory.settingsInventory.clickCooldowns.remove(event.getPlayer().getUniqueId());
    }
}
