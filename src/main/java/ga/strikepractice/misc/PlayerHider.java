package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SerializableLocation;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Map;

public class PlayerHider implements Listener {
    private final StrikePractice plugin = StrikePractice.getInstance();

    private Location spawnCorner1;
    private Location spawnCorner2;

    public PlayerHider(StrikePractice plugin) {
        String playerSpawnHiderSpawnCorner1 =
                plugin.getConfiguration().getString("player-spawn-hider.spawn-corner1");
        String playerSpawnHiderSpawnCorner2 =
                plugin.getConfiguration().getString("player-spawn-hider.spawn-corner2");
        if (playerSpawnHiderSpawnCorner1 != null && playerSpawnHiderSpawnCorner2 != null) {
            try {
                this.spawnCorner1 = SerializableLocation.fromString(playerSpawnHiderSpawnCorner1).toLocation();
                this.spawnCorner2 = SerializableLocation.fromString(playerSpawnHiderSpawnCorner2).toLocation();
            } catch (Exception ignored) {
                Bukkit.getLogger()
                        .warning("Failed to parse player-spawn-hider.spawn-corner1/corner2 from the config");
            }
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                this.updateVisibility(onlinePlayer);
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Scheduler.runLater(() -> this.handlePlayerAtSpawn(event.getPlayer()), 20L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (Bukkit.getPlayer(player.getUniqueId()) == null) {
            return;
        }

        Scheduler.runLater(() -> {
            if (event.getFrom().getWorld() == event.getTo().getWorld()
                    && event.getFrom().distanceSquared(event.getTo()) < 25.0) {
                SPDebugger.debug("PlayerHider: " + player.getName() + " teleported less than 5 blocks");
            } else {
                this.updateVisibility(player);
            }
        },
        8L);
    }

    public void updateVisibility(Player player) {
        boolean isInsideRegion =
                LocationUtil.isInsideRegion(player.getLocation(), this.spawnCorner1, this.spawnCorner2);
        if (isInsideRegion) {
            this.handlePlayerAtSpawn(player);
        } else {
            this.handlePlayerOutsideSpawn(player);
        }
    }

    private void handlePlayerOutsideSpawn(Player player) {
        SPDebugger.debug("PlayerHider#handlePlayerOutsideSpawn " + player.getName());
        Map<java.util.UUID, Fight> spectating = this.plugin.getSpectatorHandler().getSpectatingMap();
        Fight fight = AbstractFight.getCurrentFight(player);
        boolean isSpectator = this.plugin.getSpectatorHandler().isSpectator(player);
        Fight spectatedFight = isSpectator ? spectating.get(player.getUniqueId()) : null;
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            Fight activeFight = AbstractFight.getCurrentFight(onlinePlayer);
            boolean spectator = isSpectator == this.plugin.getSpectatorHandler().isSpectator(onlinePlayer)
                    && spectatedFight == spectating.get(onlinePlayer.getUniqueId());
            if (activeFight == fight || this.sameEvent(player, onlinePlayer) || spectator) {
                player.showPlayer(onlinePlayer);
            }
        }
    }

    private void handlePlayerAtSpawn(Player player) {
        SPDebugger.debug("PlayerHider#handlePlayerAtSpawn " + player.getName());
        boolean statsLoaded = PlayerSettings.isStatsLoaded(player)
                && PlayerSettings.getPlayerSettings(player).isHideOtherPlayers();
        Party party = Party.getParty(player);
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (party != null && party == Party.getParty(onlinePlayer)) {
                onlinePlayer.showPlayer(player);
                player.showPlayer(onlinePlayer);
            } else {
                if (statsLoaded) {
                    player.hidePlayer(onlinePlayer);
                }
                if (PlayerSettings.isStatsLoaded(onlinePlayer)
                        && PlayerSettings.getPlayerSettings(onlinePlayer).isHideOtherPlayers()) {
                    onlinePlayer.hidePlayer(player);
                }
            }
        }
    }

    private boolean sameEvent(Player firstPlayer, Player secondPlayer) {
        PvPEvent event = PvPEvent.getEvent(firstPlayer);
        PvPEvent otherEvent = PvPEvent.getEvent(secondPlayer);
        return event == null && otherEvent == null ? false : event == otherEvent;
    }
}
