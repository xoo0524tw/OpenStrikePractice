package ga.strikepractice.hostedevents.juggernaut;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.ClickableMessage;
import ga.strikepractice.utils.CommonUtil;

import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class JuggernautListener implements Listener {

    private final StrikePractice plugin;

    public JuggernautListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent var1) {
        if (var1.getEntity() instanceof Player && var1.getDamager() instanceof Player) {
            if (var1.getEntity().hasMetadata("StrikePracticeJuggernaut")
                    && var1.getDamager().hasMetadata("StrikePracticeJuggernaut")
                    && JuggernautCommand.juggernaut != null
                    && !JuggernautCommand.juggernaut
                            .getJuggernautName()
                            .equals(var1.getEntity().getName())
                    && !JuggernautCommand.juggernaut
                            .getJuggernautName()
                            .equals(var1.getDamager().getName())) {
                var1.setCancelled(true);
            }
        } else if (var1.getEntity() instanceof Player && var1.getDamager() instanceof Projectile) {
            Projectile var2 = (Projectile) var1.getDamager();
            if (var2.getShooter() != null
                    && var2.getShooter() instanceof Player
                    && ((Player) var2.getShooter()).hasMetadata("StrikePracticeJuggernaut")
                    && JuggernautCommand.juggernaut != null
                    && !JuggernautCommand.juggernaut
                            .getJuggernautName()
                            .equals(var1.getEntity().getName())
                    && !JuggernautCommand.juggernaut
                            .getJuggernautName()
                            .equals(((Player) var2.getShooter()).getName())) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        if (JuggernautCommand.juggernaut != null) {
            if (JuggernautCommand.juggernaut
                    .getJuggernautName()
                    .equalsIgnoreCase(var1.getPlayer().getName())) {
                JuggernautCommand.juggernaut.onJuggernautQuit();
            }
            if (var1.getPlayer().hasMetadata("StrikePracticeJuggernaut")) {
                var1.getPlayer().removeMetadata("StrikePracticeJuggernaut", this.plugin);
                this.plugin.clear(var1.getPlayer(), true, true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent var1) {
        if (JuggernautCommand.juggernaut != null) {
            Player var2 = var1.getEntity();
            if (JuggernautCommand.juggernaut.getJuggernautName() != null
                    && JuggernautCommand.juggernaut
                            .getJuggernautName()
                            .equalsIgnoreCase(var2.getName())) {
                var1.getDrops().clear();
                if (var2.getKiller() != null && var2.getKiller() instanceof Player) {
                    Player var3 = var2.getKiller();
                    JuggernautCommand.juggernaut.onJuggernautKilled(var3.getName());
                } else {
                    JuggernautCommand.juggernaut.onJuggernautKilled("*unknown*");
                }
            } else if (var2.hasMetadata("StrikePracticeJuggernaut")) {
                var2.removeMetadata("StrikePracticeJuggernaut", this.plugin);
                var1.getDrops().clear();
                this.plugin.clear(var2, true, true);
                StrikePractice.getInstance().sendMessage(var1.getEntity(), "juggernaut-join-back");
                if (StrikePractice.getInstance()
                        .getConfiguration()
                        .getBoolean("clickable-messages")) {
                    ClickableMessage.sendMessage(
                            var1.getEntity(),
                            CommonUtil.translateColors(
                                    StrikePractice.getInstance()
                                            .getConfiguration()
                                            .getString("clickable-message")),
                            "/juggernaut join");
                }
            }
        }
    }
}
