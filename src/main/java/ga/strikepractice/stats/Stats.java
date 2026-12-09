package ga.strikepractice.stats;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;

import java.util.ArrayList;
import java.util.List;

public final class Stats {
    public static final String KILLS = "kills";
    public static final String DEATHS = "deaths";
    public static final String LMS = "lms";
    public static final String PARTY_VS_PARTY_WINS = "party_vs_party_wins";
    public static final String BRACKETS = "brackets";
    public static final String GLOBAL_ELO = "global_elo";
    public static final String JUGGERNAUT_WINS = "juggernaut";
    public static final String SUMO_WINS = "sumo_wins";
    public static final String DUEL_WINS = "wins";
    public static final String DUEL_LOSSES = "losses";

    private Stats() {}

    public static String eloColumn(BattleKit var0) {
        return eloColumn(var0.getName());
    }

    public static String elo(String var0) {
        return eloColumn(var0);
    }

    public static String eloColumn(String var0) {
        if (!var0.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid kit name: " + var0);
        } else {
            return "elo_" + var0;
        }
    }

    public static List<String> allStatsColumns() {
        ArrayList var0 = new ArrayList();
        var0.add("kills");
        var0.add("deaths");
        var0.add("lms");
        var0.add("party_vs_party_wins");
        var0.add("brackets");
        var0.add("global_elo");
        var0.add("juggernaut");
        var0.add("sumo_wins");
        for (BattleKit var2 : StrikePractice.getInstance().kits) {
            if (var2.isElo()) {
                var0.add(eloColumn(var2));
            }
        }
        return var0;
    }
}
