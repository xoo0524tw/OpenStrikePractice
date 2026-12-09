package ga.strikepractice.misc;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;

public class ToggleSprintFix implements Listener {
    @EventHandler(ignoreCancelled = true)
    public void onWorldChange(PlayerChangedWorldEvent var1) {
        var1.getPlayer().setSprinting(true);
    }
}
