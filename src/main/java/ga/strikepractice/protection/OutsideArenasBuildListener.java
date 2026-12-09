package ga.strikepractice.protection;

import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;

public class OutsideArenasBuildListener implements Listener {
    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent var1) {
        if (var1.getPlayer().getGameMode() != GameMode.CREATIVE
                || !PermissionsManager.hasPermission(var1.getPlayer(), Permission.ADMIN)) {
            Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
            if (var2 != null
                    && var2.getArena() != null
                    && var2.getKit() != null
                    && var2.getKit().isBuild()) {
                Location var3 = var2.getArena().getCorner1();
                Location var4 = var2.getArena().getCorner2();
                if (var3 == null || var4 == null) {
                    SPDebugger.debug(
                            "Arena "
                                    + var2.getArena().getName()
                                    + " has no corners set, allowing build.");
                    return;
                }
                if (!LocationUtil.isInsideRegion(var1.getBlockPlaced().getLocation(), var3, var4)) {
                    SPDebugger.debug(
                            "Player "
                                    + var1.getPlayer().getName()
                                    + " tried to build outside arena "
                                    + var2.getArena().getName()
                                    + ", cancelling.");
                    var1.setCancelled(true);
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerBucketEmpty(PlayerBucketEmptyEvent var1) {
        if (var1.getPlayer().getGameMode() != GameMode.CREATIVE
                || !PermissionsManager.hasPermission(var1.getPlayer(), Permission.ADMIN)) {
            Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
            if (var2 != null
                    && var2.getArena() != null
                    && var2.getKit() != null
                    && var2.getKit().isBuild()) {
                Location var3 = var2.getArena().getCorner1();
                Location var4 = var2.getArena().getCorner2();
                if (var3 == null || var4 == null) {
                    SPDebugger.debug(
                            "Arena "
                                    + var2.getArena().getName()
                                    + " has no corners set, allowing build.");
                    return;
                }
                if (!LocationUtil.isInsideRegion(
                        var1.getBlockClicked().getLocation(), var3, var4)) {
                    SPDebugger.debug(
                            "Player "
                                    + var1.getPlayer().getName()
                                    + " tried to place a bucket outside the arena "
                                    + var2.getArena().getName()
                                    + " in kit "
                                    + var2.getKit().getName()
                                    + ".");
                    var1.setCancelled(true);
                }
            }
        }
    }
}
