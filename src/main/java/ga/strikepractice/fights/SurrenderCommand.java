package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.other.FFAFight;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

public class SurrenderCommand implements CommandExecutor {
    private final StrikePractice plugin;

    public SurrenderCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            return true;
        }
        Player player = (Player) sender;
        Fight fight = AbstractFight.getCurrentFight(player);
        if (!(fight != null && fight.hasStarted() && !fight.hasEnded())) {
            this.plugin.sendMessage(player, "not-in-fight");
            return true;
        }

        if (this.plugin.getSpectatorHandler().isSpectator(player)) {
            this.plugin.sendMessage(player, "not-in-fight");
            return true;
        }
        if (fight instanceof FFAFight) {
            AbstractFight.setCurrentFight(player, null);
            this.plugin.clear(player, true, true);
            return true;
        }
        Party party = Party.getParty(player);
        if (party != null && party.getOwnerPlayer() != player) {
            this.plugin.sendMessage(player, "must-own-party");
            return true;
        }
        if (fight instanceof BestOfFight) {
            BestOfFight bestOfFight = (BestOfFight) fight;
            bestOfFight.setBestOf(null);
        }
        if (fight instanceof BotFight) {
            fight.getPlayersInFight().forEach(candidatePlayer -> {
                if (candidatePlayer != null && candidatePlayer.isOnline()) {
                    fight.handleDeath(candidatePlayer);
                }
            });
            this.plugin.sendMessage(player, "surrender");
            return true;
        }
        if (fight instanceof Duel) {
            fight.handleDeath(player);
            this.plugin.practiceUtils.lobby(player);
            return true;
        }
        List opponents = fight.getOpponents(player);
        Player targetPlayer = opponents.isEmpty() ? null : Bukkit.getPlayer((String) opponents.get(0));
        if (targetPlayer == null) {
            this.plugin.sendMessage(player, "not-in-fight");
            return true;
        }
        StrikePractice.getAPI().forceWinRound(targetPlayer);
        this.plugin.sendMessage(player, "surrender");
        for (Player currentPlayer : fight.getPlayersInFight()) {
            if (player != currentPlayer) {
                this.plugin.sendMessage(currentPlayer, "surrender-announce",
                        MapUtil.mapOf("<player>", player.getName()));
            }
        }
        for (Player currentPlayer : fight.getSpectators()) {
            if (player != currentPlayer) {
                this.plugin.sendMessage(currentPlayer, "surrender-announce",
                        MapUtil.mapOf("<player>", player.getName()));
            }
        }
        return true;
    }
}
