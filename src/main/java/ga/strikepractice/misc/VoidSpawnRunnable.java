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

    public VoidSpawnRunnable(StrikePractice var1) {
        this.plugin = var1;
        this.runTaskTimerAsynchronously(var1, 40L, 40L);
    }

    public void run() {
        ArrayList var1 =
                new ArrayList(this.plugin.practiceUtils.getLobby().getWorld().getPlayers());
        double var2 = this.plugin.getConfiguration().getDouble("void-spawn-teleport-y-level");
        for (Player var5 : (Iterable<Player>) (var1)) {
            if (!var5.isDead()
                    && !AbstractFight.isInFight(var5)
                    && var5.getLocation().getY() < var2
                    && !this.plugin.getSpectatorHandler().isSpectator(var5)
                    && !PvPEvent.isInEvent(var5)) {
                Scheduler.runSync(() -> this.plugin.practiceUtils.lobby(var5));
            }
        }
    }
}
