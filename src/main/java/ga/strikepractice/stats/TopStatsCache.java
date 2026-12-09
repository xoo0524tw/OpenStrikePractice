package ga.strikepractice.stats;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

public class TopStatsCache {

    private static final String CACHE_FILE_NAME = "top_stats_cache.json";

    private static final boolean DEBUG = false;

    private static final Type CACHE_TYPE =
            (new TypeToken<Map<String, LinkedHashMap<String, Double>>>() {}).getType();

    private static Map<String, LinkedHashMap<String, Double>> topStats = new ConcurrentHashMap<>();

    public static Map<String, LinkedHashMap<String, Double>> getTopStats() {
        return topStats;
    }

    public static void loadTopStats() {
        boolean var0 = StrikePractice.getInstance().isMySQL;
        if (var0 || !loadFromCacheFile()) {
            StrikePractice var1 = StrikePractice.getInstance();
            long var2 = System.currentTimeMillis();
            if (var0) {
                Bukkit.getLogger().info("Loading top stats from the SQL database...");
            } else {
                Bukkit.getLogger()
                        .warning(
                                "Loading top stats from flatfile database. This is only done once and may take a while.");
            }
            topStats.put("brackets", var1.getDatabaseManager().getTopStats("brackets", 10));
            topStats.put("deaths", var1.getDatabaseManager().getTopStats("deaths", 10));
            topStats.put("global_elo", var1.getDatabaseManager().getTopStats("global_elo", 10));
            topStats.put("kills", var1.getDatabaseManager().getTopStats("kills", 10));
            topStats.put("lms", var1.getDatabaseManager().getTopStats("lms", 10));
            topStats.put(
                    "party_vs_party_wins",
                    var1.getDatabaseManager().getTopStats("party_vs_party_wins", 10));
            topStats.put("wins", var1.getDatabaseManager().getTopWins(10));
            topStats.put("losses", var1.getDatabaseManager().getTopLosses(10));
            for (BattleKit var5 : var1.kits) {
                if (var5.isElo()) {
                    String var6 = Stats.eloColumn(var5.getName());
                    topStats.put(var6, var1.getDatabaseManager().getTopStats(var6, 10));
                }
                topStats.put("wins", var1.getDatabaseManager().getTopWins(var5, 10));
                topStats.put("losses", var1.getDatabaseManager().getTopLosses(var5, 10));
            }
            saveToCacheFile();
            Bukkit.getLogger()
                    .info("Top stats loaded in " + (System.currentTimeMillis() - var2) + " ms.");
        }
    }

    private static boolean loadFromCacheFile() {
        try {
            if (!createCacheFileIfMissing()) {
                File var0 =
                        new File(
                                StrikePractice.getInstance().getDataFolder(),
                                "top_stats_cache.json");
                Gson var1 = new Gson();
                Map var2 = (Map) var1.fromJson(new JsonReader(new FileReader(var0)), CACHE_TYPE);
                if (var2 != null && !var2.isEmpty()) {
                    topStats = var2;
                    return true;
                }
            }
        } catch (Exception var3) {
            Bukkit.getLogger().warning("Failed to load top stats cache");
            var3.printStackTrace();
        }
        return false;
    }

    private static void saveToCacheFile() {
        if (!StrikePractice.getInstance().isMySQL && topStats != null) {
            try {
                createCacheFileIfMissing();
                FileWriter var0 =
                        new FileWriter(
                                new File(
                                        StrikePractice.getInstance().getDataFolder(),
                                        "top_stats_cache.json"));
                try {
                    Gson var1 = new GsonBuilder().setPrettyPrinting().create();
                    var1.toJson(topStats, var0);
                } catch (Throwable var4) {
                    try {
                        var0.close();
                    } catch (Throwable var3) {
                        var4.addSuppressed(var3);
                    }
                    throw var4;
                }
                var0.close();
            } catch (Exception var5) {
                Bukkit.getLogger().warning("Failed to update top stats cache");
                var5.printStackTrace();
            }
        }
    }

    private static boolean createCacheFileIfMissing() {
        File var0 = new File(StrikePractice.getInstance().getDataFolder(), "top_stats_cache.json");
        if (!var0.exists()) {
            try {
                return var0.createNewFile();
            } catch (IOException var2) {
                Bukkit.getLogger().info("Failed to create stats cache file");
                var2.printStackTrace();
            }
        }
        return false;
    }

    public static void updatePlayerStats(PlayerStats var0) {
        if (var0.getUUID() != null) {
            Player var1 = Bukkit.getPlayer(var0.getUUID());
            if (var1 != null) {
                String var2 = var1.getName();
                updateStatEntry("brackets", var0.getBracketsWins(), var2);
                updateStatEntry("deaths", var0.getDeaths(), var2);
                updateStatEntry("kills", var0.getKills(), var2);
                updateStatEntry("lms", var0.getLMSWins(), var2);
                updateStatEntry("party_vs_party_wins", var0.getPartyVsPartyWins(), var2);
                updateStatEntry("global_elo", var0.getGlobalElo(), var2);
                int var3 = 30000;
                var0.getWins()
                        .requestUpdate(
                                var1x -> updateStatEntry("wins", var1x.intValue(), var2), 30000L);
                var0.getLosses()
                        .requestUpdate(
                                var1x -> updateStatEntry("losses", var1x.intValue(), var2), 30000L);
                for (BattleKit var5 : StrikePractice.getInstance().kits) {
                    String var6 = var5.getName();
                    String var7 = Stats.eloColumn(var6);
                    var0.getWins(var5)
                            .requestUpdate(
                                    var2x ->
                                            updateStatEntry("wins_" + var6, var2x.intValue(), var2),
                                    30000L);
                    var0.getLosses(var5)
                            .requestUpdate(
                                    var2x ->
                                            updateStatEntry(
                                                    "losses_" + var6, var2x.intValue(), var2),
                                    30000L);
                    if (var5.isElo()) {
                        updateStatEntry(var7, var0.getElo(var6), var2);
                    }
                }
                saveToCacheFile();
            }
        }
    }

    private static void updateStatEntry(String var0, double var1, String var3) {
        int var4 = 10;
        LinkedHashMap var5 = topStats.getOrDefault(var0, new LinkedHashMap<>(0));
        LinkedHashMap var6;
        synchronized (var5) {
            var6 = new LinkedHashMap(var5);
        }
        var6.put(var3, var1);
        trimAndSortTop(var6, 10);
        topStats.put(var0, var6);
    }

    private static void trimAndSortTop(LinkedHashMap<String, Double> var0, int var1) {
        ArrayList var2 = new ArrayList(var0.entrySet());
        Comparator<Entry<String, Double>> var3 = Comparator.comparingDouble(Entry::getValue);
        var2.sort(var3.reversed());
        var0.clear();
        int var4 = 0;
        for (Entry var6 : (Iterable<Entry>) (var2)) {
            var0.put((String) var6.getKey(), (Double) var6.getValue());
            if (++var4 > var1) {
                break;
            }
        }
    }
}
