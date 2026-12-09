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
        String[] var0 =
                new String[] {
                    "nodebuff",
                    "builduhc",
                    "bedwars",
                    "sumo",
                    "spleef",
                    "mlgrush",
                    "soup",
                    "bridge",
                    "gapple",
                    "combo",
                    "noenchant",
                    "sg",
                    "axe",
                    "skywars",
                    "onehit"
                };
        kitIdentifiers = SetsKt.setOf(var0);
    }

    public static final class Companion {
        private Companion() {}

        public final List<Metrics.CustomChart> getCustomCharts() {
            StrikePractice var1 = StrikePractice.getInstance();
            Metrics.CustomChart[] var2 =
                    new Metrics.CustomChart[] {
                        new Metrics.SimplePie(
                                "database_type",
                                () -> CustomCharts.Companion.getCustomCharts$lambda$0(var1)),
                        new Metrics.SimplePie(
                                "players_rounded_v2",
                                () -> CustomCharts.Companion.getCustomCharts$lambda$1()),
                        new Metrics.SingleLineChart(
                                "concurrent_fights_v2",
                                () -> CustomCharts.Companion.getCustomCharts$lambda$3()),
                        new Metrics.SingleLineChart(
                                "total_fights",
                                () -> CustomCharts.Companion.getCustomCharts$lambda$4(var1)),
                        new Metrics.AdvancedPie(
                                "popular_kits",
                                () -> CustomCharts.Companion.getCustomCharts$lambda$8(var1)),
                        new Metrics.AdvancedPie(
                                "has_kit",
                                () -> CustomCharts.Companion.getCustomCharts$lambda$11(var1)),
                        new Metrics.SimplePie(
                                "use_player_items",
                                () -> CustomCharts.Companion.getCustomCharts$lambda$12(var1)),
                        new Metrics.AdvancedPie(
                                "features_enabled",
                                () -> CustomCharts.Companion.getCustomCharts$lambda$14(var1))
                    };
            return CollectionsKt.listOf(var2);
        }

        private final int totalFights(StrikePractice var1) {
            List var10000 = var1.kits;
            Iterable var2 = CollectionsKt.distinct(var10000);
            int var4 = 0;
            for (Object var6 : var2) {
                BattleKit var7 = (BattleKit) var6;
                int var9 = var4;
                YamlConfiguration var11 = var1.getFileManager().getFightsConfig();
                Intrinsics.checkNotNull(var11);
                int var10 = var11.getInt(var7.getName());
                var4 = var9 + var10;
            }
            return var4;
        }

        private static final String getCustomCharts$lambda$0(StrikePractice var0) {
            return var0.isMySQL ? "MySQL" : "Flat-file";
        }

        private static final String getCustomCharts$lambda$1() {
            int var0 = Bukkit.getOnlinePlayers().size();
            String var10000;
            if (var0 <= 5) {
                var10000 = "0-5";
            } else if (var0 <= 10) {
                var10000 = "5-10";
            } else {
                int var1 = var0 / 10 * 10;
                var10000 = "" + var1 + 45 + (var1 + 10);
            }
            return var10000;
        }

        private static final Integer getCustomCharts$lambda$3() {
            Collection var10000 = Bukkit.getOnlinePlayers();
            Iterable var0 = var10000;
            Iterable var2 = var0;
            ArrayList var3 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var0, 10));
            for (Object var6 : var2) {
                Player var7 = (Player) var6;
                ArrayList var9 = var3;
                var9.add(AbstractFight.getCurrentFight(var7));
            }
            return CollectionsKt.distinct(var3).size();
        }

        private static final Integer getCustomCharts$lambda$4(StrikePractice var0) {
            CustomCharts.Companion var10000 = CustomCharts.Companion;
            return var10000.totalFights(var0);
        }

        private static final Map getCustomCharts$lambda$8(StrikePractice var0) {
            CustomCharts.Companion var10000 = CustomCharts.Companion;
            double var1 = var10000.totalFights(var0);
            Iterable var3 = CustomCharts.kitIdentifiers;
            Iterable var5 = var3;
            ArrayList var6 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var3, 10));
            for (Object var9 : var5) {
                String var10 = (String) var9;
                ArrayList var26 = var6;
                List var34 = var0.kits;
                Iterable var12 = var34;
                boolean var13 = false;
                Iterable var14 = var12;
                ArrayList var15 = new ArrayList();
                for (Object var18 : var14) {
                    BattleKit var19 = (BattleKit) var18;
                    String var35 = var19.getName();
                    if (StringsKt.contains(var35, var10, false)) {
                        var15.add(var18);
                    }
                }
                var12 = var15;
                var13 = false;
                int var29 = 0;
                for (Object var31 : var12) {
                    BattleKit var32 = (BattleKit) var31;
                    int var21 = var29;
                    YamlConfiguration var36 = var0.getFileManager().getFightsConfig();
                    Intrinsics.checkNotNull(var36);
                    int var22 = var36.getInt(var32.getName());
                    var29 = var21 + var22;
                }
                int var23 = var29;
                double var24 = var23 / var1 * 100;
                var26.add(TuplesKt.to(var10, (int) var24));
            }
            return MapsKt.toMap(var6);
        }

        private static final Map getCustomCharts$lambda$11(StrikePractice var0) {
            Iterable var1 = CustomCharts.kitIdentifiers;
            Iterable var3 = var1;
            ArrayList var4 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var1, 10));
            for (Object var7 : var3) {
                String var8 = (String) var7;
                ArrayList var18 = var4;
                List var10001 = var0.kits;
                List var10 = var10001;
                String var11 = var8;
                boolean var19;
                if (var10 instanceof Collection && ((Collection) var10).isEmpty()) {
                    var19 = false;
                } else {
                    Iterator var13 = var10.iterator();
                    while (true) {
                        if (!var13.hasNext()) {
                            var19 = false;
                            break;
                        }
                        Object var14 = var13.next();
                        BattleKit var15 = (BattleKit) var14;
                        String var10000 = var15.getName();
                        if (StringsKt.contains(var10000, var8, false)) {
                            var19 = true;
                            break;
                        }
                    }
                }
                boolean var17 = var19;
                var18.add(TuplesKt.to(var11, var17 ? 1 : 0));
            }
            return MapsKt.toMap(var4);
        }

        private static final String getCustomCharts$lambda$12(StrikePractice var0) {
            return Intrinsics.areEqual(
                            var0.getConfiguration().getBoolean("disable-inventory-modifications"),
                            true)
                    ? "Enabled"
                    : "Disabled";
        }

        private static final Map getCustomCharts$lambda$14(StrikePractice var0) {
            Pair[] var1;
            boolean var21;
            label28:
            {
                var1 = new Pair[5];
                Plugin var10003 = Bukkit.getPluginManager().getPlugin("Citizens");
                var1[0] = TuplesKt.to("PvP Bots", var10003 != null ? var10003.isEnabled() : null);
                Boolean var19 = var0.getConfiguration().getBoolean("record-all-fights");
                if (!var19) {
                    var19 = var0.getConfiguration().getBoolean("record-elo-fights");
                    if (!var19) {
                        var21 = false;
                        break label28;
                    }
                }
                var21 = true;
            }
            var1[1] = TuplesKt.to("Replays", var21);
            var1[2] =
                    TuplesKt.to(
                            "Discord Webhooks",
                            var0.getConfiguration().getBoolean("discord.enable-webhooks"));
            var1[3] =
                    TuplesKt.to(
                            "Enderpearl Cooldown",
                            var0.getConfiguration().getBoolean("enderpearl-cooldown.enabled"));
            var1[4] = TuplesKt.to("Scoreboard", ScoreboardManager.isEnabled());
            Map var18 = MapsKt.mapOf(var1);
            Map var3 = var18;
            Map var4 = new LinkedHashMap(MapsKt.mapCapacity(var18.size()));
            Iterable var6 = var3.entrySet();
            for (Object var9 : var6) {
                Entry var10 = (Entry) var9;
                Map var11 = var4;
                Object var10001 = var10.getKey();
                Entry var13 = (Entry) var9;
                Object var16 = var10001;
                Map var15 = var11;
                Integer var17 = Intrinsics.areEqual(var13.getValue(), true) ? 1 : 0;
                var15.put(var16, var17);
            }
            return var4;
        }
    }
}
