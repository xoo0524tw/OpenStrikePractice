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
    public void onDeath(PlayerDeathEvent event) {
        KOTH koth = KOTHCommand.koth;
        final Player entity = event.getEntity();
        if (!(koth != null && (koth.getTeam1().getMembers().contains(entity.getUniqueId())
                || koth.getTeam2().getMembers().contains(entity.getUniqueId())))) {
            return;
        }

        event.getDrops().clear();
        StrikePractice plugin = StrikePractice.getInstance();
        plugin.clear(entity, true, true);
        koth.getTeam1().getMembers().remove(entity.getUniqueId());
        koth.getTeam2().getMembers().remove(entity.getUniqueId());
        if (plugin.getTagManager().isColoredTagsEnabled()) {
            plugin.getTagManager().removeFromTeams(entity);
        }
        if (!plugin.getConfiguration().getBoolean("koth.anytime-join")) {
            return;
        }

        if (plugin.getConfiguration().getBoolean("koth.auto-respawn")) {
            (new BukkitRunnable() {
                public void run() {
                    if (entity != null) {
                        entity.chat("/koth join");
                    }
                }
            }).runTaskLater(plugin, 10L);
        } else {
            plugin.sendMessage(entity, "koth-join-back");
            if (!plugin.getConfiguration().getBoolean("clickable-messages")) {
                return;
            }

            ClickableMessage.sendMessage(entity, CommonUtil.translateColors(
                    plugin.getConfiguration().getString("clickable-message")), "/koth join");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        StrikePractice plugin = StrikePractice.getInstance();
        if (KOTHCommand.koth != null && (KOTHCommand.koth.getTeam1().getMembers().contains(player.getUniqueId())
                || KOTHCommand.koth.getTeam2().getMembers().contains(player.getUniqueId()))) {
            KOTHCommand.koth.getTeam1().getMembers().remove(player.getUniqueId());
            KOTHCommand.koth.getTeam2().getMembers().remove(player.getUniqueId());
            plugin.clear(player, true, true);
            for (UUID playerId : KOTHCommand.joined) {
                Player targetPlayer = Bukkit.getPlayer(playerId);
                if (targetPlayer != null) {
                    plugin.sendMessage(targetPlayer, "koth-left", MapUtil.mapOf("<player>", player.getName()));
                }
            }
        } else if (KOTHCommand.joined.contains(player.getUniqueId())) {
            plugin.sendMessage(player, "koth-left");
        }
        KOTHCommand.joined.remove(player.getUniqueId());
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        if (event.getDamager() instanceof Player) {
            Player attacker = (Player) event.getDamager();
            Player entity = (Player) event.getEntity();
            if (this.isInSameTeam(attacker, entity)) {
                event.setCancelled(true);
                return;
            }
        }
        if (!(event.getDamager() instanceof Projectile
                && ((Projectile) event.getDamager()).getShooter() instanceof Player)) {
            return;
        }

        Player attacker = (Player) ((Projectile) event.getDamager()).getShooter();
        Player entity = (Player) event.getEntity();
        if (this.isInSameTeam(attacker, entity)) {
            event.setCancelled(true);
        }
    }

    private boolean isInSameTeam(Player firstPlayer, Player secondPlayer) {
        return KOTHCommand.koth == null ? false
                : KOTHCommand.koth.getTeam1().getMembers().contains(firstPlayer.getUniqueId()) && KOTHCommand.koth
                .getTeam1().getMembers().contains(secondPlayer.getUniqueId()) || KOTHCommand.koth.getTeam2()
                .getMembers().contains(firstPlayer.getUniqueId()) && KOTHCommand.koth.getTeam2()
                .getMembers().contains(secondPlayer.getUniqueId());
    }
}
