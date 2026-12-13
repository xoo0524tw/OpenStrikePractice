package ga.strikepractice.data.sql.migration;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.savedfights.LegacySavedFight;
import ga.strikepractice.update.JoinMessages;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class FightsMigration_v3_3_0 {
    public void migrate(StrikePractice plugin, Connection connection) {
        if (plugin.getConfiguration().getBoolean("legacy-fight-format")) {
            Bukkit.getLogger().warning(
                    "legacy-fight-format is enabled. Not migrating the fights database table. Some new placeholders may not work.");
            try {
                if (connection != null && !connection.isClosed()
                        && (plugin.getConfiguration().getBoolean("save-elo-fights")
                        || plugin.getConfiguration().getBoolean("save-all-fights"))) {
                    ResultSet resultSet = connection.getMetaData()
                            .getTables(null, null, "fights", new String[] {"TABLE"});
                    if (!resultSet.next()) {
                        String warning =
                                "SQL database tables don't seem to exist (or are old/broken). You may need to set 'legacy-fight-format: false' to create them correctly.";
                        Bukkit.getLogger().warning("--------------");
                        Bukkit.getLogger().warning("");
                        Bukkit.getLogger().warning(warning);
                        Bukkit.getLogger().warning("");
                        Bukkit.getLogger().warning("--------------");
                        JoinMessages.getMessages().put(warning, JoinMessages.MessageType.ALWAYS);
                    }
                }
            } catch (Exception failure) {
                Bukkit.getLogger().warning("You can (probably) ignore this error:");
                failure.printStackTrace();
            }
        } else {
            String migrationKey = "database-migration.fights-v3_3_0";
            if (plugin.getFileManager().getDataConfig().getBoolean(migrationKey)) {
                return;
            }

            boolean columnExists = false;
            try {
                columnExists = connection.getMetaData().getColumns(null, null, "fights", "hits").next();
            } catch (Exception failure) {
                failure.printStackTrace();
            }
            if (!columnExists) {
                Bukkit.getLogger().info("New fights table detected. No need to migrate...");
                plugin.getConfiguration().set("legacy-fight-format", false);
                plugin.saveConfig();
                Bukkit.getLogger().info("Automatically disabled legacy-fight-format");
            } else {
                Bukkit.getLogger().warning("Migrating SQL database (" + migrationKey
                        + "). This may take a while...");
                Bukkit.getLogger().warning("Be sure you have the latest web-addon or otherwise it will break.");
                Bukkit.getLogger().info("Copying 'fights' table to 'fights_old' as a backup.");
                try {
                    PreparedStatement statement =
                            connection.prepareStatement("CREATE TABLE fights_old AS SELECT * FROM fights");
                    try {
                        statement.execute();
                    } catch (Throwable failure) {
                        if (statement != null) {
                            try {
                                statement.close();
                            } catch (Throwable throwable) {
                                if (throwable != failure) {
                                    failure.addSuppressed(throwable);
                                }
                            }
                        }
                        throw failure;
                    }
                    if (statement != null) {
                        statement.close();
                    }
                } catch (Exception failure) {
                    Bukkit.getLogger().warning("Backup failed. Aborting. ");
                    failure.printStackTrace();
                    Bukkit.getPluginManager().disablePlugin(plugin);
                    return;
                }
                Bukkit.getLogger().warning("Dropping current fights table");
                try {
                    PreparedStatement statement = connection.prepareStatement("DROP TABLE fights");
                    try {
                        statement.execute();
                    } catch (Throwable failure) {
                        if (statement != null) {
                            try {
                                statement.close();
                            } catch (Throwable throwable) {
                                if (throwable != failure) {
                                    failure.addSuppressed(throwable);
                                }
                            }
                        }
                        throw failure;
                    }
                    if (statement != null) {
                        statement.close();
                    }
                } catch (Exception failure) {
                    failure.printStackTrace();
                    Bukkit.getLogger().warning("Something went wrong");
                    return;
                }
                Bukkit.getLogger().warning("Table dropped! Creating a new one");
                plugin.mySQL.createTables();
                Scheduler.runAsync(() -> {
                    Bukkit.getLogger().info("Converting old fights asynchronously. OK to join now.");
                    List<String[]> queries = this.getQueries();
                    Bukkit.getLogger().info("Found " + queries.size() + " matches in fights_old. Converting...");
                    int count = 0;
                    for (String[] parts : queries) {
                        try {
                            LegacySavedFight legacySavedFight =
                                    LegacySavedFight.fromArray(parts, UUID.fromString(parts[16]));
                            legacySavedFight.toSavedFight().saveToDatabase();
                            if (++count % 50 == 0) {
                                Bukkit.getLogger().info("Converting fights progress: "
                                        + count + "/" + queries.size());
                            }
                        } catch (Exception failure) {
                            Bukkit.getLogger().warning("Failed to migrate fight: " + parts[16]);
                            failure.printStackTrace();
                        }
                    }
                    Bukkit.getLogger().info(
                            "Migration completed! Hopefully successfully! (May still be saving, please wait a few minutes)");
                });
                plugin.getFileManager().getDataConfig().set(migrationKey, true);
                plugin.getFileManager().saveDataFile();
                plugin.saveConfig();
                Bukkit.getLogger().info("Automatically disabled legacy-fight-format.");
            }
        }
    }

    private List<String[]> getQueries() {
        ArrayList<String[]> queries = new ArrayList<>();
        try {
            Connection connection = StrikePractice.getInstance().mySQL.getConnection();
            try {
                PreparedStatement statement = connection.prepareStatement("SELECT * FROM fights_old");
                try {
                    ResultSet resultSet = statement.executeQuery();
                    while (resultSet.next()) {
                        String[] parts = new String[] {
                            resultSet.getString("winners"), resultSet.getString("losers"),
                                    resultSet.getString("kit_info"), resultSet.getString("arena"),
                                    resultSet.getString("started"), resultSet.getString("ended"),
                                    resultSet.getString("winners_old_elos"),
                                    resultSet.getString("losers_old_elos"), resultSet.getString("winners_new_elos"),
                                    resultSet.getString("losers_new_elos"), resultSet.getString("inventories"),
                                    resultSet.getString("hits"), resultSet.getString("longest_combo"),
                            resultSet.getString("potions_thrown"), resultSet.getString("potions_missed"),
                                    resultSet.getString("potion_accuracy"), resultSet.getString("playback")
                        };
                        queries.add(parts);
                    }
                    resultSet.close();
                } catch (Throwable failure) {
                    if (statement != null) {
                        try {
                            statement.close();
                        } catch (Throwable throwable) {
                            if (throwable != failure) {
                                failure.addSuppressed(throwable);
                            }
                        }
                    }
                    throw failure;
                }
                if (statement != null) {
                    statement.close();
                }
            } catch (Throwable failure) {
                if (connection != null) {
                    try {
                        connection.close();
                    } catch (Throwable throwable) {
                        if (throwable != failure) {
                            failure.addSuppressed(throwable);
                        }
                    }
                }
                throw failure;
            }
            if (connection != null) {
                connection.close();
            }
        } catch (Exception failure) {
            failure.printStackTrace();
        }
        return queries;
    }
}
