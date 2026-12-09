package ga.strikepractice.fights.ranks;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitRunnable;

public class RankListener implements Listener {

    private final StrikePractice plugin;

    public RankListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent var1) {
        Scheduler.runAsync(
                () -> {
                    if (var1.getFight().getKit() != null && var1.getFight().getKit().isElo()) {
                        final Player var2 = var1.getWinner();
                        final Player var3 = var1.getLoser();
                        final RankManager var4 = this.plugin.getRankManager();
                        if (var4.sendEverytime()) {
                            var4.sendMessage(var2);
                            var4.sendMessage(var3);
                        } else {
                            final Rank var5 = var4.getRank(var2);
                            final Rank var6 = var4.getRank(var3);
                            (new BukkitRunnable() {

                                        public void run() {
                                            if (var2 != null) {
                                                Rank var1x = var4.getRank(var2);
                                                if (var5 != var1x) {
                                                    var4.sendRankMessage(var2, var1x);
                                                }
                                            }
                                            if (var3 != null) {
                                                Rank var2x = var4.getRank(var3);
                                                if (var6 != var2x) {
                                                    var4.sendRankMessage(var3, var2x);
                                                }
                                            }
                                        }
                                    })
                                    .runTaskLaterAsynchronously(this.plugin, 5L);
                        }
                    }
                });
    }
}
