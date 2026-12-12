package ga.strikepractice.data;

import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.stats.PlayerStats;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.UUID;

public interface DatabaseQuerier {
    LinkedHashMap<String, Double> getTopStats(String statName, int limit);

    LinkedHashMap<String, Double> getTopWins(BattleKit kit, int limit);

    LinkedHashMap<String, Double> getTopLosses(BattleKit kit, int limit);

    int getStat(UUID playerId, String statName);

    void loadStats(PlayerStats playerStats);

    void saveStat(UUID playerId, String statName, int statValue);

    void saveStats(PlayerStats playerStats);

    void loadPlayer(Player player);

    default int countWins(UUID playerId, BattleKit kit) {
        Bukkit.getLogger().warning("The current database in use does not support #countWins (or the placeholders)");
        return 0;
    }

    default int countLosses(UUID playerId, BattleKit kit) {
        Bukkit.getLogger()
                .warning("The current database in use does not support #countLosses (or the placeholders)");
        return 0;
    }

    default int countWinStreak(UUID playerId, BattleKit kit) {
        Bukkit.getLogger()
                .warning("The current database in use does not support #countWinStreak (or the placeholders)");
        return 0;
    }

    default void initialize() {}
}
