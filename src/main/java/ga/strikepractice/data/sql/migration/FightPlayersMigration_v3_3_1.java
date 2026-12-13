package ga.strikepractice.data.sql.migration;

import ga.strikepractice.StrikePractice;
import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.sql.Connection;
import java.sql.PreparedStatement;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class FightPlayersMigration_v3_3_1 {
    public final void perform(StrikePractice plugin, Connection conn) {
        checkNotNullParameter(plugin, "plugin");
        checkNotNullParameter(conn, "conn");
        String migrationKey = "database-migration.fight-players-v3_3_1";
        YamlConfiguration config = plugin.getFileManager().getDataConfig();
        Objects.requireNonNull(config);
        if (!config.getBoolean(migrationKey)) {
            Bukkit.getLogger().warning("Migrating SQL database (" + migrationKey + ").");
            config = plugin.getFileManager().getDataConfig();
            Objects.requireNonNull(config);
            config.set(migrationKey, true);
            plugin.getFileManager().saveDataFile();
        }
        String sql = "ALTER IGNORE TABLE fight_players ADD UNIQUE INDEX uniq_players (uuid, fight);";
        try (java.sql.PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.execute();
        } catch (Exception ignored) {
        }
    }
}
