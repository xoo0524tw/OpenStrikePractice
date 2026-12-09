package ga.strikepractice.delayedteleport;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;

public class DelayedTeleport extends BukkitRunnable {

    public static final String TELEPORTING_TAG = "StrikePracticeDelayedTeleport";

    private final UUID player;

    private final Location startLocation;

    private final Location targetLocation;

    private int counter;

    private final StrikePractice plugin;

    private final Runnable onTeleport;

    public DelayedTeleport(
            StrikePractice var1, int var2, Player var3, Location var4, Runnable var5) {
        this.player = var3.getUniqueId();
        this.startLocation = var3.getLocation();
        this.targetLocation = var4;
        this.plugin = var1;
        this.counter = var2;
        this.onTeleport = var5;
        if (var2 <= 0) {
            if (this.onTeleport != null) {
                this.onTeleport.run();
            }
            Teleporter.teleportDirect(var3, this.targetLocation);
        } else {
            var1.sendMessage(var3, "teleporting", MapUtil.mapOf("<seconds>", var2));
            this.runTaskTimer(var1, 20L, 20L);
        }
    }

    public void run() {
        Player var1 = Bukkit.getPlayer(this.player);
        if (var1 != null
                && var1.getLocation().getWorld() == this.startLocation.getWorld()
                && var1.getLocation().distance(this.startLocation) < 1.0) {
            this.counter--;
            if (this.counter <= 0) {
                if (this.onTeleport != null) {
                    this.onTeleport.run();
                }
                Teleporter.teleportDirect(var1, this.targetLocation);
                this.cancel();
            }
        } else {
            this.cancelTeleport();
        }
    }

    public synchronized void cancel() {
        super.cancel();
    }

    void cancelTeleport() {
        this.cancel();
        Player var1 = Bukkit.getPlayer(this.player);
        if (var1 != null) {
            this.plugin.sendMessage(var1, "teleport-cancelled");
            var1.removeMetadata("StrikePracticeDelayedTeleport", this.plugin);
        }
    }
}
