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
    public void onPlayerDropItem(PlayerDropItemEvent var1) {
        if (AbstractFight.isInFight(var1.getPlayer())) {
            Material var2 = var1.getItemDrop().getItemStack().getType();
            if (var2 == Material.BOW) {
                var1.setCancelled(true);
            } else {
                String var3 = ItemStackUtil.getItemTypeName(var1.getItemDrop().getItemStack());
                for (String var7 : this.toolTypeSuffixes) {
                    if (var3.contains(var7)) {
                        var1.setCancelled(true);
                        break;
                    }
                }
            }
        }
    }
}
