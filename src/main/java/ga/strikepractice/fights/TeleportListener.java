package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.TimeUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class TeleportListener implements Listener {
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onPlayerTeleport(PlayerTeleportEvent event) {
        checkNotNullParameter(event, "e");
        if (event.getFrom().getWorld() == event.getTo().getWorld()) {
            Location from = event.getFrom().clone();
            Location location = from;
            location.setY(0.0);
            Location to = event.getTo().clone();
            location = to;
            location.setY(0.0);
            if (!(from.distanceSquared(to) > 40000.0)) {
                return;
            }
        }
        if (!SPDebugger.Companion.getDEBUG()) {
            Boolean teleportDebug = StrikePractice.getInstance().getConfiguration().getBoolean("teleport-debug");
            if (!teleportDebug) {
                return;
            }
        }
        Player player = event.getPlayer();
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null && !fight.hasEnded()) {
            Bukkit.broadcast(ChatColor.RED.toString() + "Something tried to teleport the player "
                    + player.getName() + " while in fight. Time: " + TimeUtil.getCurrentTime()
                    + ". Check logs and report this to staff and the developer of StrikePractice",
                    Permission.STAFF.toString());
            Bukkit.getLogger().warning("Attempted to teleport player " + player.getName() + " to another world");
            Bukkit.getLogger().info(fight.toString());
            Bukkit.getLogger().info("From " + new SerializableLocation(event.getFrom()).toReadableString());
            Bukkit.getLogger().info("To " + new SerializableLocation(event.getTo()).toReadableString());
            throw new RuntimeException("This error is just to debug the issue");
        }
    }
}
