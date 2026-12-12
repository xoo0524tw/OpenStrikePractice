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
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        try {
            if (event.isCancelled() && event.getDamager() instanceof Player
                    && event.getEntity() instanceof Player) {
                Player attacker = (Player) event.getDamager();
                Location location = event.getEntity().getLocation().add(0.0, 1.0, 0.0);
                attacker.getWorld().playEffect(location, Effect.HEART, 0);
                SoundManager.playSoundAt(location, "CHICKEN_EGG_POP", 1.0F, 0.65F);
            }
        } catch (Error ignored) {
        }
    }

    public static void applyChickenSkin(NPC npc) {
        if (active) {
            try {
                npc.data().set("player-skin-name", "Chicken");
            } catch (Exception ignored) {
            }
        }
    }
}
