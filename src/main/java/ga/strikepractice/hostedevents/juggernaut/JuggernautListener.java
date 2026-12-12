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

    public JuggernautListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player && event.getDamager() instanceof Player) {
            if (event.getEntity().hasMetadata("StrikePracticeJuggernaut")
                    && event.getDamager().hasMetadata("StrikePracticeJuggernaut")
                    && JuggernautCommand.juggernaut != null && !JuggernautCommand.juggernaut.getJuggernautName()
                    .equals(event.getEntity().getName()) && !JuggernautCommand.juggernaut.getJuggernautName()
                    .equals(event.getDamager().getName())) {
                event.setCancelled(true);
            }
        } else if (event.getEntity() instanceof Player && event.getDamager() instanceof Projectile) {
            Projectile projectile = (Projectile) event.getDamager();
            if (projectile.getShooter() != null && projectile.getShooter() instanceof Player
                    && ((Player) projectile.getShooter()).hasMetadata("StrikePracticeJuggernaut")
                    && JuggernautCommand.juggernaut != null && !JuggernautCommand.juggernaut.getJuggernautName()
                    .equals(event.getEntity().getName()) && !JuggernautCommand.juggernaut.getJuggernautName()
                    .equals(((Player) projectile.getShooter()).getName())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (JuggernautCommand.juggernaut == null) {
            return;
        }

        if (JuggernautCommand.juggernaut.getJuggernautName().equalsIgnoreCase(event.getPlayer().getName())) {
            JuggernautCommand.juggernaut.onJuggernautQuit();
        }
        if (event.getPlayer().hasMetadata("StrikePracticeJuggernaut")) {
            event.getPlayer().removeMetadata("StrikePracticeJuggernaut", this.plugin);
            this.plugin.clear(event.getPlayer(), true, true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        if (JuggernautCommand.juggernaut == null) {
            return;
        }

        Player entity = event.getEntity();
        if (JuggernautCommand.juggernaut.getJuggernautName() != null && JuggernautCommand.juggernaut
                .getJuggernautName().equalsIgnoreCase(entity.getName())) {
            event.getDrops().clear();
            if (entity.getKiller() != null && entity.getKiller() instanceof Player) {
                Player killer = entity.getKiller();
                JuggernautCommand.juggernaut.onJuggernautKilled(killer.getName());
            } else {
                JuggernautCommand.juggernaut.onJuggernautKilled("*unknown*");
            }
        } else if (entity.hasMetadata("StrikePracticeJuggernaut")) {
            entity.removeMetadata("StrikePracticeJuggernaut", this.plugin);
            event.getDrops().clear();
            this.plugin.clear(entity, true, true);
            StrikePractice.getInstance().sendMessage(event.getEntity(), "juggernaut-join-back");
            if (!StrikePractice.getInstance().getConfiguration().getBoolean("clickable-messages")) {
                return;
            }

            ClickableMessage.sendMessage(event.getEntity(), CommonUtil.translateColors(StrikePractice.getInstance()
                    .getConfiguration().getString("clickable-message")), "/juggernaut join");
        }
    }
}
