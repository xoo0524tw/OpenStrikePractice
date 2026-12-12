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
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!(event.getPlayer().getGameMode() != GameMode.CREATIVE
                || !PermissionsManager.hasPermission(event.getPlayer(), Permission.ADMIN))) {
            return;
        }

        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (!(fight != null && fight.getArena() != null && fight.getKit() != null && fight.getKit().isBuild())) {
            return;
        }

        Location corner1 = fight.getArena().getCorner1();
        Location corner2 = fight.getArena().getCorner2();
        if (corner1 == null || corner2 == null) {
            SPDebugger.debug("Arena " + fight.getArena().getName() + " has no corners set, allowing build.");
            return;
        }
        if (LocationUtil.isInsideRegion(event.getBlockPlaced().getLocation(), corner1, corner2)) {
            return;
        }

        SPDebugger.debug("Player " + event.getPlayer().getName()
                + " tried to build outside arena " + fight.getArena().getName() + ", cancelling.");
        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerBucketEmpty(PlayerBucketEmptyEvent event) {
        if (!(event.getPlayer().getGameMode() != GameMode.CREATIVE
                || !PermissionsManager.hasPermission(event.getPlayer(), Permission.ADMIN))) {
            return;
        }

        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (!(fight != null && fight.getArena() != null && fight.getKit() != null && fight.getKit().isBuild())) {
            return;
        }

        Location corner1 = fight.getArena().getCorner1();
        Location corner2 = fight.getArena().getCorner2();
        if (corner1 == null || corner2 == null) {
            SPDebugger.debug("Arena " + fight.getArena().getName() + " has no corners set, allowing build.");
            return;
        }
        if (LocationUtil.isInsideRegion(event.getBlockClicked().getLocation(), corner1, corner2)) {
            return;
        }

        SPDebugger.debug("Player " + event.getPlayer().getName() + " tried to place a bucket outside the arena "
                + fight.getArena().getName() + " in kit " + fight.getKit().getName() + ".");
        event.setCancelled(true);
    }
}
