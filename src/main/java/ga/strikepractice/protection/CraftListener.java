package ga.strikepractice.protection;

import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;

public class CraftListener implements Listener {
    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent var1) {
        if (var1.getWhoClicked() instanceof Player) {
            Player var2 = (Player) var1.getWhoClicked();
            if (KitEditorManager.isEditing(var2)) {
                var1.setCancelled(true);
                return;
            }
            BattleKit var3 = BattleKit.getCurrentKit(var2);
            if (var3 != null && !var3.isCraftingEnabled()) {
                SPDebugger.debug(
                        "Crafting cancelled for player "
                                + var2.getName()
                                + " (in fight, crafting not allowed by battle kit)");
                var1.setCancelled(true);
            }
        }
    }
}
