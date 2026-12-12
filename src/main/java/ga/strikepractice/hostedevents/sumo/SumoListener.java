package ga.strikepractice.hostedevents.sumo;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class SumoListener implements Listener {
    private final StrikePractice plugin;

    public SumoListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (SumoCommand.sumo == null) {
            return;
        }

        if (!SumoCommand.sumo.getPlayers().containsKey(event.getPlayer().getName())) {
            return;
        }

        event.getPlayer().setHealth(0.0);
        Sumo sumo = SumoCommand.sumo;
        if (sumo == null || sumo.getP1() == null || sumo.getP2() == null) {
            return;
        }
        if (!sumo.getP1().equals(event.getPlayer().getName())
                && !sumo.getP2().equals(event.getPlayer().getName())) {
            SumoCommand.sumo.getPlayers().remove(event.getPlayer().getName());
            this.plugin.clear(event.getPlayer(), true, true);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(SumoCommand.sumo != null && event.getEntity() instanceof Player)) {
            return;
        }

        Player entity = (Player) event.getEntity();
        if (SumoCommand.sumo.getPlayers().containsKey(entity.getName()) && !AbstractFight.isInFight(entity)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        if (SumoCommand.sumo == null) {
            return;
        }

        Player entity = event.getEntity();
        String name = entity.getName();
        if (name == null) {
            return;
        }

        if (!SumoCommand.sumo.getPlayers().containsKey(name)) {
            return;
        }

        SumoCommand.sumo.getPlayers().remove(name);
        if (SumoCommand.sumo.getP1() == null || SumoCommand.sumo.getP2() == null) {
            return;
        }
        String playerName = null;
        if (SumoCommand.sumo.getP1().equals(name)) {
            playerName = SumoCommand.sumo.getP2();
        } else if (SumoCommand.sumo.getP2().equals(name)) {
            playerName = SumoCommand.sumo.getP1();
        }
        if (playerName == null) {
            return;
        }
        for (String currentPlayerName : SumoCommand.sumo.getPlayers().keySet()) {
            Player player = Bukkit.getPlayer(currentPlayerName);
            if (player != null) {
                this.plugin.sendMessage(player, "sumo-slays",
                        MapUtil.mapOf("<player1>", playerName, "<player2>", name));
            }
        }
        Player player = Bukkit.getPlayer(playerName);
        this.plugin.clear(player, false, true);
        SumoCommand.sumo.getPlayers().put(player.getName(), true);
        if (SumoCommand.sumo.hasEnoughPlayers()) {
            SumoCommand.sumo.startNextFight();
            SumoCommand.sumo.teleportToLobby(player);
            if (this.plugin.getConfiguration().getBoolean("sumo.allow-spectating")) {
                SumoCommand.sumo.spectators.add(entity.getUniqueId());
            } else {
                this.plugin.clear(entity, true, true);
            }
        } else {
            this.plugin.clear(entity, true, true);
            this.plugin.clear(player, false, true);
            String killerName = null;
            for (String currentPlayerName : SumoCommand.sumo.getPlayers().keySet()) {
                killerName = currentPlayerName;
            }
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                this.plugin.sendMessage(onlinePlayer, "sumo-winner", MapUtil.mapOf("<player>", killerName));
            }
            PvPEventEndEvent otherEvent = new PvPEventEndEvent(SumoCommand.sumo, player);
            Bukkit.getPluginManager().callEvent(otherEvent);
            SumoCommand.sumo.stop();
            DefaultPlayerStats stats = DefaultPlayerStats.getStats(player.getUniqueId());
            stats.setSumoWins(stats.getSumoWins() + 1);
            if (killerName == null) {
                return;
            }

            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                    this.plugin.getConfiguration().getString("sumo.winner-cmd").replace("<player>", killerName));
        }
    }
}
