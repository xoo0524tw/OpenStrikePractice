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

    public BestOf(int var1) {
        this.rounds = var1;
    }

    public static int getTicksBeforeNextRound() {
        StrikePractice var0 = StrikePractice.getInstance();
        int var1 = 60;
        if (var0 != null && var0.getConfiguration() != null) {
            var1 = var0.getConfiguration().getInt("next-round-delay", 60);
        }
        return Math.max(1, var1);
    }

    public boolean handleWin(UUID var1) {
        int var2 = this.wins.getOrDefault(var1, 0) + 1;
        this.wins.put(var1, var2);
        int var3 = this.rounds / 2;
        this.currentRound++;
        return var2 > var3;
    }

    public void message(Player var1, Player var2) {
        this.sendMessage(var1, var2);
        this.sendMessage(var2, var1);
    }

    private void sendMessage(Player var1, Player var2) {
        StrikePractice.getInstance()
                .sendMessage(
                        var1,
                        "best-of-round",
                        MapUtil.mapOf(
                                "<player1>",
                                var1.getName(),
                                "<player2>",
                                var2.getName(),
                                "<total_rounds>",
                                this.rounds,
                                "<round>",
                                this.currentRound,
                                "<player1_wins>",
                                this.wins.getOrDefault(var1.getUniqueId(), 0),
                                "<player2_wins>",
                                this.wins.getOrDefault(var2.getUniqueId(), 0)));
    }

    public void message(Player var1, UUID var2, String var3) {
        StrikePractice var4 = StrikePractice.getInstance();
        var4.sendMessage(
                var1,
                "best-of-round",
                MapUtil.mapOf(
                        "<player1>",
                        var1.getName(),
                        "<player2>",
                        var3,
                        "<total_rounds>",
                        this.rounds,
                        "<round>",
                        this.currentRound,
                        "<player1_wins>",
                        this.wins.getOrDefault(var1.getUniqueId(), 0),
                        "<player2_wins>",
                        this.wins.getOrDefault(var2, 0)));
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

    public int getWins(Player var1) {
        return this.wins.getOrDefault(var1.getUniqueId(), 0);
    }

    public int getWins(UUID var1) {
        return this.wins.getOrDefault(var1, 0);
    }

    public int getBotWins(Player var1) {
        for (Entry var3 : this.wins.entrySet()) {
            if (!var1.getUniqueId().equals(var3.getKey())) {
                return (Integer) var3.getValue();
            }
        }
        return 0;
    }

    public boolean endsNow(UUID var1) {
        if (this.rounds == 1) {
            return true;
        }
        for (Entry var3 : this.wins.entrySet()) {
            if (!((UUID) var3.getKey()).equals(var1)) {
                int var4 = (Integer) var3.getValue();
                int var5 = this.rounds / 2;
                return var4 + 1 > var5;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return "BestOf{currentRound="
                + this.currentRound
                + ", rounds="
                + this.rounds
                + ", wins="
                + this.wins
                + 125;
    }
}
