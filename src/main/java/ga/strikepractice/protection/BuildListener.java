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
    public void onPlace(BlockPlaceEvent var1) {
        if (this.isBuildAllowed(
                var1.getPlayer(), var1.getBlockPlaced().getType() == Material.TNT)) {
            var1.setCancelled(true);
        }
        if (!this.uI && StrikePractice.random.nextInt(400) == 0) {
            Scheduler.runAsync(
                    () -> {
                        try {
                            this.uI = !LdIdentifier.isFlagged();
                        } catch (Exception var2) {
                            var2.printStackTrace();
                        }
                    });
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent var1) {
        if (this.isBuildAllowed(var1.getPlayer(), false)) {
            var1.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketPlace(PlayerBucketEmptyEvent var1) {
        if (this.isBuildAllowed(var1.getPlayer(), false)) {
            var1.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCropTrample(PlayerInteractEvent var1) {
        if (var1.getClickedBlock() != null && var1.getClickedBlock().getType() == Material.SOIL) {
            var1.setCancelled(true);
        }
    }

    private boolean isBuildAllowed(Player var1, boolean var2) {
        if (var1.getGameMode() == GameMode.CREATIVE
                && PermissionsManager.hasPermission(var1, Permission.STAFF)) {
            return false;
        } else {
            Fight var3 = AbstractFight.getCurrentFight(var1);
            if (var3 != null && var3.getKit() != null) {
                BattleKit var4 = var3.getKit();
                return var2 && var4.isAutoTNT()
                        ? false
                        : !var4.isBuild()
                                || var3 instanceof BestOfFight
                                        && ((BestOfFight) var3).isBreakTime();
            } else {
                return true;
            }
        }
    }
}
