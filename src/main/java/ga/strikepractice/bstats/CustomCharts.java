package ga.strikepractice.bstats;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.scoreboard.ScoreboardManager;

import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.collections.SetsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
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
        kitIdentifiers = SetsKt.setOf(parts);
    }

    public static final class Companion {
        private Companion() {}

        public final List<Metrics.CustomChart> getCustomCharts() {
            StrikePractice plugin = StrikePractice.getInstance();
            Metrics.CustomChart[] customCharts = new Metrics.CustomChart[] {
                new Metrics.SimplePie("database_type",
                        () -> CustomCharts.Companion.getCustomCharts$lambda$0(plugin)), new Metrics.SimplePie(
                        "players_rounded_v2", () -> CustomCharts.Companion.getCustomCharts$lambda$1()),
                        new Metrics.SingleLineChart("concurrent_fights_v2",
                        () -> CustomCharts.Companion.getCustomCharts$lambda$3()), new Metrics.SingleLineChart(
                        "total_fights", () -> CustomCharts.Companion.getCustomCharts$lambda$4(plugin)),
                        new Metrics.AdvancedPie("popular_kits",
                () -> CustomCharts.Companion.getCustomCharts$lambda$8(plugin)), new Metrics.AdvancedPie("has_kit",
                        () -> CustomCharts.Companion.getCustomCharts$lambda$11(plugin)), new Metrics.SimplePie(
                        "use_player_items", () -> CustomCharts.Companion.getCustomCharts$lambda$12(plugin)),
                        new Metrics.AdvancedPie("features_enabled",
                        () -> CustomCharts.Companion.getCustomCharts$lambda$14(plugin))
            };
            return CollectionsKt.listOf(customCharts);
        }

        private final int totalFights(StrikePractice plugin) {
            List entries = plugin.kits;
            Iterable source = CollectionsKt.distinct(entries);
            int total = 0;
            for (Object rawBattleKit : source) {
                BattleKit kit = (BattleKit) rawBattleKit;
                int previousTotal = total;
                YamlConfiguration config = plugin.getFileManager().getFightsConfig();
                Intrinsics.checkNotNull(config);
                int fightCount = config.getInt(kit.getName());
                total = previousTotal + fightCount;
            }
            return total;
        }

        private static final String getCustomCharts$lambda$0(StrikePractice plugin) {
            return plugin.isMySQL ? "MySQL" : "Flat-file";
        }

        private static final String getCustomCharts$lambda$1() {
            int size = Bukkit.getOnlinePlayers().size();
            String range;
            if (size <= 5) {
                range = "0-5";
            } else if (size <= 10) {
                range = "5-10";
            } else {
                int lowerBound = size / 10 * 10;
                range = "" + lowerBound + 45 + (lowerBound + 10);
            }
            return range;
        }

        private static final Integer getCustomCharts$lambda$3() {
            Collection onlinePlayers = Bukkit.getOnlinePlayers();
            Iterable source = onlinePlayers;
            Iterable playerSource = source;
            ArrayList samples = new ArrayList(CollectionsKt.collectionSizeOrDefault(source, 10));
            for (Object rawPlayer : playerSource) {
                Player player = (Player) rawPlayer;
                ArrayList results = samples;
                results.add(AbstractFight.getCurrentFight(player));
            }
            return CollectionsKt.distinct(samples).size();
        }

        private static final Integer getCustomCharts$lambda$4(StrikePractice plugin) {
            CustomCharts.Companion companion = CustomCharts.Companion;
            return companion.totalFights(plugin);
        }

        private static final Map getCustomCharts$lambda$8(StrikePractice plugin) {
            CustomCharts.Companion companion = CustomCharts.Companion;
            double totalFights = companion.totalFights(plugin);
            Iterable kitIdentifiers = CustomCharts.kitIdentifiers;
            Iterable source = kitIdentifiers;
            ArrayList entries = new ArrayList(CollectionsKt.collectionSizeOrDefault(kitIdentifiers, 10));
            for (Object rawString : source) {
                String kitName = (String) rawString;
                ArrayList results = entries;
                List availableKits = plugin.kits;
                Iterable kitSource = availableKits;
                boolean loopFlag = false;
                Iterable filteredKits = kitSource;
                ArrayList matches = new ArrayList();
                for (Object rawBattleKit : filteredKits) {
                    BattleKit kit = (BattleKit) rawBattleKit;
                    String name = kit.getName();
                    if (StringsKt.contains(name, kitName, false)) {
                        matches.add(rawBattleKit);
                    }
                }
                kitSource = matches;
                loopFlag = false;
                int total = 0;
                for (Object rawBattleKit : kitSource) {
                    BattleKit kit = (BattleKit) rawBattleKit;
                    int previousTotal = total;
                    YamlConfiguration config = plugin.getFileManager().getFightsConfig();
                    Intrinsics.checkNotNull(config);
                    int count = config.getInt(kit.getName());
                    total = previousTotal + count;
                }
                int kitFights = total;
                double percentage = kitFights / totalFights * 100;
                results.add(TuplesKt.to(kitName, (int) percentage));
            }
            return MapsKt.toMap(entries);
        }

        private static final Map getCustomCharts$lambda$11(StrikePractice plugin) {
            Iterable kitIdentifiers = CustomCharts.kitIdentifiers;
            Iterable source = kitIdentifiers;
            ArrayList entries = new ArrayList(CollectionsKt.collectionSizeOrDefault(kitIdentifiers, 10));
            for (Object rawString : source) {
                String name = (String) rawString;
                ArrayList results = entries;
                List availableKits = plugin.kits;
                List allKits = availableKits;
                String chartKey = name;
                boolean enabled;
                if (allKits instanceof Collection && ((Collection) allKits).isEmpty()) {
                    enabled = false;
                } else {
                    Iterator iterator = allKits.iterator();
                    while (true) {
                        if (!iterator.hasNext()) {
                            enabled = false;
                            break;
                        }
                        Object rawBattleKit = iterator.next();
                        BattleKit kit = (BattleKit) rawBattleKit;
                        String displayName = kit.getName();
                        if (StringsKt.contains(displayName, name, false)) {
                            enabled = true;
                            break;
                        }
                    }
                }
                boolean active = enabled;
                results.add(TuplesKt.to(chartKey, active ? 1 : 0));
            }
            return MapsKt.toMap(entries);
        }

        private static final String getCustomCharts$lambda$12(StrikePractice plugin) {
            return Intrinsics.areEqual(plugin.getConfiguration().getBoolean("disable-inventory-modifications"),
                    true) ? "Enabled" : "Disabled";
        }

        private static final Map getCustomCharts$lambda$14(StrikePractice plugin) {
            Pair[] pairs;
            boolean enabled;
            label28: {
                pairs = new Pair[5];
                Plugin practicePlugin = Bukkit.getPluginManager().getPlugin("Citizens");
                pairs[0] = TuplesKt.to("PvP Bots", practicePlugin != null ? practicePlugin.isEnabled() : null);
                Boolean recordAllFights = plugin.getConfiguration().getBoolean("record-all-fights");
                if (!recordAllFights) {
                    recordAllFights = plugin.getConfiguration().getBoolean("record-elo-fights");
                    if (!recordAllFights) {
                        enabled = false;
                        break label28;
                    }
                }
                enabled = true;
            }
            pairs[1] = TuplesKt.to("Replays", enabled);
            pairs[2] = TuplesKt.to("Discord Webhooks",
                    plugin.getConfiguration().getBoolean("discord.enable-webhooks"));
            pairs[3] = TuplesKt.to("Enderpearl Cooldown",
                    plugin.getConfiguration().getBoolean("enderpearl-cooldown.enabled"));
            pairs[4] = TuplesKt.to("Scoreboard", ScoreboardManager.isEnabled());
            Map replacements = MapsKt.mapOf(pairs);
            Map mapping = replacements;
            Map chartValues = new LinkedHashMap(MapsKt.mapCapacity(replacements.size()));
            Iterable source = mapping.entrySet();
            for (Object rawEntry : source) {
                Entry entry = (Entry) rawEntry;
                Map destination = chartValues;
                Object key = entry.getKey();
                Entry otherEntry = (Entry) rawEntry;
                Object setting = key;
                Map chartMap = destination;
                Integer matches = Intrinsics.areEqual(otherEntry.getValue(), true) ? 1 : 0;
                chartMap.put(setting, matches);
            }
            return chartValues;
        }
    }
}
