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
        boolean useMySQL = StrikePractice.getInstance().isMySQL;
        if (!(useMySQL || !loadFromCacheFile())) {
            return;
        }

        StrikePractice plugin = StrikePractice.getInstance();
        long now = System.currentTimeMillis();
        if (useMySQL) {
            Bukkit.getLogger().info("Loading top stats from the SQL database...");
        } else {
            Bukkit.getLogger().warning(
                    "Loading top stats from flatfile database. This is only done once and may take a while.");
        }
        topStats.put("brackets", plugin.getDatabaseManager().getTopStats("brackets", 10));
        topStats.put("deaths", plugin.getDatabaseManager().getTopStats("deaths", 10));
        topStats.put("global_elo", plugin.getDatabaseManager().getTopStats("global_elo", 10));
        topStats.put("kills", plugin.getDatabaseManager().getTopStats("kills", 10));
        topStats.put("lms", plugin.getDatabaseManager().getTopStats("lms", 10));
        topStats.put("party_vs_party_wins", plugin.getDatabaseManager().getTopStats("party_vs_party_wins", 10));
        topStats.put("wins", plugin.getDatabaseManager().getTopWins(10));
        topStats.put("losses", plugin.getDatabaseManager().getTopLosses(10));
        for (BattleKit kit : plugin.kits) {
            if (kit.isElo()) {
                String eloColumn = Stats.eloColumn(kit.getName());
                topStats.put(eloColumn, plugin.getDatabaseManager().getTopStats(eloColumn, 10));
            }
            topStats.put("wins", plugin.getDatabaseManager().getTopWins(kit, 10));
            topStats.put("losses", plugin.getDatabaseManager().getTopLosses(kit, 10));
        }
        saveToCacheFile();
        Bukkit.getLogger().info("Top stats loaded in " + (System.currentTimeMillis() - now) + " ms.");
    }

    private static boolean loadFromCacheFile() {
        try {
            if (!createCacheFileIfMissing()) {
                File file = new File(StrikePractice.getInstance().getDataFolder(), "top_stats_cache.json");
                Gson gson = new Gson();
                Map<String, LinkedHashMap<String, Double>> cachedStats =
                        gson.fromJson(new JsonReader(new FileReader(file)), CACHE_TYPE);
                if (cachedStats != null && !cachedStats.isEmpty()) {
                    topStats = cachedStats;
                    return true;
                }
            }
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to load top stats cache");
            failure.printStackTrace();
        }
        return false;
    }

    private static void saveToCacheFile() {
        if (!(!StrikePractice.getInstance().isMySQL && topStats != null)) {
            return;
        }

        try {
            createCacheFileIfMissing();
            FileWriter fileWriter = new FileWriter(new File(StrikePractice.getInstance().getDataFolder(),
                    "top_stats_cache.json"));
            try {
                Gson gson = new GsonBuilder().setPrettyPrinting().create();
                gson.toJson(topStats, fileWriter);
            } catch (Throwable failure) {
                try {
                    fileWriter.close();
                } catch (Throwable throwable) {
                    if (throwable != failure) {
                        failure.addSuppressed(throwable);
                    }
                }
                throw failure;
            }
            fileWriter.close();
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to update top stats cache");
            failure.printStackTrace();
        }
    }

    private static boolean createCacheFileIfMissing() {
        File file = new File(StrikePractice.getInstance().getDataFolder(), "top_stats_cache.json");
        if (!file.exists()) {
            try {
                return file.createNewFile();
            } catch (IOException ioException) {
                Bukkit.getLogger().info("Failed to create stats cache file");
                ioException.printStackTrace();
            }
        }
        return false;
    }

    public static void updatePlayerStats(PlayerStats playerStats) {
        if (playerStats.getUUID() == null) {
            return;
        }

        Player player = Bukkit.getPlayer(playerStats.getUUID());
        if (player == null) {
            return;
        }

        String name = player.getName();
        updateStatEntry("brackets", playerStats.getBracketsWins(), name);
        updateStatEntry("deaths", playerStats.getDeaths(), name);
        updateStatEntry("kills", playerStats.getKills(), name);
        updateStatEntry("lms", playerStats.getLMSWins(), name);
        updateStatEntry("party_vs_party_wins", playerStats.getPartyVsPartyWins(), name);
        updateStatEntry("global_elo", playerStats.getGlobalElo(), name);
        playerStats.getWins().requestUpdate(wins -> updateStatEntry("wins", wins.intValue(), name), 30000L);
        playerStats.getLosses().requestUpdate(losses -> updateStatEntry("losses", losses.intValue(), name), 30000L);
        for (BattleKit kit : StrikePractice.getInstance().kits) {
            String displayName = kit.getName();
            String eloColumn = Stats.eloColumn(displayName);
            playerStats.getWins(kit)
                    .requestUpdate(wins -> updateStatEntry("wins_" + displayName, wins.intValue(), name), 30000L);
            playerStats.getLosses(kit).requestUpdate(losses ->
                    updateStatEntry("losses_" + displayName, losses.intValue(), name), 30000L);
            if (kit.isElo()) {
                updateStatEntry(eloColumn, playerStats.getElo(displayName), name);
            }
        }
        saveToCacheFile();
    }

    private static void updateStatEntry(String statName, double score, String playerName) {
        LinkedHashMap<String, Double> scoresByPlayer = topStats.getOrDefault(statName, new LinkedHashMap<>(0));
        LinkedHashMap<String, Double> sortedEntries;
        synchronized (scoresByPlayer) {
            sortedEntries = new LinkedHashMap<>(scoresByPlayer);
        }
        sortedEntries.put(playerName, score);
        trimAndSortTop(sortedEntries, 10);
        topStats.put(statName, sortedEntries);
    }

    private static void trimAndSortTop(LinkedHashMap<String, Double> scoresByPlayer, int limit) {
        ArrayList<Entry<String, Double>> rankedScores = new ArrayList<>(scoresByPlayer.entrySet());
        Comparator<Entry<String, Double>> comparator = Comparator.comparingDouble(Entry::getValue);
        rankedScores.sort(comparator.reversed());
        scoresByPlayer.clear();
        int count = 0;
        for (Entry<String, Double> entry : rankedScores) {
            scoresByPlayer.put(entry.getKey(), entry.getValue());
            if (++count > limit) {
                break;
            }
        }
    }
}
