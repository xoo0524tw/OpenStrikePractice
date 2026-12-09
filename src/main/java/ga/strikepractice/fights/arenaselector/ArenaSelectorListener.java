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
    public void onInventoryClick(InventoryClickEvent var1) {
        if (var1.getInventory() != null
                && var1.getCurrentItem() != null
                && var1.getCurrentItem().hasItemMeta()
                && var1.getCurrentItem().getItemMeta().hasDisplayName()
                && var1.getWhoClicked() instanceof Player
                && var1.getInventory().getHolder() != null) {
            if (var1.getInventory().getHolder() instanceof ArenaSelector) {
                var1.setCancelled(true);
                ArenaSelector var2 = (ArenaSelector) var1.getInventory().getHolder();
                ItemStack var3 = var1.getCurrentItem();
                ItemMeta var4 = var3.getItemMeta();
                String var5 = var4.getDisplayName();
                Player var6 = (Player) var1.getWhoClicked();
                BattleKit var7 = var2.getKit();
                Arena var8 = null;
                StrikePractice var9 = StrikePractice.getInstance();
                for (Arena var11 : var9.getArenasManager().getArenasForKit(var6, var7)) {
                    ItemStack var12 = var11.getIcon();
                    String var13 = var12.getItemMeta().getDisplayName();
                    if (var13.equals(var5)
                            && var3.getType() == var12.getType()
                            && var3.getDurability() == var12.getDurability()) {
                        var8 = var11;
                        break;
                    }
                }
                if (var8 == null) {
                    var8 = var9.getArenasManager().getRandomArenaForKit(var6, var7);
                }
                var2.getCallback().accept(var8);
            }
        }
    }
}
