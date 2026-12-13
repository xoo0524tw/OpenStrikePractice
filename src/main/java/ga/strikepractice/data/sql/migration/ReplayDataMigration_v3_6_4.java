package ga.strikepractice.data.sql.migration;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CheckedFailure;
import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.sql.Connection;
import java.sql.PreparedStatement;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class ReplayDataMigration_v3_6_4 {
    public final void perform(StrikePractice plugin, Connection connection) {
        checkNotNullParameter(plugin, "plugin");
        String migrationKey = "database-migration.replay-data-column-length-v3_6_4";
        YamlConfiguration config = plugin.getFileManager().getDataConfig();
        Objects.requireNonNull(config);
        if (config.getBoolean(migrationKey)) {
            return;
        }

        Bukkit.getLogger().info("Starting SQL migration " + migrationKey + "...");
        String sql = "ALTER TABLE replays MODIFY replay_data MEDIUMTEXT NOT NULL";
        if (connection != null) {
            try {
                PreparedStatement statement = connection.prepareStatement(sql);
                if (statement != null) {
                    statement.executeUpdate();
                }
            } catch (java.sql.SQLException sqlException) {
                throw CheckedFailure.propagate(sqlException);
            }
        }
        Bukkit.getLogger().info("Finished SQL migration " + migrationKey + '.');
    }
}
