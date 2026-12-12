package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LastInteractListener implements Listener {
    private static final Map<UUID, Long> lastInteractTimestamps = new ConcurrentHashMap<>();

    @EventHandler
    public void onComsume(PlayerItemConsumeEvent event) {
        lastInteractTimestamps.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.RIGHT_CLICK_AIR) {
            lastInteractTimestamps.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastInteractTimestamps.remove(event.getPlayer().getUniqueId());
    }

    public static boolean hasInteractedRecently(UUID playerId, long now) {
        return lastInteractTimestamps.containsKey(playerId)
                ? lastInteractTimestamps.get(playerId) + now > System.currentTimeMillis()
                : StrikePractice.performanceMode;
    }
}
