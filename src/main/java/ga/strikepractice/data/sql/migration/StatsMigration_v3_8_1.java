package ga.strikepractice.data.sql.migration;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;

import java.sql.Connection;
import java.sql.PreparedStatement;

public class StatsMigration_v3_8_1 {
    public void migrate(StrikePractice plugin, Connection connection) {
        String migrationKey = "database-migration.stats-v3_8_1";
        if (!this.needsMigration(connection)) {
            return;
        }

        Bukkit.getLogger().warning("Migrating SQL database (" + migrationKey + ").");
        Bukkit.getLogger().warning("Be sure you have the latest web-addon or otherwise it may break.");
        String[] parts = new String[] {
            "ALTER TABLE stats ADD sumo_wins int NOT NULL DEFAULT 0 AFTER brackets",
                    "ALTER TABLE stats ADD juggernaut int NOT NULL DEFAULT 0 AFTER sumo_wins",
                    "ALTER TABLE stats DROP PRIMARY KEY",
                    "ALTER TABLE stats ADD ID INT NOT NULL AUTO_INCREMENT FIRST, ADD PRIMARY KEY (ID)",
                    "CREATE UNIQUE INDEX uuid_index ON stats (uuid)",
                    "ALTER TABLE fight_players ADD `id` INT NOT NULL AUTO_INCREMENT PRIMARY KEY;"
        };
        for (String column : parts) {
            try {
                PreparedStatement statement = connection.prepareStatement(column);
                try {
                    statement.execute();
                } catch (Throwable failure) {
                    if (statement != null) {
                        try {
                            statement.close();
                        } catch (Throwable throwable) {
                            failure.addSuppressed(throwable);
                        }
                    }
                    throw failure;
                }
                if (statement != null) {
                    statement.close();
                }
            } catch (Exception failure) {
                failure.printStackTrace();
            }
        }
        Bukkit.getLogger().warning("Finished migrating SQL database (" + migrationKey + ").");
    }

    private boolean needsMigration(Connection connection) {
        String sql = "SHOW COLUMNS FROM stats LIKE 'sumo_wins'";
        try {
            PreparedStatement statement = connection.prepareStatement("SHOW COLUMNS FROM stats LIKE 'sumo_wins'");
            boolean needsMigration;
            try {
                needsMigration = !statement.executeQuery().next();
            } catch (Throwable failure) {
                if (statement != null) {
                    try {
                        statement.close();
                    } catch (Throwable throwable) {
                        failure.addSuppressed(throwable);
                    }
                }
                throw failure;
            }
            if (statement != null) {
                statement.close();
            }
            return needsMigration;
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to check if migration is needed.");
            failure.printStackTrace();
            return false;
        }
    }
}
