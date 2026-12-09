package ga.strikepractice.hostedevents.koth;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.ClickableMessage;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;

public class KOTHListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent var1) {
        KOTH var2 = KOTHCommand.koth;
        final Player var3 = var1.getEntity();
        if (var2 != null
                && (var2.getTeam1().getMembers().contains(var3.getUniqueId())
                        || var2.getTeam2().getMembers().contains(var3.getUniqueId()))) {
            var1.getDrops().clear();
            StrikePractice var4 = StrikePractice.getInstance();
            var4.clear(var3, true, true);
            var2.getTeam1().getMembers().remove(var3.getUniqueId());
            var2.getTeam2().getMembers().remove(var3.getUniqueId());
            if (var4.getTagManager().isColoredTagsEnabled()) {
                var4.getTagManager().removeFromTeams(var3);
            }
            if (var4.getConfiguration().getBoolean("koth.anytime-join")) {
                if (var4.getConfiguration().getBoolean("koth.auto-respawn")) {
                    (new BukkitRunnable() {

                                public void run() {
                                    if (var3 != null) {
                                        var3.chat("/koth join");
                                    }
                                }
                            })
                            .runTaskLater(var4, 10L);
                } else {
                    var4.sendMessage(var3, "koth-join-back");
                    if (var4.getConfiguration().getBoolean("clickable-messages")) {
                        ClickableMessage.sendMessage(
                                var3,
                                CommonUtil.translateColors(
                                        var4.getConfiguration().getString("clickable-message")),
                                "/koth join");
                    }
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        Player var2 = var1.getPlayer();
        StrikePractice var3 = StrikePractice.getInstance();
        if (KOTHCommand.koth != null
                && (KOTHCommand.koth.getTeam1().getMembers().contains(var2.getUniqueId())
                        || KOTHCommand.koth.getTeam2().getMembers().contains(var2.getUniqueId()))) {
            KOTHCommand.koth.getTeam1().getMembers().remove(var2.getUniqueId());
            KOTHCommand.koth.getTeam2().getMembers().remove(var2.getUniqueId());
            var3.clear(var2, true, true);
            for (UUID var5 : KOTHCommand.joined) {
                Player var6 = Bukkit.getPlayer(var5);
                if (var6 != null) {
                    var3.sendMessage(var6, "koth-left", MapUtil.mapOf("<player>", var2.getName()));
                }
            }
        } else if (KOTHCommand.joined.contains(var2.getUniqueId())) {
            var3.sendMessage(var2, "koth-left");
        }
        KOTHCommand.joined.remove(var2.getUniqueId());
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent var1) {
        if (var1.getEntity() instanceof Player) {
            if (var1.getDamager() instanceof Player) {
                Player var2 = (Player) var1.getDamager();
                Player var3 = (Player) var1.getEntity();
                if (this.isInSameTeam(var2, var3)) {
                    var1.setCancelled(true);
                    return;
                }
            }
            if (var1.getDamager() instanceof Projectile
                    && ((Projectile) var1.getDamager()).getShooter() instanceof Player) {
                Player var4 = (Player) ((Projectile) var1.getDamager()).getShooter();
                Player var5 = (Player) var1.getEntity();
                if (this.isInSameTeam(var4, var5)) {
                    var1.setCancelled(true);
                }
            }
        }
    }

    private boolean isInSameTeam(Player var1, Player var2) {
        return KOTHCommand.koth == null
                ? false
                : KOTHCommand.koth.getTeam1().getMembers().contains(var1.getUniqueId())
                                && KOTHCommand.koth
                                        .getTeam1()
                                        .getMembers()
                                        .contains(var2.getUniqueId())
                        || KOTHCommand.koth.getTeam2().getMembers().contains(var1.getUniqueId())
                                && KOTHCommand.koth
                                        .getTeam2()
                                        .getMembers()
                                        .contains(var2.getUniqueId());
    }
}
