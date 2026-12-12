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
    public final void perform(StrikePractice plugin, Connection connection) {
        Boolean legacyFightFormat = plugin.getConfiguration().getBoolean("legacy-fight-format");
        if (legacyFightFormat) {
            Bukkit.getLogger().warning(
                    "legacy-fight-format is enabled. Not migrating the fights database table. Some new placeholders may not work.");
        } else {
            String migrationKey = "database-migration.fights-obfuscation-replace-v3_3_2";
            if (plugin.getDescription().getVersion().compareTo("3.4.0") < 0) {
                Bukkit.getLogger().info("Migration " + migrationKey
                        + " not yet scheduled for this version, will happen in newer version.");
            } else {
                YamlConfiguration config = plugin.getFileManager().getDataConfig();
                Intrinsics.checkNotNull(config);
                if (config.getBoolean(migrationKey)) {
                    return;
                }

                Bukkit.getLogger().info("Starting SQL migration " + migrationKey + ". This may take a while...");
                long now = System.currentTimeMillis();
                Pair[] pairs = new Pair[] {
                    TuplesKt.to("hk", "DUEL"), TuplesKt.to("hl", "DUEL_QUEUE"),
                            TuplesKt.to("hm", "DUEL_QUEUE_RANKED"), TuplesKt.to("hn", "DUEL_QUEUE_PREMIUM"),
                            TuplesKt.to("hg", "uuid"), TuplesKt.to("aH", "arena"),
                            TuplesKt.to("cK", "kit"), TuplesKt.to("dw", "ended"), TuplesKt.to("q", "started"),
                            TuplesKt.to("dp", "fightInventory"), TuplesKt.to("hI", "oldElo"),
                            TuplesKt.to("hJ", "newELo"), TuplesKt.to("dg", "mainInv"),
                    TuplesKt.to("dh", "potions"), TuplesKt.to("di", "food"), TuplesKt.to("bI", "helmet"),
                            TuplesKt.to("bJ", "chestplate"), TuplesKt.to("bK", "leggings"),
                            TuplesKt.to("bL", "boots"), TuplesKt.to("dj", "health"),
                            TuplesKt.to("bG", "inv"), TuplesKt.to("bF", "bestOf"), TuplesKt.to("ba", "icon")
                };
                Map replacements = MapsKt.mapOf(pairs);
                Map mapping = replacements;
                boolean loopFlag = false;
                Map columns = mapping;
                ArrayList queries = new ArrayList();
                for (Entry entry : (Iterable<Entry>) (columns.entrySet())) {
                    Entry otherEntry = entry;
                    String[] parts = new String[] {
                        "UPDATE fights SET fight_data=REPLACE(fight_data, '\"" + (String) otherEntry.getKey()
                                + "\"', '\"" + (String) otherEntry.getValue() + "\"')",
                                "UPDATE fights SET mode=REPLACE(mode, '" + (String) otherEntry.getKey()
                                + "', '" + (String) otherEntry.getValue() + "')",
                                "UPDATE fight_players SET player_data=REPLACE(player_data, '\""
                                + (String) otherEntry.getKey() + "\"', '\"" + (String) otherEntry.getValue()
                                + "\"')"
                    };
                    Iterable statements = CollectionsKt.listOf(parts);
                    CollectionsKt.addAll(queries, statements);
                }
                List entries = queries;
                Iterable source = entries;
                loopFlag = false;
                int count = 0;
                for (Object rawString : source) {
                    int statementIndex = count++;
                    if (statementIndex < 0) {
                        CollectionsKt.throwIndexOverflow();
                    }
                    String sql = (String) rawString;
                    int queryIndex = statementIndex;
                    Bukkit.getLogger().info("Migration progress " + (queryIndex + 1) + 47 + entries.size());
                    try {
                        Intrinsics.checkNotNull(connection);
                        java.sql.PreparedStatement statement = connection.prepareStatement(sql);
                        Throwable primaryFailure = null;
                        try {
                            PreparedStatement activeStatement = (PreparedStatement) statement;
                            boolean unusedFlag = activeStatement.execute();
                        } catch (Throwable failure) {
                            primaryFailure = failure;
                            throw failure;
                        } finally {
                            AutoCloseableKt.closeFinally(statement, primaryFailure);
                        }
                    } catch (Exception failure) {
                        Bukkit.getLogger().warning("Failed to run migration query (" + queryIndex + "): " + sql);
                        failure.printStackTrace();
                    }
                }
                YamlConfiguration configuration = plugin.getFileManager().getDataConfig();
                Intrinsics.checkNotNull(configuration);
                configuration.set(migrationKey, true);
                plugin.getFileManager().saveDataFile();
                plugin.saveConfig();
                Bukkit.getLogger().info("\nMigration finished in " + (System.currentTimeMillis() - now)
                        + " milliseconds.\n");
            }
        }
    }
}
