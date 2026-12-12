package ga.strikepractice.data.sql.migration;

import ga.strikepractice.StrikePractice;

import kotlin.jdk7.AutoCloseableKt;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.Map;
import java.util.Objects;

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
                Objects.requireNonNull(config);
                if (config.getBoolean(migrationKey)) {
                    return;
                }

                Bukkit.getLogger().info("Starting SQL migration " + migrationKey + ". This may take a while...");
                long now = System.currentTimeMillis();
                Map<String, String> columns = new LinkedHashMap<>();
                columns.put("hk", "DUEL");
                columns.put("hl", "DUEL_QUEUE");
                columns.put("hm", "DUEL_QUEUE_RANKED");
                columns.put("hn", "DUEL_QUEUE_PREMIUM");
                columns.put("hg", "uuid");
                columns.put("aH", "arena");
                columns.put("cK", "kit");
                columns.put("dw", "ended");
                columns.put("q", "started");
                columns.put("dp", "fightInventory");
                columns.put("hI", "oldElo");
                columns.put("hJ", "newELo");
                columns.put("dg", "mainInv");
                columns.put("dh", "potions");
                columns.put("di", "food");
                columns.put("bI", "helmet");
                columns.put("bJ", "chestplate");
                columns.put("bK", "leggings");
                columns.put("bL", "boots");
                columns.put("dj", "health");
                columns.put("bG", "inv");
                columns.put("bF", "bestOf");
                columns.put("ba", "icon");

                List<String> queries = new ArrayList<>();
                for (Entry<String, String> replacement : columns.entrySet()) {
                    String[] parts = new String[] {
                        "UPDATE fights SET fight_data=REPLACE(fight_data, '\"" + replacement.getKey()
                                + "\"', '\"" + replacement.getValue() + "\"')",
                        "UPDATE fights SET mode=REPLACE(mode, '" + replacement.getKey()
                                + "', '" + replacement.getValue() + "')",
                        "UPDATE fight_players SET player_data=REPLACE(player_data, '\""
                                + replacement.getKey() + "\"', '\"" + replacement.getValue()
                                + "\"')"
                    };
                    Collections.addAll(queries, parts);
                }
                for (int queryIndex = 0; queryIndex < queries.size(); queryIndex++) {
                    String sql = queries.get(queryIndex);
                    Bukkit.getLogger().info("Migration progress " + (queryIndex + 1) + '/' + queries.size());
                    try {
                        Objects.requireNonNull(connection);
                        java.sql.PreparedStatement statement = connection.prepareStatement(sql);
                        Throwable primaryFailure = null;
                        try {
                            statement.execute();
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
                Objects.requireNonNull(configuration);
                configuration.set(migrationKey, true);
                plugin.getFileManager().saveDataFile();
                plugin.saveConfig();
                Bukkit.getLogger().info("\nMigration finished in " + (System.currentTimeMillis() - now)
                        + " milliseconds.\n");
            }
        }
    }
}
