package ga.strikepractice.menu;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.menu.api.Menu;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class MenuManager implements Listener {
    private final StrikePractice plugin;

    private final Map<String, FileConfiguration> menuConfigs = new ConcurrentHashMap<>();

    public MenuManager(StrikePractice plugin) {
        this.plugin = plugin;
        for (String menuName : new String[] {
            "unranked-queue.yml", "ranked-queue.yml", "premium-queue.yml",
                    "party2v2-queue.yml", "party2v2ranked-queue.yml", "kit-preview.yml",
                    "duel/kit-selector.yml", "duel/arena-selector.yml"
        }) {
            this.do_(menuName);
        }
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                Menu menu = this.as(player);
                if (menu != null && menu.refreshable()) {
                    menu.refresh();
                }
            }
        },
        10L, 10L);
    }

    public Menu as(Player player) {
        InventoryView inventoryView = player.getOpenInventory();
        if (inventoryView == null) {
            return null;
        }
        Inventory topInventory = inventoryView.getTopInventory();
        if (topInventory == null) {
            return null;
        }
        try {
            InventoryHolder inventoryHolder = topInventory.getHolder();
            if (inventoryHolder instanceof Menu) {
                return (Menu) inventoryHolder;
            }
        } catch (Throwable ignored) {
            SPDebugger.debug("Failed to get InventoryHolder for " + player.getName());
        }
        return null;
    }

    public FileConfiguration do_(String menuName) {
        if (this.menuConfigs.containsKey(menuName)) {
            return this.menuConfigs.get(menuName);
        }
        String menuPath = "menus/" + menuName;
        File file = new File(this.plugin.getDataFolder(), menuPath);
        if (!file.exists()) {
            this.plugin.saveResource(menuPath, false);
        }
        this.menuConfigs.put(menuName, YamlConfiguration.loadConfiguration(file));
        return this.do_(menuName);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory clickedInventory = event.getClickedInventory();
        if (clickedInventory == null) {
            return;
        }

        InventoryHolder inventoryHolder = clickedInventory.getHolder();
        if (!(inventoryHolder instanceof Menu)) {
            return;
        }

        Menu menu = (Menu) inventoryHolder;
        try {
            event.setCancelled(menu.handleClick(event.getSlot(), event.getClick()));
        } catch (Throwable failure) {
            event.setCancelled(true);
            this.plugin.getLogger().log(Level.SEVERE,
                    "An error happened while handling a menu with the title: " + menu.getTitle(), failure);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Inventory inventory = event.getInventory();
        if (inventory == null) {
            return;
        }

        InventoryHolder inventoryHolder = inventory.getHolder();
        if (inventoryHolder instanceof Menu) {
            Menu menu = (Menu) inventoryHolder;
            menu.onClose();
        }
    }
}
