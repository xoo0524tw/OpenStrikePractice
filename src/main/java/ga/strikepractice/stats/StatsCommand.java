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

    public StatsCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    private void formatStats(Player var1, UUID var2, String var3) {
        this.plugin.sendMessage(var1, "stats-message", MapUtil.mapOf("<player>", var3));
        if (this.plugin.getConfiguration().getBoolean("show-stats.kills")) {
            int var4 = DefaultPlayerStats.getStats(var2).getKills();
            this.plugin.sendMessage(var1, "stats.kills", MapUtil.mapOf("<value>", var4));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.brackets")) {
            int var7 = DefaultPlayerStats.getStats(var2).getBracketsWins();
            this.plugin.sendMessage(var1, "stats.brackets", MapUtil.mapOf("<value>", var7));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.deaths")) {
            int var8 = DefaultPlayerStats.getStats(var2).getDeaths();
            this.plugin.sendMessage(var1, "stats.deaths", MapUtil.mapOf("<value>", var8));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.party-wins")) {
            int var9 = DefaultPlayerStats.getStats(var2).getPartyVsPartyWins();
            this.plugin.sendMessage(var1, "stats.party-wins", MapUtil.mapOf("<value>", var9));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.lms")) {
            int var10 = DefaultPlayerStats.getStats(var2).getLMSWins();
            this.plugin.sendMessage(var1, "stats.lms", MapUtil.mapOf("<value>", var10 + ""));
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.elo")) {
            for (BattleKit var5 : this.plugin.kits) {
                if (var5.isElo()) {
                    int var6 = DefaultPlayerStats.getStats(var2).getElo(var5);
                    this.plugin.sendMessage(
                            var1,
                            "stats.elo",
                            MapUtil.mapOf("<value>", var6, "<kit>", var5.getFancyName()));
                }
            }
        }
        if (this.plugin.getConfiguration().getBoolean("show-stats.global-elo")) {
            int var12 = DefaultPlayerStats.getStats(var2).getGlobalElo();
            this.plugin.sendMessage(var1, "stats.global-elo", MapUtil.mapOf("<value>", var12 + ""));
        }
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4.length == 0) {
                this.formatStats(var5, var5.getUniqueId(), var5.getName());
            }
            if (var4.length > 0) {
                Player var6 = Bukkit.getPlayer(var4[0]);
                if (var6 != null) {
                    this.formatStats(var5, var6.getUniqueId(), var6.getName());
                } else if (!this.plugin.getConfiguration().getBoolean("offline-player-stats")) {
                    this.plugin.sendMessage(var5, "not-online");
                } else {
                    Scheduler.runAsync(
                            () -> {
                                OfflinePlayer var3x = Bukkit.getOfflinePlayer(var4[0]);
                                Scheduler.runSync(
                                        () -> {
                                            if (var5 != null) {
                                                if (!var3x.hasPlayedBefore()) {
                                                    this.plugin.sendMessage(var5, "has-not-played");
                                                } else {
                                                    this.formatStats(
                                                            var5,
                                                            var3x.getUniqueId(),
                                                            var3x.getName());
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
