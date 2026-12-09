package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.ArrayList;

public class EloReward implements Listener {
    private final StrikePractice plugin;

    public EloReward(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onFightEnd(DuelEndEvent var1) {
        Player var2 = var1.getWinner();
        if (var2 != null
                && var1.getFight() != null
                && var1.getFight().getKit() != null
                && var1.getFight().getKit().isElo()) {
            DefaultPlayerStats var3 = DefaultPlayerStats.getStats(var2.getUniqueId());
            int var4 = var3.getGlobalElo();
            Scheduler.runLater(
                    () -> {
                        if (var2 != null) {
                            DefaultPlayerStats var3x =
                                    DefaultPlayerStats.getStats(var2.getUniqueId());
                            int var4x = var3x.getGlobalElo();
                            ArrayList var5 = new ArrayList();
                            for (String var7 :
                                    this.plugin
                                            .getConfiguration()
                                            .getSection("elo-rewards")
                                            .getRoutesAsStrings(false)) {
                                int var8 =
                                        this.plugin
                                                .getConfiguration()
                                                .getInt("elo-rewards." + var7 + ".elo");
                                if (var4x >= var8 && var4 < var8) {
                                    for (String var10 :
                                            this.plugin
                                                    .getConfiguration()
                                                    .getStringList(
                                                            "elo-rewards." + var7 + ".commands")) {
                                        var5.add(
                                                var10.replace("<level>", var7)
                                                        .replace("<player>", var2.getName())
                                                        .replace("<player_elo>", var4x + "")
                                                        .replace("<required_elo>", var8 + ""));
                                    }
                                }
                            }
                            if (!var5.isEmpty()) {
                                for (String var12 : (Iterable<String>) (var5)) {
                                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), var12);
                                }
                            }
                        }
                    },
                    5L);
        }
    }
}
