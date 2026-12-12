package ga.strikepractice.data;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.data.flatfile.FlatFileDatabaseQuerier;
import ga.strikepractice.data.sql.SQLDatabaseQuerier;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.stats.PlayerStats;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.UUID;

public class DatabaseManager {
    public static int startingElo;
    private final StrikePractice plugin;
    private final DatabaseQuerier querier;

    public DatabaseManager(StrikePractice plugin) {
        this.plugin = plugin;
        startingElo = plugin.getConfiguration().getInt("starting-elo");
        this.querier = plugin.isMySQL ? new SQLDatabaseQuerier(plugin) : new FlatFileDatabaseQuerier(plugin);
        this.querier.initialize();
    }

    public DatabaseQuerier getQuerier() {
        return this.querier;
    }

    public void warnRestartDatabase() {
        Bukkit.broadcast(ChatColor.RED + "Restart the server to avoid problems with the database!",
                Permission.ADMIN.getNode());
    }

    public void saveStats(PlayerStats playerStats) {
        this.querier.saveStats(playerStats);
    }

    public void saveStat(UUID playerId, String statName, int statValue) {
        this.querier.saveStat(playerId, statName, statValue);
    }

    public void loadStats(PlayerStats playerStats) {
        this.querier.loadStats(playerStats);
    }

    public int getStat(UUID playerId, String statName) {
        return this.querier.getStat(playerId, statName);
    }

    public LinkedHashMap<String, Double> getTopStats(String statName, int limit) {
        return this.querier.getTopStats(statName, limit);
    }

    public LinkedHashMap<String, Double> getTopWins(BattleKit kit, int limit) {
        return this.querier.getTopWins(kit, limit);
    }

    public LinkedHashMap<String, Double> getTopLosses(BattleKit kit, int limit) {
        return this.querier.getTopLosses(kit, limit);
    }

    public LinkedHashMap<String, Double> getTopWins(int limit) {
        return this.getTopWins(null, limit);
    }

    public LinkedHashMap<String, Double> getTopLosses(int limit) {
        return this.getTopLosses(null, limit);
    }

    public void updatePlayerName(Player player) {
        this.querier.loadPlayer(player);
    }

    public void executeQueryAsync(String sql, Object... parameters) {
        Scheduler.runAsync(() -> this.executeQuery(sql, parameters));
    }

    public void executeQuery(String sql, Object... parameters) {
        try {
            SPDebugger.debug("query " + sql + ", args: " + Arrays.toString(parameters));
            this.plugin.mySQL.query(sql, parameters);
            SPDebugger.debug("query finish");
        } catch (Exception failure) {
            failure.printStackTrace();
        }
    }
}
