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

public final class TeleportListener implements Listener {
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onPlayerTeleport(PlayerTeleportEvent e) {
        if (e.getFrom().getWorld() == e.getTo().getWorld()) {
            Location var2 = e.getFrom().clone();
            Location var3 = var2;
            boolean var4 = false;
            var3.setY(0.0);
            Location var6 = e.getTo().clone();
            var3 = var6;
            Location var5 = var2;
            var4 = false;
            var3.setY(0.0);
            if (!(var5.distanceSquared(var6) > 40000.0)) {
                return;
            }
        }
        if (!SPDebugger.Companion.getDEBUG()) {
            Boolean var11 =
                    StrikePractice.getInstance().getConfiguration().getBoolean("teleport-debug");
            if (!var11) {
                return;
            }
        }
        Player var7 = e.getPlayer();
        Fight var9 = AbstractFight.getCurrentFight(var7);
        if (var9 != null && !var9.hasEnded()) {
            Bukkit.broadcast(
                    ChatColor.RED.toString()
                            + "Something tried to teleport the player "
                            + var7.getName()
                            + " while in fight. Time: "
                            + TimeUtil.getCurrentTime()
                            + ". Check logs and report this to staff and the developer of StrikePractice",
                    Permission.STAFF.toString());
            Bukkit.getLogger()
                    .warning(
                            "Attempted to teleport player " + var7.getName() + " to another world");
            Bukkit.getLogger().info(var9.toString());
            Bukkit.getLogger()
                    .info("From " + new SerializableLocation(e.getFrom()).toReadableString());
            Bukkit.getLogger().info("To " + new SerializableLocation(e.getTo()).toReadableString());
            throw new RuntimeException("This error is just to debug the issue");
        }
    }
}
