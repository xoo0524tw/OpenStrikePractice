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

    public MenuManager(StrikePractice var1) {
        this.plugin = var1;
        for (String var5 :
                new String[] {
                    "unranked-queue.yml",
                    "ranked-queue.yml",
                    "premium-queue.yml",
                    "party2v2-queue.yml",
                    "party2v2ranked-queue.yml",
                    "kit-preview.yml",
                    "duel/kit-selector.yml",
                    "duel/arena-selector.yml"
                }) {
            this.do_(var5);
        }
        var1.getServer()
                .getScheduler()
                .runTaskTimerAsynchronously(
                        var1,
                        () -> {
                            for (Player var3 : var1.getServer().getOnlinePlayers()) {
                                Menu var4 = this.as(var3);
                                if (var4 != null && var4.refreshable()) {
                                    var4.refresh();
                                }
                            }
                        },
                        10L,
                        10L);
    }

    public Menu as(Player var1) {
        InventoryView var2 = var1.getOpenInventory();
        if (var2 == null) {
            return null;
        }
        Inventory var3 = var2.getTopInventory();
        if (var3 == null) {
            return null;
        }
        try {
            InventoryHolder var4 = var3.getHolder();
            if (var4 instanceof Menu) {
                return (Menu) var4;
            }
        } catch (Throwable var5) {
            SPDebugger.debug("Failed to get InventoryHolder for " + var1.getName());
        }
        return null;
    }

    public FileConfiguration do_(String var1) {
        if (this.menuConfigs.containsKey(var1)) {
            return this.menuConfigs.get(var1);
        }
        String var2 = "menus/" + var1;
        File var3 = new File(this.plugin.getDataFolder(), var2);
        if (!var3.exists()) {
            this.plugin.saveResource(var2, false);
        }
        this.menuConfigs.put(var1, YamlConfiguration.loadConfiguration(var3));
        return this.do_(var1);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent var1) {
        Inventory var2 = var1.getClickedInventory();
        if (var2 != null) {
            InventoryHolder var3 = var2.getHolder();
            if (var3 instanceof Menu) {
                Menu var4 = (Menu) var3;
                try {
                    var1.setCancelled(var4.handleClick(var1.getSlot(), var1.getClick()));
                } catch (Throwable var6) {
                    var1.setCancelled(true);
                    this.plugin
                            .getLogger()
                            .log(
                                    Level.SEVERE,
                                    "An error happened while handling a menu with the title: "
                                            + var4.getTitle(),
                                    var6);
                }
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent var1) {
        Inventory var2 = var1.getInventory();
        if (var2 != null) {
            InventoryHolder var3 = var2.getHolder();
            if (var3 instanceof Menu) {
                Menu var4 = (Menu) var3;
                var4.onClose();
            }
        }
    }
}
