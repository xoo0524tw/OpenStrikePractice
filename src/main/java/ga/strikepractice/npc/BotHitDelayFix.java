package ga.strikepractice.npc;

import ga.strikepractice.battlekit.BattleKit;

import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BotHitDelayFix implements Listener {
    private static final long minHitDelay = 490L;

    private final Map<UUID, Long> lastHitTimestamps = new HashMap<>();

    @EventHandler(ignoreCancelled = true, priority = EventPriority.NORMAL)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof HumanEntity
                && Bukkit.getPlayer(event.getEntity().getUniqueId()) == null)) {
            return;
        }

        BattleKit kit = BattleKit.getCurrentKit(event.getEntity());
        if (!(kit == null || !kit.isCombo())) {
            return;
        }

        UUID playerId = event.getEntity().getUniqueId();
        if (this.lastHitTimestamps.containsKey(playerId)) {
            long lastHit = this.lastHitTimestamps.get(playerId);
            if (System.currentTimeMillis() - lastHit < 490L) {
                event.setCancelled(true);
                return;
            }
        }
        this.lastHitTimestamps.put(playerId, System.currentTimeMillis());
    }
}
