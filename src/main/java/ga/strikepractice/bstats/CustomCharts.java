package ga.strikepractice.bstats;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.scoreboard.ScoreboardManager;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class CustomCharts {
    public static final CustomCharts.Companion Companion = new CustomCharts.Companion();
    private static final Set<String> kitIdentifiers;

    public static final List<Metrics.CustomChart> getCustomCharts() {
        return Companion.getCustomCharts();
    }

    static {
        String[] parts = new String[] {
            "nodebuff", "builduhc", "bedwars", "sumo", "spleef", "mlgrush",
                    "soup", "bridge", "gapple", "combo", "noenchant", "sg", "axe",
            "skywars", "onehit"
        };
        kitIdentifiers = new LinkedHashSet<>(Arrays.asList(parts));
    }

    public static final class Companion {
        private Companion() {}

        public final List<Metrics.CustomChart> getCustomCharts() {
            StrikePractice plugin = StrikePractice.getInstance();
            Metrics.CustomChart[] customCharts = {
                new Metrics.SimplePie("database_type", () -> databaseType(plugin)),
                new Metrics.SimplePie("players_rounded_v2", () -> onlinePlayerRange()),
                new Metrics.SingleLineChart("concurrent_fights_v2", () -> concurrentFightCount()),
                new Metrics.SingleLineChart("total_fights", () -> allTimeFightCount(plugin)),
                new Metrics.AdvancedPie("popular_kits", () -> popularKits(plugin)),
                new Metrics.AdvancedPie("has_kit", () -> kitPresence(plugin)),
                new Metrics.SimplePie("use_player_items", () -> usesPlayerItems(plugin)),
                new Metrics.AdvancedPie("features_enabled", () -> enabledFeatures(plugin))
            };
            return Arrays.asList(customCharts);
        }

        private final int totalFights(StrikePractice plugin) {
            int total = 0;
            List<BattleKit> kits = plugin.kits;
            for (BattleKit kit : new LinkedHashSet<>(kits)) {
                YamlConfiguration config = plugin.getFileManager().getFightsConfig();
                Objects.requireNonNull(config);
                total += config.getInt(kit.getName());
            }
            return total;
        }

        private static String databaseType(StrikePractice plugin) {
            return plugin.isMySQL ? "MySQL" : "Flat-file";
        }

        private static String onlinePlayerRange() {
            int size = Bukkit.getOnlinePlayers().size();
            String range;
            if (size <= 5) {
                range = "0-5";
            } else if (size <= 10) {
                range = "5-10";
            } else {
                int lowerBound = size / 10 * 10;
                range = "" + lowerBound + '-' + (lowerBound + 10);
            }
            return range;
        }

        private static Integer concurrentFightCount() {
            Collection<? extends Player> onlinePlayers = Bukkit.getOnlinePlayers();
            List<Fight> samples = new ArrayList<>(onlinePlayers.size());
            for (Player player : onlinePlayers) {
                samples.add(AbstractFight.getCurrentFight(player));
            }
            return new LinkedHashSet<>(samples).size();
        }

        private static Integer allTimeFightCount(StrikePractice plugin) {
            CustomCharts.Companion companion = CustomCharts.Companion;
            return companion.totalFights(plugin);
        }

        private static Map<String, Integer> popularKits(StrikePractice plugin) {
            CustomCharts.Companion companion = CustomCharts.Companion;
            double totalFights = companion.totalFights(plugin);
            Map<String, Integer> fightPercentages = new LinkedHashMap<>();
            for (String kitName : CustomCharts.kitIdentifiers) {
                List<BattleKit> availableKits = plugin.kits;
                List<BattleKit> matches = new ArrayList<>();
                for (BattleKit kit : availableKits) {
                    if (kit.getName().contains(kitName)) {
                        matches.add(kit);
                    }
                }
                int total = 0;
                for (BattleKit kit : matches) {
                    YamlConfiguration config = plugin.getFileManager().getFightsConfig();
                    Objects.requireNonNull(config);
                    int count = config.getInt(kit.getName());
                    total += count;
                }
                double percentage = total / totalFights * 100;
                fightPercentages.put(kitName, (int) percentage);
            }
            return fightPercentages;
        }

        private static Map<String, Integer> kitPresence(StrikePractice plugin) {
            Map<String, Integer> kitAvailability = new LinkedHashMap<>();
            for (String name : CustomCharts.kitIdentifiers) {
                List<BattleKit> kits = plugin.kits;
                if (kits != null && kits.isEmpty()) {
                    kitAvailability.put(name, 0);
                    continue;
                }

                boolean enabled = false;
                for (BattleKit kit : kits) {
                    if (kit.getName().contains(name)) {
                        enabled = true;
                        break;
                    }
                }
                kitAvailability.put(name, enabled ? 1 : 0);
            }
            return kitAvailability;
        }

        private static String usesPlayerItems(StrikePractice plugin) {
            return Objects.equals(plugin.getConfiguration().getBoolean("disable-inventory-modifications"),
                    true) ? "Enabled" : "Disabled";
        }

        private static Map<String, Integer> enabledFeatures(StrikePractice plugin) {
            Map<String, Integer> features = new LinkedHashMap<>();
            Plugin citizens = Bukkit.getPluginManager().getPlugin("Citizens");
            features.put("PvP Bots", citizens != null && citizens.isEnabled() ? 1 : 0);
            boolean replays = plugin.getConfiguration().getBoolean("record-all-fights")
                    || plugin.getConfiguration().getBoolean("record-elo-fights");
            features.put("Replays", replays ? 1 : 0);
            features.put("Discord Webhooks", Boolean.TRUE.equals(
                    plugin.getConfiguration().getBoolean("discord.enable-webhooks")) ? 1 : 0);
            features.put("Enderpearl Cooldown", Boolean.TRUE.equals(
                    plugin.getConfiguration().getBoolean("enderpearl-cooldown.enabled")) ? 1 : 0);
            features.put("Scoreboard", ScoreboardManager.isEnabled() ? 1 : 0);
            return features;
        }
    }
}
