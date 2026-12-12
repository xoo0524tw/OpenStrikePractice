package ga.strikepractice.fights.arenaselector;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ArenaSelectorListener implements Listener {
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory() != null && event.getCurrentItem() != null
                && event.getCurrentItem().hasItemMeta() && event.getCurrentItem().getItemMeta().hasDisplayName()
                && event.getWhoClicked() instanceof Player && event.getInventory().getHolder() != null)) {
            return;
        }

        if (!(event.getInventory().getHolder() instanceof ArenaSelector)) {
            return;
        }

        event.setCancelled(true);
        ArenaSelector arenaSelector = (ArenaSelector) event.getInventory().getHolder();
        ItemStack clickedItem = event.getCurrentItem();
        ItemMeta meta = clickedItem.getItemMeta();
        String displayName = meta.getDisplayName();
        Player whoClicked = (Player) event.getWhoClicked();
        BattleKit kit = arenaSelector.getKit();
        Arena arena = null;
        StrikePractice plugin = StrikePractice.getInstance();
        for (Arena currentArena : plugin.getArenasManager().getArenasForKit(whoClicked, kit)) {
            ItemStack icon = currentArena.getIcon();
            String clickedName = icon.getItemMeta().getDisplayName();
            if (clickedName.equals(displayName) && clickedItem.getType() == icon.getType()
                    && clickedItem.getDurability() == icon.getDurability()) {
                arena = currentArena;
                break;
            }
        }
        if (arena == null) {
            arena = plugin.getArenasManager().getRandomArenaForKit(whoClicked, kit);
        }
        arenaSelector.getCallback().accept(arena);
    }
}
