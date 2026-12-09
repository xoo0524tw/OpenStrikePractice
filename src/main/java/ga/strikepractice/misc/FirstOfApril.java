package ga.strikepractice.misc;

import ga.strikepractice.utils.SoundManager;

import net.citizensnpcs.api.npc.NPC;

import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class FirstOfApril implements Listener {

    private static boolean active = false;

    public FirstOfApril() {
        active = true;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent var1) {
        try {
            if (var1.isCancelled()
                    && var1.getDamager() instanceof Player
                    && var1.getEntity() instanceof Player) {
                Player var2 = (Player) var1.getDamager();
                Location var3 = var1.getEntity().getLocation().add(0.0, 1.0, 0.0);
                var2.getWorld().playEffect(var3, Effect.HEART, 0);
                SoundManager.playSoundAt(var3, "CHICKEN_EGG_POP", 1.0F, 0.65F);
            }
        } catch (Error var4) {
        }
    }

    public static void applyChickenSkin(NPC var0) {
        if (active) {
            try {
                var0.data().set("player-skin-name", "Chicken");
            } catch (Exception var2) {
            }
        }
    }
}
