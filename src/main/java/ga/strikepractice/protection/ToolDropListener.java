package ga.strikepractice.protection;

import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;

public class ToolDropListener implements Listener {
    private final String[] toolTypeSuffixes = new String[] {"SWORD", "PICKAXE", "_AXE", "SPADE"};

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        if (!AbstractFight.isInFight(event.getPlayer())) {
            return;
        }

        Material type = event.getItemDrop().getItemStack().getType();
        if (type == Material.BOW) {
            event.setCancelled(true);
        } else {
            String itemType = ItemStackUtil.getItemTypeName(event.getItemDrop().getItemStack());
            for (String suffix : this.toolTypeSuffixes) {
                if (itemType.contains(suffix)) {
                    event.setCancelled(true);
                    break;
                }
            }
        }
    }
}
