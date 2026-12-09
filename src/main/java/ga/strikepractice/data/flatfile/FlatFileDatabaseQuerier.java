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

    public FlatFileDatabaseQuerier(StrikePractice var1) {
        this.plugin = var1;
    }

    @Override
    public LinkedHashMap<String, Double> getTopStats(String var1, int var2) {
        LinkedHashMap var3 = new LinkedHashMap();
        if (!this.plugin.getConfiguration().getBoolean("top-placeholders-require-mysql")) {
            HashMap var4 = new HashMap();
            File var5 = new File(this.plugin.getDataFolder(), "playerdata");
            if (!var5.exists()) {
                return var3;
            }
            for (File var9 : var5.listFiles()) {
                try {
                    YamlConfiguration var10 = YamlConfiguration.loadConfiguration(var9);
                    if (var10 != null) {
                        Object var11 = var10.get("stats." + var1);
                        String var12 = var10.getString("username");
                        if (var11 != null && var12 != null) {
                            if (var11 instanceof Double) {
                                var4.put(var12, (Double) var11);
                            } else if (var11 instanceof Integer) {
                                int var13 = (Integer) var11;
                                var4.put(var12, (double) var13);
                            }
                        }
                    }
                } catch (Exception var14) {
                }
            }
            var3 =
                    ((java.util.Map<String, Integer>) var4)
                            .entrySet().stream()
                                    .sorted(Entry.comparingByValue(Comparator.reverseOrder()))
                                    .limit(10L)
                                    .collect(
                                            Collectors.toMap(
                                                    Entry::getKey,
                                                    Entry::getValue,
                                                    (var0, var1x) -> var0,
                                                    LinkedHashMap::new));
        }
        return var3;
    }

    @Override
    public LinkedHashMap<String, Double> getTopLosses(BattleKit var1, int var2) {
        Bukkit.getLogger()
                .warning(
                        "The current database in use does not support #getTopStatsLosses (or the placeholders)");
        return new LinkedHashMap<>();
    }

    @Override
    public LinkedHashMap<String, Double> getTopWins(BattleKit var1, int var2) {
        Bukkit.getLogger()
                .warning(
                        "The current database in use does not support #getTopStatsWins (or the placeholders)");
        return new LinkedHashMap<>();
    }

    @Override
    public int getStat(UUID var1, String var2) {
        File var3 =
                new File(
                        this.plugin.getDataFolder(),
                        "playerdata" + File.separator + var1.toString() + ".yml");
        if (var3.exists()) {
            YamlConfiguration var4 = YamlConfiguration.loadConfiguration(var3);
            if (var4 != null && var4.get("stats." + var2) != null) {
                return var4.getInt("stats." + var2);
            }
        }
        return var2.startsWith("elo_") ? DatabaseManager.startingElo : 0;
    }

    @Override
    public void loadStats(PlayerStats var1) {
        File var2 =
                new File(
                        this.plugin.getDataFolder(),
                        "playerdata" + File.separator + var1.getUUID().toString() + ".yml");
        if (var2.exists()) {
            YamlConfiguration var3 = YamlConfiguration.loadConfiguration(var2);
            var1.setBracketsWins(var3.getInt("stats.brackets"));
            var1.setDeaths(var3.getInt("stats.deaths"));
            var1.setKills(var3.getInt("stats.kills"));
            var1.setLmsWins(var3.getInt("stats.lms"));
            var1.setPartyVsPartyWins(var3.getInt("stats.party_vs_party_wins"));
            HashMap var4 = new HashMap();
            for (BattleKit var6 : this.plugin.kits) {
                if (var6.isElo()) {
                    String var7 = Stats.eloColumn(var6);
                    if (var3.get("stats." + var7) != null) {
                        var4.put(var7, var3.getInt("stats." + var7));
                    } else {
                        var4.put(var7, DatabaseManager.startingElo);
                    }
                }
            }
            var1.setPlayerElos(var4);
        }
    }

    @Override
    public void saveStat(UUID var1, String var2, int var3) {
        File var4 =
                new File(
                        this.plugin.getDataFolder(),
                        "playerdata" + File.separator + var1.toString() + ".yml");
        if (var4.exists()) {
            YamlConfiguration var5 = YamlConfiguration.loadConfiguration(var4);
            var5.set("stats." + var2, var3);
            try {
                var5.save(var4);
            } catch (IOException var7) {
                var7.printStackTrace();
            }
        } else {
            PlayerDataFile var8 = new PlayerDataFile(this.plugin, var1);
            YamlConfiguration var6 = var8.getConfig();
            var6.set("stats." + var2, var3);
            var8.save();
        }
    }

    @Override
    public void saveStats(PlayerStats var1) {
        UUID var2 = var1.getUUID();
        File var3 =
                new File(
                        this.plugin.getDataFolder(),
                        "playerdata" + File.separator + var2.toString() + ".yml");
        YamlConfiguration var4;
        if (!var3.exists()) {
            PlayerDataFile var5 = new PlayerDataFile(this.plugin, var2);
            var4 = var5.getConfig();
        } else {
            var4 = YamlConfiguration.loadConfiguration(var3);
        }
        var4.set("stats.brackets", var1.getBracketsWins());
        var4.set("stats.kills", var1.getKills());
        var4.set("stats.deaths", var1.getDeaths());
        var4.set("stats.lms", var1.getLMSWins());
        var4.set("stats.party_vs_party_wins", var1.getPartyVsPartyWins());
        var4.set("stats.global_elo", var1.getGlobalElo());
        var4.set("stats.sumo_wins", var1.getSumoWins());
        var4.set("stats.juggernaut", var1.getJuggernautWins());
        for (BattleKit var6 : this.plugin.kits) {
            if (var6.isElo()) {
                String var7 = Stats.eloColumn(var6);
                var4.set("stats." + var7, var1.getElo(var6));
            }
        }
        try {
            var4.save(var3);
        } catch (IOException var8) {
            var8.printStackTrace();
        }
    }

    @Override
    public void loadPlayer(Player var1) {}
}
