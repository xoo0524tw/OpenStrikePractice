package ga.strikepractice.stats;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class StatsCommand implements CommandExecutor {
    private final StrikePractice plugin;

    public StatsCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    private void formatStats(Player player, UUID playerId, String playerName) {
        this.plugin.sendMessage(player, "stats-message", MapUtil.mapOf("<player>", playerName));
        if (this.plugin.getConfiguration().getBoolean("show-stats.kills")) {
            int kills = DefaultPlayerStats.getStats(playerId).getKills();
            this.plugin.sendMessage(player, "stats.kills", MapUtil.mapOf("<value>", kills));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.brackets")) {
            int bracketsWins = DefaultPlayerStats.getStats(playerId).getBracketsWins();
            this.plugin.sendMessage(player, "stats.brackets", MapUtil.mapOf("<value>", bracketsWins));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.deaths")) {
            int deaths = DefaultPlayerStats.getStats(playerId).getDeaths();
            this.plugin.sendMessage(player, "stats.deaths", MapUtil.mapOf("<value>", deaths));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.party-wins")) {
            int partyVsPartyWins = DefaultPlayerStats.getStats(playerId).getPartyVsPartyWins();
            this.plugin.sendMessage(player, "stats.party-wins", MapUtil.mapOf("<value>", partyVsPartyWins));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.lms")) {
            int lmsWins = DefaultPlayerStats.getStats(playerId).getLMSWins();
            this.plugin.sendMessage(player, "stats.lms", MapUtil.mapOf("<value>", lmsWins + ""));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.elo")) {
            for (BattleKit kit : this.plugin.kits) {
                if (kit.isElo()) {
                    int elo = DefaultPlayerStats.getStats(playerId).getElo(kit);
                    this.plugin.sendMessage(player, "stats.elo",
                            MapUtil.mapOf("<value>", elo, "<kit>", kit.getFancyName()));
                }
            }
        }
        if (!this.plugin.getConfiguration().getBoolean("show-stats.global-elo")) {
            return;
        }

        int globalElo = DefaultPlayerStats.getStats(playerId).getGlobalElo();
        this.plugin.sendMessage(player, "stats.global-elo", MapUtil.mapOf("<value>", globalElo + ""));
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (args.length == 0) {
                this.formatStats(player, player.getUniqueId(), player.getName());
            }
            if (args.length > 0) {
                Player targetPlayer = Bukkit.getPlayer(args[0]);
                if (targetPlayer != null) {
                    this.formatStats(player, targetPlayer.getUniqueId(), targetPlayer.getName());
                } else if (!this.plugin.getConfiguration().getBoolean("offline-player-stats")) {
                    this.plugin.sendMessage(player, "not-online");
                } else {
                    Scheduler.runAsync(() -> {
                        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(args[0]);
                        Scheduler.runSync(() -> {
                            if (player != null) {
                                if (!offlinePlayer.hasPlayedBefore()) {
                                    this.plugin.sendMessage(player, "has-not-played");
                                } else {
                                    this.formatStats(player, offlinePlayer.getUniqueId(), offlinePlayer.getName());
                                }
                            }
                        });
                    });
                }
            }
        }
        return true;
    }
}
