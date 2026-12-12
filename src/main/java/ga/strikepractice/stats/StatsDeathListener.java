package ga.strikepractice.stats;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.FightDeathEvent;
import ga.strikepractice.fights.AbstractFight;

import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

import java.util.UUID;

public class StatsDeathListener implements Listener {
    private static final String lastDeath = "StrikePracticeLastDeathTime";
    protected StrikePractice plugin;

    public StatsDeathListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFightDeath(FightDeathEvent event) {
        if (!event.isFinalRound()) {
            return;
        }

        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        Player killer = event.getKiller();
        if (!(Bukkit.getPlayer(playerId) != null
                && (killer == null || Bukkit.getPlayer(killer.getUniqueId()) != null))) {
            return;
        }

        if (player.hasMetadata("StrikePracticeLastDeathTime")) {
            MetadataValue metadataValue = this.plugin.getMetadata(player, "StrikePracticeLastDeathTime");
            if (metadataValue != null && metadataValue.value() != null
                    && metadataValue.asLong() + 200L > System.currentTimeMillis()) {
                return;
            }
        }
        player.setMetadata("StrikePracticeLastDeathTime",
                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
        player.incrementStatistic(Statistic.DEATHS);
        DefaultPlayerStats.getStats(playerId).setDeaths(DefaultPlayerStats.getStats(playerId).getDeaths() + 1);
        if (!(killer != null && killer.isOnline() && !killer.equals(player))) {
            return;
        }

        DefaultPlayerStats.getStats(killer.getUniqueId())
                .setKills(DefaultPlayerStats.getStats(killer.getUniqueId()).getKills() + 1);
        killer.incrementStatistic(Statistic.PLAYER_KILLS);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        if (AbstractFight.getCurrentFight(event.getEntity()) != null) {
            return;
        }

        if (!(Bukkit.getPlayer(event.getEntity().getUniqueId()) != null && (event.getEntity().getKiller() == null
                || Bukkit.getPlayer(event.getEntity().getKiller().getUniqueId()) != null))) {
            return;
        }

        if (event.getEntity().hasMetadata("StrikePracticeLastDeathTime")) {
            MetadataValue metadataValue = this.plugin.getMetadata(event.getEntity(), "StrikePracticeLastDeathTime");
            if (metadataValue != null && metadataValue.value() != null
                    && metadataValue.asLong() + 200L > System.currentTimeMillis()) {
                return;
            }
        }
        event.getEntity().setMetadata("StrikePracticeLastDeathTime",
                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
        UUID playerId = event.getEntity().getUniqueId();
        DefaultPlayerStats.getStats(playerId).setDeaths(DefaultPlayerStats.getStats(playerId).getDeaths() + 1);
        Player killer = event.getEntity().getKiller();
        if (killer == null) {
            return;
        }

        if (killer.equals(event.getEntity())) {
            return;
        }
        if (event.getEntity().getKiller() != null) {
            Player killerPlayer = event.getEntity().getKiller();
            if (Bukkit.getPlayer(killerPlayer.getUniqueId()) == null) {
                return;
            }
            UUID targetId = killerPlayer.getUniqueId();
            DefaultPlayerStats.getStats(targetId).setKills(DefaultPlayerStats.getStats(targetId).getKills() + 1);
        } else if (event.getEntity().getKiller() instanceof Projectile) {
            Projectile projectile = (Projectile) event.getEntity().getKiller();
            if (!(projectile.getShooter() instanceof Player)) {
                return;
            }

            Player shooter = (Player) projectile.getShooter();
            DefaultPlayerStats.getStats(shooter.getUniqueId())
                    .setKills(DefaultPlayerStats.getStats(shooter.getUniqueId()).getKills() + 1);
        }
    }
}
