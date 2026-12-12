package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;

public class VoidSpawnRunnable extends BukkitRunnable {
    private final StrikePractice plugin;

    public VoidSpawnRunnable(StrikePractice plugin) {
        this.plugin = plugin;
        this.runTaskTimerAsynchronously(plugin, 40L, 40L);
    }

    public void run() {
        ArrayList lobbyPlayers = new ArrayList(this.plugin.practiceUtils.getLobby().getWorld().getPlayers());
        double voidSpawnTeleportYLevel = this.plugin.getConfiguration().getDouble("void-spawn-teleport-y-level");
        for (Player player : (Iterable<Player>) (lobbyPlayers)) {
            if (!player.isDead() && !AbstractFight.isInFight(player)
                    && player.getLocation().getY() < voidSpawnTeleportYLevel
                    && !this.plugin.getSpectatorHandler().isSpectator(player) && !PvPEvent.isInEvent(player)) {
                Scheduler.runSync(() -> this.plugin.practiceUtils.lobby(player));
            }
        }
    }
}
