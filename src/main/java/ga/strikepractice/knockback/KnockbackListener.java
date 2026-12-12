package ga.strikepractice.knockback;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.util.Vector;

public class KnockbackListener implements Listener {
    private final StrikePractice plugin;

    public KnockbackListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player && event.getEntity() instanceof Player)) {
            return;
        }

        Player entity = (Player) event.getEntity();
        if (entity.getNoDamageTicks() > entity.getMaximumNoDamageTicks() / 2.0) {
            return;
        }
        BattleKit currentKit = BattleKit.getCurrentKit(entity);
        if (this.plugin.getKnockbackManager().isOnlyCombo() && (currentKit == null || !currentKit.isCombo())) {
            return;
        }
        KnockbackValues knockbackValues = this.plugin.getKnockbackManager().getKnockback(currentKit);
        double airHorizontal = entity.getLocation().getY() % 1.0 == 0.0 ? knockbackValues.getHorizontal()
                : knockbackValues.getAirHorizontal();
        double airVertical = entity.getLocation().getY() % 1.0 == 0.0 ? knockbackValues.getVertical()
                : knockbackValues.getAirVertical();
        Player attacker = (Player) event.getDamager();
        double sprintMultiplier = attacker.isSprinting() ? 0.8 : 0.5;
        double enchantmentLevel = attacker.getItemInHand() == null ? 0.0
                : attacker.getItemInHand().getEnchantmentLevel(Enchantment.KNOCKBACK) * 0.2;
        double groundMultiplier = entity.isOnGround() ? 1.0 : 0.5;
        Vector vector = entity.getLocation().toVector().subtract(attacker.getLocation().toVector()).normalize();
        vector.setX((vector.getX() * sprintMultiplier + enchantmentLevel) * airHorizontal);
        vector.setY(0.35 * groundMultiplier * airVertical);
        vector.setZ((vector.getZ() * sprintMultiplier + enchantmentLevel) * airHorizontal);
        this.plugin.getNMSProvider().getAccess().sendKnockback(entity, vector.getX(), vector.getY(), vector.getZ());
    }

    @EventHandler
    public void onKnockback(PlayerVelocityEvent event) {
        Player player = event.getPlayer();
        EntityDamageEvent otherEvent = player.getLastDamageCause();
        if (!(otherEvent != null && otherEvent instanceof EntityDamageByEntityEvent)) {
            return;
        }

        EntityDamageByEntityEvent damageEvent = (EntityDamageByEntityEvent) otherEvent;
        if (!(damageEvent.getDamager() instanceof Player)) {
            return;
        }

        if (this.plugin.getKnockbackManager().isOnlyCombo()) {
            BattleKit currentKit = BattleKit.getCurrentKit(player);
            if (currentKit != null && currentKit.isCombo()) {
                event.setCancelled(true);
            }
        } else {
            event.setCancelled(true);
        }
    }
}
