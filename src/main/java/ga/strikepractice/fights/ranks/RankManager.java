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

    public RankManager(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public void setup() {
        try {
            YamlConfiguration config = this.plugin.getFileManager().getRanksConfig();
            if (config != null && config.isConfigurationSection("ranks")) {
                for (String range : config.getConfigurationSection("ranks").getKeys(false)) {
                    String ranks = CommonUtil.translateColors(config.getString("ranks." + range + ".name"));
                    String rankName = config.getString("ranks." + range + ".elo-range");
                    String[] parts = rankName.replace(" ", "").split("-");
                    if (parts.length == 2) {
                        int minimum = Integer.parseInt(parts[0]);
                        int maximum = Integer.parseInt(parts[1]);
                        this.ranks.add(new Rank(ranks, range, minimum, maximum));
                    }
                }
            } else {
                for (String range : this.plugin.getConfiguration().getSection("elo-ranks.ranks")
                        .getRoutesAsStrings(false)) {
                    String eloRanksRanks = CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("elo-ranks.ranks." + range + ".name"));
                    String eloRankName = this.plugin.getConfiguration()
                            .getString("elo-ranks.ranks." + range + ".elo-range");
                    String[] parts = eloRankName.replace(" ", "").split("-");
                    if (parts.length == 2) {
                        int minimum = Integer.parseInt(parts[0]);
                        int maximum = Integer.parseInt(parts[1]);
                        this.ranks.add(new Rank(eloRanksRanks, range, minimum, maximum));
                    }
                }
            }
        } catch (Exception failure) {
            failure.printStackTrace();
            Bukkit.getLogger().warning("----------------------------------------");
            Bukkit.getLogger().warning("");
            Bukkit.getLogger().warning("Failed to load elo ranks. Check your config.yml");
            Bukkit.getLogger().warning("");
            Bukkit.getLogger().warning("----------------------------------------");
        }
        Scheduler.runAsync(() -> {
            for (int index = DatabaseManager.startingElo;
            index <= DatabaseManager.startingElo + 1000;
            index++) {
                int count = 0;
                for (Rank rank : this.ranks) {
                    if ((index <= rank.getMaxElo() && index >= rank.getMinElo()) && (++count > 1)) {
                        Bukkit.getLogger().warning("StrikePractice >> Elo rank " + rank.getIdentifier()
                                + " overlaps with other elo ranks!");
                    }
                }
            }
        });
    }

    public boolean sendEverytime() {
        return this.plugin.getConfiguration().getBoolean("elo-ranks.send-everytime");
    }

    public void sendMessage(Player player) {
        this.sendRankMessage(player, this.getRank(player));
    }

    public void sendRankMessage(Player player, Rank rank) {
        this.plugin.sendMessage(player, "rank-message",
                MapUtil.mapOf("<rank>", rank == null ? "<rank>" : rank.getName()));
    }

    public List<Rank> getRanks() {
        return this.ranks;
    }

    public Rank getRank(Player player) {
        if (player == null) {
            return null;
        }
        DefaultPlayerStats stats = DefaultPlayerStats.getStats(player.getUniqueId());
        return stats == null ? null : this.getRank(stats.getGlobalElo());
    }

    public Rank getRank(int elo) {
        for (Rank rank : this.ranks) {
            if (elo <= rank.getMaxElo() && elo >= rank.getMinElo()) {
                return rank;
            }
        }
        return null;
    }
}
