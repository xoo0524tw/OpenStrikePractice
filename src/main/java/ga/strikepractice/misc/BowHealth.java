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

    public BowHealth(StrikePractice var1) {
        this.plugin = var1;
        String var2 = var1.getConfiguration().getString("bow-health-kits").replace(" ", "");
        for (String var6 : var2.split(",")) {
            if (var6.equals("*")) {
                this.allKits = true;
                this.kits.clear();
                return;
            }
            this.kits.add(var6.toLowerCase());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void DamageEvent(EntityDamageByEntityEvent var1) {
        if (var1.getDamager() instanceof Arrow) {
            Arrow var2 = (Arrow) var1.getDamager();
            if (var2.getShooter() instanceof Player && var1.getEntity() instanceof Damageable) {
                var2.getShooter();
                Player var3 = (Player) var2.getShooter();
                Damageable var4 = (Damageable) var1.getEntity();
                if (var4 instanceof Player) {
                    Player var5 = (Player) var4;
                    double var6 = var4.getHealth();
                    double var8 = var1.getFinalDamage();
                    int var10 = (int) (var6 - var8);
                    long var11 = Math.round(var10 / 2.0);
                    if (var10 > 0 && var3 != var5 && this.checkKit(var3)) {
                        String var13;
                        if (this.plugin.getBotManager() != null) {
                            var13 = NPCUtil.getName(var5);
                        } else {
                            var13 = var5.getName();
                        }
                        this.plugin.sendMessage(
                                var3,
                                "bow-health-message",
                                MapUtil.mapOf("<player>", var13, "<hp>", var10, "<hearts>", var11));
                    }
                }
            }
        }
    }

    private boolean checkKit(Player var1) {
        if (this.allKits) {
            return true;
        }
        BattleKit var2 = BattleKit.getCurrentKit(var1);
        return var2 != null
                && (this.kits.contains(var2.getName())
                        || var2.getMergedEditor() != null
                                && this.kits.contains(var2.getMergedEditor()));
    }
}
