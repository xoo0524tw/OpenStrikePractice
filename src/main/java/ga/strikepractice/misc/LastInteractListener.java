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
    public void onComsume(PlayerItemConsumeEvent var1) {
        lastInteractTimestamps.put(var1.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent var1) {
        if (var1.getAction() == Action.RIGHT_CLICK_AIR) {
            lastInteractTimestamps.put(var1.getPlayer().getUniqueId(), System.currentTimeMillis());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        lastInteractTimestamps.remove(var1.getPlayer().getUniqueId());
    }

    public static boolean hasInteractedRecently(UUID var0, long var1) {
        return lastInteractTimestamps.containsKey(var0)
                ? lastInteractTimestamps.get(var0) + var1 > System.currentTimeMillis()
                : StrikePractice.performanceMode;
    }
}
