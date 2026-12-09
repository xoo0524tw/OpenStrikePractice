package ga.strikepractice.update;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class JoinMessagesListener implements Listener {
    @EventHandler
    public final void onPlayerJoin(PlayerJoinEvent event) {
        JoinMessages.Companion var10000 = JoinMessages.Companion;
        Player var10001 = event.getPlayer();
        var10000.sendToPlayer(var10001);
    }
}
