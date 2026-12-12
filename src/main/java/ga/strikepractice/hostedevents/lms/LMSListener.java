package ga.strikepractice.hostedevents.lms;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.misc.FightStartEndCommands;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Iterator;
import java.util.UUID;

public class LMSListener implements Listener {
    private final StrikePractice plugin;

    public LMSListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        event.getPlayer().removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
        if (!(LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers() != null)) {
            return;
        }

        if (LMSCommand.lms.hasStarted() && LMSCommand.lms.getAlivePlayers().contains(event.getPlayer().getName())) {
            event.getPlayer().setHealth(0.0);
        }
        if (!LMSCommand.joined.contains(event.getPlayer().getName())) {
            return;
        }

        if (LMSCommand.lms != null && LMSCommand.lms.hasStarted()) {
            event.getPlayer().setHealth(0.0);
        }
        for (String command : LMSCommand.joined) {
            Player player = Bukkit.getPlayer(command);
            if (player != null) {
                this.plugin.sendMessage(player, "lms-left", MapUtil.mapOf("<player>", event.getPlayer().getName()));
            }
        }
        LMSCommand.joined.remove(event.getPlayer().getName());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        if (!(LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers() != null)) {
            return;
        }

        final Player entity = event.getEntity();
        if (!(LMSCommand.lms.hasStarted() && LMSCommand.lms.getAlivePlayers().contains(entity.getName()))) {
            return;
        }

        for (String playerName : LMSCommand.lms.getAlivePlayers()) {
            Player player = Bukkit.getPlayer(playerName);
            if (player != null) {
                this.plugin.sendMessage(player, "lms-death-message", MapUtil.mapOf("<player>",
                        entity.getName(), "<alive>", LMSCommand.lms.getAlivePlayers().size() - 1));
            }
        }
        FightStartEndCommands.executeEndCommands(entity);
        LMSCommand.joined.remove(entity.getName());
        LMSCommand.lms.getAlivePlayers().remove(entity.getName());
        AbstractFight.setCurrentFight(entity, null);
        entity.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
        if (this.plugin.getConfiguration().getBoolean("allow-spectating")) {
            final Location location = entity.getLocation().add(0.0, 1.0, 0.0);
            this.plugin.clear(entity, false, true);
            (new BukkitRunnable() {
                public void run() {
                    if (entity == null) {
                        return;
                    }

                    entity.teleport(location);
                    LMSListener.this.plugin.getSpectatorHandler().addSpectator(entity);
                    LMSCommand.lms.spectators.add(entity.getUniqueId());
                }
            }).runTaskLater(this.plugin, 5L);
        } else {
            this.plugin.clear(entity, true, true);
        }
        if (LMSCommand.lms.getAlivePlayers().size() != 1) {
            return;
        }

        Iterator iterator = LMSCommand.lms.getAlivePlayers().iterator();
        if (iterator.hasNext()) {
            final String playerName = (String) iterator.next();
            final Player player = Bukkit.getPlayer(playerName);
            player.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
            PvPEventEndEvent otherEvent = new PvPEventEndEvent(LMSCommand.lms, player);
            Bukkit.getPluginManager().callEvent(otherEvent);
            (new BukkitRunnable() {
                public void run() {
                    if (player != null) {
                        AbstractFight.setCurrentFight(player, null);
                        LMSListener.this.plugin.clear(player, true, true);
                    }
                    if (LMSCommand.lms != null) {
                        LMSCommand.lms.setHasStarted(false);
                        LMSCommand.lms.stop();
                    }
                    LMSCommand.joined.remove(playerName);
                }
            }).runTaskLater(this.plugin, 20L * this.plugin
                    .getConfiguration().getInt("wait-before-teleport").intValue());
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                this.plugin.sendMessage(onlinePlayer, "lms-winner", MapUtil.mapOf("<player>", playerName));
            }
            UUID playerId = player.getUniqueId();
            DefaultPlayerStats.getStats(playerId)
                    .setLmsWins(DefaultPlayerStats.getStats(playerId).getLMSWins() + 1);
            for (Location location : LocationUtil.getCircleLocations(player.getLocation(), 5.0F, 32)) {
                location.getWorld().spawnEntity(location, EntityType.FIREWORK);
            }
        }
        LMSCommand.lms.getAlivePlayers().clear();
    }
}
