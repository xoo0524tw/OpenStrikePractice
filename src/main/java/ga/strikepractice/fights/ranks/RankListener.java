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

    public RankListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent event) {
        Scheduler.runAsync(() -> {
            if (event.getFight().getKit() != null && event.getFight().getKit().isElo()) {
                final Player winner = event.getWinner();
                final Player loser = event.getLoser();
                final RankManager rankManager = this.plugin.getRankManager();
                if (rankManager.sendEverytime()) {
                    rankManager.sendMessage(winner);
                    rankManager.sendMessage(loser);
                } else {
                    final Rank previousWinnerRank = rankManager.getRank(winner);
                    final Rank previousLoserRank = rankManager.getRank(loser);
                    (new BukkitRunnable() {
                        public void run() {
                            if (winner != null) {
                                Rank currentWinnerRank = rankManager.getRank(winner);
                                if (previousWinnerRank != currentWinnerRank) {
                                    rankManager.sendRankMessage(winner, currentWinnerRank);
                                }
                            }
                            if (loser == null) {
                                return;
                            }

                            Rank currentLoserRank = rankManager.getRank(loser);
                            if (previousLoserRank != currentLoserRank) {
                                rankManager.sendRankMessage(loser, currentLoserRank);
                            }
                        }
                    }).runTaskLaterAsynchronously(this.plugin, 5L);
                }
            }
        });
    }
}
