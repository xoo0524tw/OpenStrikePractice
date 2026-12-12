package ga.strikepractice.hostedevents.brackets;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class BracketsListener implements Listener {
    private final StrikePractice plugin;

    public BracketsListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (BracketsCommand.brackets == null) {
            return;
        }

        if (!BracketsCommand.brackets.getPlayers().containsKey(event.getPlayer().getName())) {
            return;
        }

        event.getPlayer().setHealth(0.0);
        Brackets brackets = BracketsCommand.brackets;
        if (brackets != null && (brackets.getP1() == null || brackets.getP2() == null)) {
            return;
        }
        if (!(!brackets.getP1().equals(event.getPlayer().getName())
                && !brackets.getP2().equals(event.getPlayer().getName()))) {
            return;
        }

        BracketsCommand.brackets.getPlayers().remove(event.getPlayer().getName());
        this.plugin.clear(event.getPlayer(), true, true);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(BracketsCommand.brackets != null && event.getEntity() instanceof Player)) {
            return;
        }

        Player entity = (Player) event.getEntity();
        if (BracketsCommand.brackets.getPlayers().containsKey(entity.getName())
                && !AbstractFight.isInFight(entity)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDuelEnd(DuelEndEvent event) {
        Brackets brackets = BracketsCommand.brackets;
        if (!(brackets != null && brackets.getCurrentDuel() == event.getFight())) {
            return;
        }

        if (!(event.getWinner() != null && event.getLoser() != null)) {
            return;
        }

        Bukkit.getScheduler().runTask(this.plugin, () -> {
            if (BracketsCommand.brackets == brackets) {
                this.handleRoundEnd(brackets, event.getLoser(), event.getWinner());
            }
        });
    }

    private void handleRoundEnd(Brackets brackets, Player player, Player opponent) {
        if (!(brackets != null && player != null)) {
            return;
        }

        String name = player.getName();
        if (!(name != null && brackets.getPlayers().containsKey(name))) {
            return;
        }

        brackets.getPlayers().remove(name);
        String displayName = opponent == null ? null : opponent.getName();
        if (displayName == null) {
            if (brackets.getP1() == null || brackets.getP2() == null) {
                return;
            }
            if (brackets.getP1().equals(name)) {
                displayName = brackets.getP2();
            } else if (brackets.getP2().equals(name)) {
                displayName = brackets.getP1();
            }
        }
        if (displayName == null) {
            return;
        }

        if (name.equals(brackets.getP1()) || name.equals(brackets.getP2())
                || displayName.equals(brackets.getP1()) || displayName.equals(brackets.getP2())) {
            brackets.clearCurrentFight();
        }
        for (String playerName : brackets.getPlayers().keySet()) {
            Player targetPlayer = Bukkit.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "brackets-slays",
                        MapUtil.mapOf("<player1>", displayName, "<player2>", name));
            }
        }
        Player targetPlayer = Bukkit.getPlayer(displayName);
        if (targetPlayer != null && brackets.getPlayers().containsKey(displayName)) {
            this.plugin.clear(targetPlayer, false, true);
            brackets.getPlayers().put(displayName, true);
        }
        if (brackets.hasEnoughPlayers()) {
            if (brackets.allowSpectating) {
                brackets.spectators.add(player.getUniqueId());
            } else {
                this.plugin.clear(player, true, true);
            }
            if (targetPlayer != null) {
                brackets.teleportToLobby(targetPlayer);
            }
            brackets.startNextFight();
        } else {
            this.plugin.clear(player, true, true);
            if (targetPlayer != null) {
                this.plugin.clear(targetPlayer, false, true);
            }
            String playerName = null;
            for (String currentPlayerName : brackets.getPlayers().keySet()) {
                playerName = currentPlayerName;
            }
            if (playerName != null) {
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    this.plugin.sendMessage(onlinePlayer, "brackets-winner", MapUtil.mapOf("<player>", playerName));
                }
            }
            Player otherPlayer = playerName == null ? null : Bukkit.getPlayer(playerName);
            PvPEventEndEvent event = new PvPEventEndEvent(brackets, otherPlayer);
            Bukkit.getPluginManager().callEvent(event);
            brackets.stop();
            if (otherPlayer != null) {
                DefaultPlayerStats stats = DefaultPlayerStats.getStats(otherPlayer.getUniqueId());
                stats.setBracketsWins(stats.getBracketsWins() + 1);
            }
            if (playerName == null) {
                return;
            }

            String bracketsWinnerCmd = this.plugin.getConfiguration().getString("brackets.winner-cmd");
            if (!(bracketsWinnerCmd != null && !bracketsWinnerCmd.trim().isEmpty())) {
                return;
            }

            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), bracketsWinnerCmd.replace("<player>", playerName));
        }
    }
}
