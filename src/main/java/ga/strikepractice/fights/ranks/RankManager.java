package ga.strikepractice.fights.ranks;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.data.DatabaseManager;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class RankManager {

    private final List<Rank> ranks = new ArrayList<>();

    private final StrikePractice plugin;

    public RankManager(StrikePractice var1) {
        this.plugin = var1;
    }

    public void setup() {
        try {
            YamlConfiguration var1 = this.plugin.getFileManager().getRanksConfig();
            if (var1 != null && var1.isConfigurationSection("ranks")) {
                for (String var11 : var1.getConfigurationSection("ranks").getKeys(false)) {
                    String var12 =
                            CommonUtil.translateColors(var1.getString("ranks." + var11 + ".name"));
                    String var13 = var1.getString("ranks." + var11 + ".elo-range");
                    String[] var14 = var13.replace(" ", "").split("-");
                    if (var14.length == 2) {
                        int var15 = Integer.parseInt(var14[0]);
                        int var16 = Integer.parseInt(var14[1]);
                        this.ranks.add(new Rank(var12, var11, var15, var16));
                    }
                }
            } else {
                for (String var3 :
                        this.plugin
                                .getConfiguration()
                                .getSection("elo-ranks.ranks")
                                .getRoutesAsStrings(false)) {
                    String var4 =
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("elo-ranks.ranks." + var3 + ".name"));
                    String var5 =
                            this.plugin
                                    .getConfiguration()
                                    .getString("elo-ranks.ranks." + var3 + ".elo-range");
                    String[] var6 = var5.replace(" ", "").split("-");
                    if (var6.length == 2) {
                        int var7 = Integer.parseInt(var6[0]);
                        int var8 = Integer.parseInt(var6[1]);
                        this.ranks.add(new Rank(var4, var3, var7, var8));
                    }
                }
            }
        } catch (Exception var9) {
            var9.printStackTrace();
            Bukkit.getLogger().warning("----------------------------------------");
            Bukkit.getLogger().warning("");
            Bukkit.getLogger().warning("Failed to load elo ranks. Check your config.yml");
            Bukkit.getLogger().warning("");
            Bukkit.getLogger().warning("----------------------------------------");
        }
        Scheduler.runAsync(
                () -> {
                    for (int var1x = DatabaseManager.startingElo;
                            var1x <= DatabaseManager.startingElo + 1000;
                            var1x++) {
                        int var2 = 0;
                        for (Rank var4x : this.ranks) {
                            if (var1x <= var4x.getMaxElo() && var1x >= var4x.getMinElo()) {
                                if (++var2 > 1) {
                                    Bukkit.getLogger()
                                            .warning(
                                                    "StrikePractice >> Elo rank "
                                                            + var4x.getIdentifier()
                                                            + " overlaps with other elo ranks!");
                                }
                            }
                        }
                    }
                });
    }

    public boolean sendEverytime() {
        return this.plugin.getConfiguration().getBoolean("elo-ranks.send-everytime");
    }

    public void sendMessage(Player var1) {
        this.sendRankMessage(var1, this.getRank(var1));
    }

    public void sendRankMessage(Player var1, Rank var2) {
        this.plugin.sendMessage(
                var1,
                "rank-message",
                MapUtil.mapOf("<rank>", var2 == null ? "<rank>" : var2.getName()));
    }

    public List<Rank> getRanks() {
        return this.ranks;
    }

    public Rank getRank(Player var1) {
        if (var1 == null) {
            return null;
        }
        DefaultPlayerStats var2 = DefaultPlayerStats.getStats(var1.getUniqueId());
        return var2 == null ? null : this.getRank(var2.getGlobalElo());
    }

    public Rank getRank(int var1) {
        for (Rank var3 : this.ranks) {
            if (var1 <= var3.getMaxElo() && var1 >= var3.getMinElo()) {
                return var3;
            }
        }
        return null;
    }
}
