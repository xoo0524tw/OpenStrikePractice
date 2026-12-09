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

    public PlayerHider(StrikePractice var1) {
        String var2 = var1.getConfiguration().getString("player-spawn-hider.spawn-corner1");
        String var3 = var1.getConfiguration().getString("player-spawn-hider.spawn-corner2");
        if (var2 != null && var3 != null) {
            try {
                this.spawnCorner1 = SerializableLocation.fromString(var2).toLocation();
                this.spawnCorner2 = SerializableLocation.fromString(var3).toLocation();
            } catch (Exception var6) {
                Bukkit.getLogger()
                        .warning(
                                "Failed to parse player-spawn-hider.spawn-corner1/corner2 from the config");
            }
            for (Player var5 : Bukkit.getOnlinePlayers()) {
                this.updateVisibility(var5);
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent var1) {
        Scheduler.runLater(() -> this.handlePlayerAtSpawn(var1.getPlayer()), 20L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent var1) {
        Player var2 = var1.getPlayer();
        if (Bukkit.getPlayer(var2.getUniqueId()) != null) {
            Scheduler.runLater(
                    () -> {
                        if (var1.getFrom().getWorld() == var1.getTo().getWorld()
                                && var1.getFrom().distanceSquared(var1.getTo()) < 25.0) {
                            SPDebugger.debug(
                                    "PlayerHider: "
                                            + var2.getName()
                                            + " teleported less than 5 blocks");
                        } else {
                            this.updateVisibility(var2);
                        }
                    },
                    8L);
        }
    }

    public void updateVisibility(Player var1) {
        boolean var2 =
                LocationUtil.isInsideRegion(
                        var1.getLocation(), this.spawnCorner1, this.spawnCorner2);
        if (var2) {
            this.handlePlayerAtSpawn(var1);
        } else {
            this.handlePlayerOutsideSpawn(var1);
        }
    }

    private void handlePlayerOutsideSpawn(Player var1) {
        SPDebugger.debug("PlayerHider#handlePlayerOutsideSpawn " + var1.getName());
        Map var2 = this.plugin.getSpectatorHandler().getSpectatingMap();
        Fight var3 = AbstractFight.getCurrentFight(var1);
        boolean var4 = this.plugin.getSpectatorHandler().isSpectator(var1);
        Fight var5 = var4 ? (Fight) var2.get(var1.getUniqueId()) : null;
        for (Player var7 : Bukkit.getOnlinePlayers()) {
            Fight var8 = AbstractFight.getCurrentFight(var7);
            boolean var9 =
                    var4 == this.plugin.getSpectatorHandler().isSpectator(var7)
                            && var5 == var2.get(var7.getUniqueId());
            if (var8 == var3 || this.sameEvent(var1, var7) || var9) {
                var1.showPlayer(var7);
            }
        }
    }

    private void handlePlayerAtSpawn(Player var1) {
        SPDebugger.debug("PlayerHider#handlePlayerAtSpawn " + var1.getName());
        boolean var2 =
                PlayerSettings.isStatsLoaded(var1)
                        && PlayerSettings.getPlayerSettings(var1).isHideOtherPlayers();
        Party var3 = Party.getParty(var1);
        for (Player var5 : Bukkit.getOnlinePlayers()) {
            if (var3 != null && var3 == Party.getParty(var5)) {
                var5.showPlayer(var1);
                var1.showPlayer(var5);
            } else {
                if (var2) {
                    var1.hidePlayer(var5);
                }
                if (PlayerSettings.isStatsLoaded(var5)
                        && PlayerSettings.getPlayerSettings(var5).isHideOtherPlayers()) {
                    var5.hidePlayer(var1);
                }
            }
        }
    }

    private boolean sameEvent(Player var1, Player var2) {
        PvPEvent var3 = PvPEvent.getEvent(var1);
        PvPEvent var4 = PvPEvent.getEvent(var2);
        return var3 == null && var4 == null ? false : var3 == var4;
    }
}
