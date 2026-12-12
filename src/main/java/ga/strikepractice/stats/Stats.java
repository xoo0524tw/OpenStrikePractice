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

    public static String eloColumn(BattleKit kit) {
        return eloColumn(kit.getName());
    }

    public static String elo(String kitName) {
        return eloColumn(kitName);
    }

    public static String eloColumn(String kitName) {
        if (!kitName.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid kit name: " + kitName);
        }
        return "elo_" + kitName;
    }

    public static List<String> allStatsColumns() {
        ArrayList<String> columns = new ArrayList<>();
        columns.add("kills");
        columns.add("deaths");
        columns.add("lms");
        columns.add("party_vs_party_wins");
        columns.add("brackets");
        columns.add("global_elo");
        columns.add("juggernaut");
        columns.add("sumo_wins");
        for (BattleKit kit : StrikePractice.getInstance().kits) {
            if (kit.isElo()) {
                columns.add(eloColumn(kit));
            }
        }
        return columns;
    }
}
