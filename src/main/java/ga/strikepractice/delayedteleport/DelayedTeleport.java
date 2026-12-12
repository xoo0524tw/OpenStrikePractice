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

    public DelayedTeleport(StrikePractice plugin, int counter, Player player,
            Location targetLocation, Runnable onTeleport) {
        this.player = player.getUniqueId();
        this.startLocation = player.getLocation();
        this.targetLocation = targetLocation;
        this.plugin = plugin;
        this.counter = counter;
        this.onTeleport = onTeleport;
        if (counter <= 0) {
            if (this.onTeleport != null) {
                this.onTeleport.run();
            }
            Teleporter.teleportDirect(player, this.targetLocation);
        } else {
            plugin.sendMessage(player, "teleporting", MapUtil.mapOf("<seconds>", counter));
            this.runTaskTimer(plugin, 20L, 20L);
        }
    }

    public void run() {
        Player player = Bukkit.getPlayer(this.player);
        if (player != null && player.getLocation().getWorld() == this.startLocation.getWorld()
                && player.getLocation().distance(this.startLocation) < 1.0) {
            this.counter--;
            if (!(this.counter <= 0)) {
                return;
            }

            if (this.onTeleport != null) {
                this.onTeleport.run();
            }
            Teleporter.teleportDirect(player, this.targetLocation);
            this.cancel();
        } else {
            this.cancelTeleport();
        }
    }

    public synchronized void cancel() {
        super.cancel();
    }

    void cancelTeleport() {
        this.cancel();
        Player player = Bukkit.getPlayer(this.player);
        if (player != null) {
            this.plugin.sendMessage(player, "teleport-cancelled");
            player.removeMetadata("StrikePracticeDelayedTeleport", this.plugin);
        }
    }
}
