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

    public KnockbackListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent var1) {
        if (var1.getDamager() instanceof Player && var1.getEntity() instanceof Player) {
            Player var2 = (Player) var1.getEntity();
            if (var2.getNoDamageTicks() > var2.getMaximumNoDamageTicks() / 2.0) {
                return;
            }
            BattleKit var3 = BattleKit.getCurrentKit(var2);
            if (this.plugin.getKnockbackManager().isOnlyCombo()
                    && (var3 == null || !var3.isCombo())) {
                return;
            }
            KnockbackValues var4 = this.plugin.getKnockbackManager().getKnockback(var3);
            double var5 =
                    var2.getLocation().getY() % 1.0 == 0.0
                            ? var4.getHorizontal()
                            : var4.getAirHorizontal();
            double var7 =
                    var2.getLocation().getY() % 1.0 == 0.0
                            ? var4.getVertical()
                            : var4.getAirVertical();
            Player var9 = (Player) var1.getDamager();
            double var10 = var9.isSprinting() ? 0.8 : 0.5;
            double var12 =
                    var9.getItemInHand() == null
                            ? 0.0
                            : var9.getItemInHand().getEnchantmentLevel(Enchantment.KNOCKBACK) * 0.2;
            double var14 = var2.isOnGround() ? 1.0 : 0.5;
            Vector var16 =
                    var2.getLocation()
                            .toVector()
                            .subtract(var9.getLocation().toVector())
                            .normalize();
            var16.setX((var16.getX() * var10 + var12) * var5);
            var16.setY(0.35 * var14 * var7);
            var16.setZ((var16.getZ() * var10 + var12) * var5);
            this.plugin
                    .getNMSProvider()
                    .getAccess()
                    .sendKnockback(var2, var16.getX(), var16.getY(), var16.getZ());
        }
    }

    @EventHandler
    public void onKnockback(PlayerVelocityEvent var1) {
        Player var2 = var1.getPlayer();
        EntityDamageEvent var3 = var2.getLastDamageCause();
        if (var3 != null && var3 instanceof EntityDamageByEntityEvent) {
            EntityDamageByEntityEvent var4 = (EntityDamageByEntityEvent) var3;
            if (var4.getDamager() instanceof Player) {
                if (this.plugin.getKnockbackManager().isOnlyCombo()) {
                    BattleKit var5 = BattleKit.getCurrentKit(var2);
                    if (var5 != null && var5.isCombo()) {
                        var1.setCancelled(true);
                    }
                } else {
                    var1.setCancelled(true);
                }
            }
        }
    }
}
