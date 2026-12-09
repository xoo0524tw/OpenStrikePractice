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

    public DatabaseManager(StrikePractice var1) {
        this.plugin = var1;
        startingElo = var1.getConfiguration().getInt("starting-elo");
        this.querier =
                var1.isMySQL ? new SQLDatabaseQuerier(var1) : new FlatFileDatabaseQuerier(var1);
        this.querier.initialize();
    }

    public DatabaseQuerier getQuerier() {
        return this.querier;
    }

    public void warnRestartDatabase() {
        Bukkit.broadcast(
                ChatColor.RED + "Restart the server to avoid problems with the database!",
                Permission.ADMIN.getNode());
    }

    public void saveStats(PlayerStats var1) {
        this.querier.saveStats(var1);
    }

    public void saveStat(UUID var1, String var2, int var3) {
        this.querier.saveStat(var1, var2, var3);
    }

    public void loadStats(PlayerStats var1) {
        this.querier.loadStats(var1);
    }

    public int getStat(UUID var1, String var2) {
        return this.querier.getStat(var1, var2);
    }

    public LinkedHashMap<String, Double> getTopStats(String var1, int var2) {
        return this.querier.getTopStats(var1, var2);
    }

    public LinkedHashMap<String, Double> getTopWins(BattleKit var1, int var2) {
        return this.querier.getTopWins(var1, var2);
    }

    public LinkedHashMap<String, Double> getTopLosses(BattleKit var1, int var2) {
        return this.querier.getTopLosses(var1, var2);
    }

    public LinkedHashMap<String, Double> getTopWins(int var1) {
        return this.getTopWins(null, var1);
    }

    public LinkedHashMap<String, Double> getTopLosses(int var1) {
        return this.getTopLosses(null, var1);
    }

    public void updatePlayerName(Player var1) {
        this.querier.loadPlayer(var1);
    }

    public void executeQueryAsync(String var1, Object... var2) {
        Scheduler.runAsync(() -> this.executeQuery(var1, var2));
    }

    public void executeQuery(String var1, Object... var2) {
        try {
            SPDebugger.debug("query " + var1 + ", args: " + Arrays.toString(var2));
            this.plugin.mySQL.query(var1, var2);
            SPDebugger.debug("query finish");
        } catch (Exception var4) {
            var4.printStackTrace();
        }
    }
}
