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

    public EloReward(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onFightEnd(DuelEndEvent event) {
        Player winner = event.getWinner();
        if (!(winner != null && event.getFight() != null && event.getFight().getKit() != null
                && event.getFight().getKit().isElo())) {
            return;
        }

        DefaultPlayerStats stats = DefaultPlayerStats.getStats(winner.getUniqueId());
        int globalElo = stats.getGlobalElo();
        Scheduler.runLater(() -> {
            if (winner != null) {
                DefaultPlayerStats opponentStats = DefaultPlayerStats.getStats(winner.getUniqueId());
                int opponentGlobalElo = opponentStats.getGlobalElo();
                ArrayList<String> commands = new ArrayList<>();
                for (String command : this.plugin.getConfiguration().getSection("elo-rewards")
                        .getRoutesAsStrings(false)) {
                    int eloRewards = this.plugin.getConfiguration().getInt("elo-rewards." + command + ".elo");
                    if (opponentGlobalElo >= eloRewards && globalElo < eloRewards) {
                        for (String currentCommand : this.plugin.getConfiguration()
                                .getStringList("elo-rewards." + command + ".commands")) {
                            commands.add(currentCommand.replace("<level>", command)
                                    .replace("<player>", winner.getName())
                                    .replace("<player_elo>", opponentGlobalElo + "")
                                    .replace("<required_elo>", eloRewards + ""));
                        }
                    }
                }
                if (!commands.isEmpty()) {
                    for (String command : (Iterable<String>) (commands)) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
                    }
                }
            }
        },
        5L);
    }
}
