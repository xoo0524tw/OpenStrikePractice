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
    public void onDamage(EntityDamageEvent var1) {
        if (var1.getEntity() instanceof HumanEntity
                && Bukkit.getPlayer(var1.getEntity().getUniqueId()) == null) {
            BattleKit var2 = BattleKit.getCurrentKit(var1.getEntity());
            if (var2 == null || !var2.isCombo()) {
                UUID var3 = var1.getEntity().getUniqueId();
                if (this.lastHitTimestamps.containsKey(var3)) {
                    long var4 = this.lastHitTimestamps.get(var3);
                    if (System.currentTimeMillis() - var4 < 490L) {
                        var1.setCancelled(true);
                        return;
                    }
                }
                this.lastHitTimestamps.put(var3, System.currentTimeMillis());
            }
        }
    }
}
