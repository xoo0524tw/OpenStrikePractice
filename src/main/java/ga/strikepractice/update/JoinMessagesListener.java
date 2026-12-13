package ga.strikepractice.update;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class JoinMessagesListener implements Listener {
    @EventHandler
    public final void onPlayerJoin(PlayerJoinEvent event) {
        checkNotNullParameter(event, "event");
        JoinMessages.Companion companion = JoinMessages.Companion;
        Player player = event.getPlayer();
        companion.sendToPlayer(player);
    }
}
