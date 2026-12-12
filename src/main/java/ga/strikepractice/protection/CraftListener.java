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
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        if (KitEditorManager.isEditing(whoClicked)) {
            event.setCancelled(true);
            return;
        }
        BattleKit currentKit = BattleKit.getCurrentKit(whoClicked);
        if (!(currentKit != null && !currentKit.isCraftingEnabled())) {
            return;
        }

        SPDebugger.debug("Crafting cancelled for player " + whoClicked.getName()
                + " (in fight, crafting not allowed by battle kit)");
        event.setCancelled(true);
    }
}
