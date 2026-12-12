package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.NPCUtil;

import org.bukkit.entity.Arrow;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import java.util.ArrayList;
import java.util.List;

public class BowHealth implements Listener {
    private boolean allKits;
    private final StrikePractice plugin;
    private final List<String> kits = new ArrayList<>();

    public BowHealth(StrikePractice plugin) {
        this.plugin = plugin;
        String bowHealthKits = plugin.getConfiguration().getString("bow-health-kits").replace(" ", "");
        for (String materialName : bowHealthKits.split(",")) {
            if (materialName.equals("*")) {
                this.allKits = true;
                this.kits.clear();
                return;
            }
            this.kits.add(materialName.toLowerCase());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void DamageEvent(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Arrow)) {
            return;
        }

        Arrow arrow = (Arrow) event.getDamager();
        if (!(arrow.getShooter() instanceof Player && event.getEntity() instanceof Damageable)) {
            return;
        }

        arrow.getShooter();
        Player shooter = (Player) arrow.getShooter();
        Damageable damageable = (Damageable) event.getEntity();
        if (!(damageable instanceof Player)) {
            return;
        }

        Player player = (Player) damageable;
        double health = damageable.getHealth();
        double finalDamage = event.getFinalDamage();
        int damage = (int) (health - finalDamage);
        long hearts = Math.round(damage / 2.0);
        if (!(damage > 0 && shooter != player && this.checkKit(shooter))) {
            return;
        }

        String attackerName;
        if (this.plugin.getBotManager() != null) {
            attackerName = NPCUtil.getName(player);
        } else {
            attackerName = player.getName();
        }
        this.plugin.sendMessage(shooter, "bow-health-message",
                MapUtil.mapOf("<player>", attackerName, "<hp>", damage, "<hearts>", hearts));
    }

    private boolean checkKit(Player player) {
        if (this.allKits) {
            return true;
        }
        BattleKit currentKit = BattleKit.getCurrentKit(player);
        return currentKit != null && (this.kits.contains(currentKit.getName())
                || currentKit.getMergedEditor() != null && this.kits.contains(currentKit.getMergedEditor()));
    }
}
