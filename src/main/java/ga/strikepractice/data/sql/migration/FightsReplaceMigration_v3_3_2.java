package ga.strikepractice.data.sql.migration;

import ga.strikepractice.StrikePractice;

import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.jdk7.AutoCloseableKt;
import kotlin.jvm.internal.Intrinsics;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class FightsReplaceMigration_v3_3_2 {
    public final void perform(StrikePractice plugin, Connection var2) {
        Boolean var10000 = plugin.getConfiguration().getBoolean("legacy-fight-format");
        if (var10000) {
            Bukkit.getLogger()
                    .warning(
                            "legacy-fight-format is enabled. Not migrating the fights database table. Some new placeholders may not work.");
        } else {
            String var3 = "database-migration.fights-obfuscation-replace-v3_3_2";
            if (plugin.getDescription().getVersion().compareTo("3.4.0") < 0) {
                Bukkit.getLogger()
                        .info(
                                "Migration "
                                        + var3
                                        + " not yet scheduled for this version, will happen in newer version.");
            } else {
                YamlConfiguration var40 = plugin.getFileManager().getDataConfig();
                Intrinsics.checkNotNull(var40);
                if (!var40.getBoolean(var3)) {
                    Bukkit.getLogger()
                            .info("Starting SQL migration " + var3 + ". This may take a while...");
                    long var4 = System.currentTimeMillis();
                    Pair[] var7 =
                            new Pair[] {
                                TuplesKt.to("hk", "DUEL"),
                                TuplesKt.to("hl", "DUEL_QUEUE"),
                                TuplesKt.to("hm", "DUEL_QUEUE_RANKED"),
                                TuplesKt.to("hn", "DUEL_QUEUE_PREMIUM"),
                                TuplesKt.to("hg", "uuid"),
                                TuplesKt.to("aH", "arena"),
                                TuplesKt.to("cK", "kit"),
                                TuplesKt.to("dw", "ended"),
                                TuplesKt.to("q", "started"),
                                TuplesKt.to("dp", "fightInventory"),
                                TuplesKt.to("hI", "oldElo"),
                                TuplesKt.to("hJ", "newELo"),
                                TuplesKt.to("dg", "mainInv"),
                                TuplesKt.to("dh", "potions"),
                                TuplesKt.to("di", "food"),
                                TuplesKt.to("bI", "helmet"),
                                TuplesKt.to("bJ", "chestplate"),
                                TuplesKt.to("bK", "leggings"),
                                TuplesKt.to("bL", "boots"),
                                TuplesKt.to("dj", "health"),
                                TuplesKt.to("bG", "inv"),
                                TuplesKt.to("bF", "bestOf"),
                                TuplesKt.to("ba", "icon")
                            };
                    Map var6 = MapsKt.mapOf(var7);
                    Map var8 = var6;
                    boolean var9 = false;
                    Map var10 = var8;
                    ArrayList var11 = new ArrayList();
                    for (Entry var14 : (Iterable<Entry>) (var10.entrySet())) {
                        Entry var15 = var14;
                        String[] var17 =
                                new String[] {
                                    "UPDATE fights SET fight_data=REPLACE(fight_data, '\""
                                            + (String) var15.getKey()
                                            + "\"', '\""
                                            + (String) var15.getValue()
                                            + "\"')",
                                    "UPDATE fights SET mode=REPLACE(mode, '"
                                            + (String) var15.getKey()
                                            + "', '"
                                            + (String) var15.getValue()
                                            + "')",
                                    "UPDATE fight_players SET player_data=REPLACE(player_data, '\""
                                            + (String) var15.getKey()
                                            + "\"', '\""
                                            + (String) var15.getValue()
                                            + "\"')"
                                };
                        Iterable var35 = CollectionsKt.listOf(var17);
                        CollectionsKt.addAll(var11, var35);
                    }
                    List var27 = var11;
                    Iterable var28 = var27;
                    var9 = false;
                    int var30 = 0;
                    for (Object var32 : var28) {
                        int var33 = var30++;
                        if (var33 < 0) {
                            CollectionsKt.throwIndexOverflow();
                        }
                        String var34 = (String) var32;
                        int var36 = var33;
                        Bukkit.getLogger()
                                .info("Migration progress " + (var36 + 1) + 47 + var27.size());
                        try {
                            Intrinsics.checkNotNull(var2);
                            java.sql.PreparedStatement var38 = var2.prepareStatement(var34);
                            Throwable var18 = null;
                            try {
                                PreparedStatement var19 = (PreparedStatement) var38;
                                boolean var39 = var19.execute();
                            } catch (Throwable var24) {
                                var18 = var24;
                                throw var24;
                            } finally {
                                AutoCloseableKt.closeFinally(var38, var18);
                            }
                        } catch (Exception var26) {
                            Bukkit.getLogger()
                                    .warning(
                                            "Failed to run migration query ("
                                                    + var36
                                                    + "): "
                                                    + var34);
                            var26.printStackTrace();
                        }
                    }
                    YamlConfiguration var42 = plugin.getFileManager().getDataConfig();
                    Intrinsics.checkNotNull(var42);
                    var42.set(var3, true);
                    plugin.getFileManager().saveDataFile();
                    plugin.saveConfig();
                    Bukkit.getLogger()
                            .info(
                                    "\nMigration finished in "
                                            + (System.currentTimeMillis() - var4)
                                            + " milliseconds.\n");
                }
            }
        }
    }
}
