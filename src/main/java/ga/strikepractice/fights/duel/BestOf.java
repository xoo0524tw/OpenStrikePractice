package ga.strikepractice.fights.duel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

@APIClass
public class BestOf {
    private static final int DEFAULT_NEXT_ROUND_DELAY = 60;
    private static final String CONFIG_PATH_NEXT_ROUND_DELAY = "next-round-delay";
    private int currentRound = 1;
    private final int rounds;
    private final Map<UUID, Integer> wins = new HashMap<>(2);

    public BestOf(int rounds) {
        this.rounds = rounds;
    }

    public static int getTicksBeforeNextRound() {
        StrikePractice plugin = StrikePractice.getInstance();
        int ticks = 60;
        if (plugin != null && plugin.getConfiguration() != null) {
            ticks = plugin.getConfiguration().getInt("next-round-delay", 60);
        }
        return Math.max(1, ticks);
    }

    public boolean handleWin(UUID playerId) {
        int wins = this.wins.getOrDefault(playerId, 0) + 1;
        this.wins.put(playerId, wins);
        int majority = this.rounds / 2;
        this.currentRound++;
        return wins > majority;
    }

    public void message(Player recipient, Player opponent) {
        this.sendMessage(recipient, opponent);
        this.sendMessage(opponent, recipient);
    }

    private void sendMessage(Player recipient, Player opponent) {
        StrikePractice.getInstance().sendMessage(recipient, "best-of-round",
                MapUtil.mapOf("<player1>", recipient.getName(), "<player2>",
                opponent.getName(), "<total_rounds>", this.rounds, "<round>", this.currentRound,
        "<player1_wins>", this.wins.getOrDefault(recipient.getUniqueId(), 0),
                "<player2_wins>", this.wins.getOrDefault(opponent.getUniqueId(), 0)));
    }

    public void message(Player player, UUID playerId, String message) {
        StrikePractice plugin = StrikePractice.getInstance();
        plugin.sendMessage(player, "best-of-round", MapUtil.mapOf("<player1>", player.getName(), "<player2>",
                message, "<total_rounds>", this.rounds, "<round>", this.currentRound, "<player1_wins>",
        this.wins.getOrDefault(player.getUniqueId(), 0), "<player2_wins>", this.wins.getOrDefault(playerId, 0)));
    }

    public int getRounds() {
        return this.rounds;
    }

    public int getCurrentRound() {
        return this.currentRound;
    }

    @Deprecated
    public HashMap<UUID, Integer> getWins() {
        return (HashMap<UUID, Integer>) this.wins;
    }

    public Map<UUID, Integer> getRoundsWon() {
        return this.wins;
    }

    public int getWins(Player player) {
        return this.wins.getOrDefault(player.getUniqueId(), 0);
    }

    public int getWins(UUID playerId) {
        return this.wins.getOrDefault(playerId, 0);
    }

    public int getBotWins(Player player) {
        for (Entry<UUID, Integer> entry : this.wins.entrySet()) {
            if (!player.getUniqueId().equals(entry.getKey())) {
                return entry.getValue();
            }
        }
        return 0;
    }

    public boolean endsNow(UUID playerId) {
        if (this.rounds == 1) {
            return true;
        }
        for (Entry<UUID, Integer> entry : this.wins.entrySet()) {
            if (!(entry.getKey()).equals(playerId)) {
                int entryValue = entry.getValue();
                int majority = this.rounds / 2;
                return entryValue + 1 > majority;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return "BestOf{currentRound=" + this.currentRound + ", rounds=" + this.rounds + ", wins=" + this.wins + 125;
    }
}
