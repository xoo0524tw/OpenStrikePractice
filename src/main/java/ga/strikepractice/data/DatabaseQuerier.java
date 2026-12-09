package ga.strikepractice.data;

import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.stats.PlayerStats;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.UUID;

public interface DatabaseQuerier {

    LinkedHashMap<String, Double> getTopStats(String var1, int var2);

    LinkedHashMap<String, Double> getTopWins(BattleKit var1, int var2);

    LinkedHashMap<String, Double> getTopLosses(BattleKit var1, int var2);

    int getStat(UUID var1, String var2);

    void loadStats(PlayerStats var1);

    void saveStat(UUID var1, String var2, int var3);

    void saveStats(PlayerStats var1);

    void loadPlayer(Player var1);

    default int countWins(UUID var1, BattleKit var2) {
        Bukkit.getLogger()
                .warning(
                        "The current database in use does not support #countWins (or the placeholders)");
        return 0;
    }

    default int countLosses(UUID var1, BattleKit var2) {
        Bukkit.getLogger()
                .warning(
                        "The current database in use does not support #countLosses (or the placeholders)");
        return 0;
    }

    default int countWinStreak(UUID var1, BattleKit var2) {
        Bukkit.getLogger()
                .warning(
                        "The current database in use does not support #countWinStreak (or the placeholders)");
        return 0;
    }

    default void initialize() {}
}
