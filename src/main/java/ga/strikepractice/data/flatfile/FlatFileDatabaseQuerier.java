package ga.strikepractice.data.flatfile;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.data.DatabaseManager;
import ga.strikepractice.data.DatabaseQuerier;
import ga.strikepractice.stats.PlayerStats;
import ga.strikepractice.stats.Stats;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.stream.Collectors;

public class FlatFileDatabaseQuerier implements DatabaseQuerier {
    private final StrikePractice plugin;

    public FlatFileDatabaseQuerier(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @Override
    public LinkedHashMap<String, Double> getTopStats(String statName, int limit) {
        LinkedHashMap<String, Double> scoresByPlayer = new LinkedHashMap<>();
        if (!this.plugin.getConfiguration().getBoolean("top-placeholders-require-mysql")) {
            HashMap<String, Double> scores = new HashMap<>();
            File file = new File(this.plugin.getDataFolder(), "playerdata");
            if (!file.exists()) {
                return scoresByPlayer;
            }
            for (File currentFile : file.listFiles()) {
                try {
                    YamlConfiguration config = YamlConfiguration.loadConfiguration(currentFile);
                    if (config != null) {
                        Object stats = config.get("stats." + statName);
                        String username = config.getString("username");
                        if (stats != null && username != null) {
                            if (stats instanceof Double) {
                                scores.put(username, (Double) stats);
                            } else if (stats instanceof Integer) {
                                int score = (Integer) stats;
                                scores.put(username, (double) score);
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            scoresByPlayer = scores.entrySet().stream()
                    .sorted(Entry.comparingByValue(Comparator.reverseOrder())).limit(10L).collect(Collectors.toMap(
                    Entry::getKey, Entry::getValue, (firstScore, secondScore) -> firstScore, LinkedHashMap::new));
        }
        return scoresByPlayer;
    }

    @Override
    public LinkedHashMap<String, Double> getTopLosses(BattleKit kit, int limit) {
        Bukkit.getLogger()
                .warning("The current database in use does not support #getTopStatsLosses (or the placeholders)");
        return new LinkedHashMap<>();
    }

    @Override
    public LinkedHashMap<String, Double> getTopWins(BattleKit kit, int limit) {
        Bukkit.getLogger()
                .warning("The current database in use does not support #getTopStatsWins (or the placeholders)");
        return new LinkedHashMap<>();
    }

    @Override
    public int getStat(UUID playerId, String statName) {
        File file = new File(this.plugin.getDataFolder(),
                "playerdata" + File.separator + playerId.toString() + ".yml");
        if (file.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            if (config != null && config.get("stats." + statName) != null) {
                return config.getInt("stats." + statName);
            }
        }
        return statName.startsWith("elo_") ? DatabaseManager.startingElo : 0;
    }

    @Override
    public void loadStats(PlayerStats playerStats) {
        File file = new File(this.plugin.getDataFolder(),
                "playerdata" + File.separator + playerStats.getUUID().toString() + ".yml");
        if (!file.exists()) {
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        playerStats.setBracketsWins(config.getInt("stats.brackets"));
        playerStats.setDeaths(config.getInt("stats.deaths"));
        playerStats.setKills(config.getInt("stats.kills"));
        playerStats.setLmsWins(config.getInt("stats.lms"));
        playerStats.setPartyVsPartyWins(config.getInt("stats.party_vs_party_wins"));
        HashMap<String, Integer> ratings = new HashMap<>();
        for (BattleKit kit : this.plugin.kits) {
            if (kit.isElo()) {
                String eloColumn = Stats.eloColumn(kit);
                if (config.get("stats." + eloColumn) != null) {
                    ratings.put(eloColumn, config.getInt("stats." + eloColumn));
                } else {
                    ratings.put(eloColumn, DatabaseManager.startingElo);
                }
            }
        }
        playerStats.setPlayerElos(ratings);
    }

    @Override
    public void saveStat(UUID playerId, String statName, int statValue) {
        File file = new File(this.plugin.getDataFolder(),
                "playerdata" + File.separator + playerId.toString() + ".yml");
        if (file.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            config.set("stats." + statName, statValue);
            try {
                config.save(file);
            } catch (IOException ioException) {
                ioException.printStackTrace();
            }
        } else {
            PlayerDataFile playerDataFile = new PlayerDataFile(this.plugin, playerId);
            YamlConfiguration config = playerDataFile.getConfig();
            config.set("stats." + statName, statValue);
            playerDataFile.save();
        }
    }

    @Override
    public void saveStats(PlayerStats playerStats) {
        UUID playerId = playerStats.getUUID();
        File file = new File(this.plugin.getDataFolder(),
                "playerdata" + File.separator + playerId.toString() + ".yml");
        YamlConfiguration config;
        if (!file.exists()) {
            PlayerDataFile playerDataFile = new PlayerDataFile(this.plugin, playerId);
            config = playerDataFile.getConfig();
        } else {
            config = YamlConfiguration.loadConfiguration(file);
        }
        config.set("stats.brackets", playerStats.getBracketsWins());
        config.set("stats.kills", playerStats.getKills());
        config.set("stats.deaths", playerStats.getDeaths());
        config.set("stats.lms", playerStats.getLMSWins());
        config.set("stats.party_vs_party_wins", playerStats.getPartyVsPartyWins());
        config.set("stats.global_elo", playerStats.getGlobalElo());
        config.set("stats.sumo_wins", playerStats.getSumoWins());
        config.set("stats.juggernaut", playerStats.getJuggernautWins());
        for (BattleKit kit : this.plugin.kits) {
            if (kit.isElo()) {
                String eloColumn = Stats.eloColumn(kit);
                config.set("stats." + eloColumn, playerStats.getElo(kit));
            }
        }
        try {
            config.save(file);
        } catch (IOException ioException) {
            ioException.printStackTrace();
        }
    }

    @Override
    public void loadPlayer(Player player) {}
}
