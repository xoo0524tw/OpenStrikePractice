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

    public StatsDeathListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFightDeath(FightDeathEvent var1) {
        if (var1.isFinalRound()) {
            Player var2 = var1.getPlayer();
            UUID var3 = var2.getUniqueId();
            Player var4 = var1.getKiller();
            if (Bukkit.getPlayer(var3) != null
                    && (var4 == null || Bukkit.getPlayer(var4.getUniqueId()) != null)) {
                if (var2.hasMetadata("StrikePracticeLastDeathTime")) {
                    MetadataValue var5 =
                            this.plugin.getMetadata(var2, "StrikePracticeLastDeathTime");
                    if (var5 != null
                            && var5.value() != null
                            && var5.asLong() + 200L > System.currentTimeMillis()) {
                        return;
                    }
                }
                var2.setMetadata(
                        "StrikePracticeLastDeathTime",
                        new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                var2.incrementStatistic(Statistic.DEATHS);
                DefaultPlayerStats.getStats(var3)
                        .setDeaths(DefaultPlayerStats.getStats(var3).getDeaths() + 1);
                if (var4 != null && var4.isOnline() && !var4.equals(var2)) {
                    DefaultPlayerStats.getStats(var4.getUniqueId())
                            .setKills(
                                    DefaultPlayerStats.getStats(var4.getUniqueId()).getKills() + 1);
                    var4.incrementStatistic(Statistic.PLAYER_KILLS);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent var1) {
        if (AbstractFight.getCurrentFight(var1.getEntity()) == null) {
            if (Bukkit.getPlayer(var1.getEntity().getUniqueId()) != null
                    && (var1.getEntity().getKiller() == null
                            || Bukkit.getPlayer(var1.getEntity().getKiller().getUniqueId())
                                    != null)) {
                if (var1.getEntity().hasMetadata("StrikePracticeLastDeathTime")) {
                    MetadataValue var2 =
                            this.plugin.getMetadata(
                                    var1.getEntity(), "StrikePracticeLastDeathTime");
                    if (var2 != null
                            && var2.value() != null
                            && var2.asLong() + 200L > System.currentTimeMillis()) {
                        return;
                    }
                }
                var1.getEntity()
                        .setMetadata(
                                "StrikePracticeLastDeathTime",
                                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                UUID var6 = var1.getEntity().getUniqueId();
                DefaultPlayerStats.getStats(var6)
                        .setDeaths(DefaultPlayerStats.getStats(var6).getDeaths() + 1);
                Player var3 = var1.getEntity().getKiller();
                if (var3 != null) {
                    if (var3.equals(var1.getEntity())) {
                        return;
                    }
                    if (var1.getEntity().getKiller() != null) {
                        Player var4 = var1.getEntity().getKiller();
                        if (Bukkit.getPlayer(var4.getUniqueId()) == null) {
                            return;
                        }
                        UUID var5 = var4.getUniqueId();
                        DefaultPlayerStats.getStats(var5)
                                .setKills(DefaultPlayerStats.getStats(var5).getKills() + 1);
                    } else if (var1.getEntity().getKiller() instanceof Projectile) {
                        Projectile var7 = (Projectile) var1.getEntity().getKiller();
                        if (var7.getShooter() instanceof Player) {
                            Player var8 = (Player) var7.getShooter();
                            DefaultPlayerStats.getStats(var8.getUniqueId())
                                    .setKills(
                                            DefaultPlayerStats.getStats(var8.getUniqueId())
                                                            .getKills()
                                                    + 1);
                        }
                    }
                }
            }
        }
    }
}
