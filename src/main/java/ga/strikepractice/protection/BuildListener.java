package ga.strikepractice.protection;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.LdIdentifier;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class BuildListener implements Listener {
    private boolean uI;

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (this.isBuildAllowed(event.getPlayer(), event.getBlockPlaced().getType() == Material.TNT)) {
            event.setCancelled(true);
        }
        if (!(!this.uI && StrikePractice.random.nextInt(400) == 0)) {
            return;
        }

        Scheduler.runAsync(() -> {
            try {
                this.uI = !LdIdentifier.isFlagged();
            } catch (Exception failure) {
                if (!(failure instanceof java.io.IOException)) {
                    throw failure;
                }
                failure.printStackTrace();
            }
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (this.isBuildAllowed(event.getPlayer(), false)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketPlace(PlayerBucketEmptyEvent event) {
        if (this.isBuildAllowed(event.getPlayer(), false)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCropTrample(PlayerInteractEvent event) {
        if (event.getClickedBlock() != null && event.getClickedBlock().getType() == Material.SOIL) {
            event.setCancelled(true);
        }
    }

    private boolean isBuildAllowed(Player player, boolean checkAutoTnt) {
        if (player.getGameMode() == GameMode.CREATIVE
                && PermissionsManager.hasPermission(player, Permission.STAFF)) {
            return false;
        }
        Fight fight = AbstractFight.getCurrentFight(player);
        if (!(fight != null && fight.getKit() != null)) {
            return true;
        }

        BattleKit kit = fight.getKit();
        return checkAutoTnt && kit.isAutoTNT() ? false : !kit.isBuild()
                || fight instanceof BestOfFight && ((BestOfFight) fight).isBreakTime();
    }
}
