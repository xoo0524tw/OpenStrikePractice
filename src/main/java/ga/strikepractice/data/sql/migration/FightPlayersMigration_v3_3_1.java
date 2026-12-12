package ga.strikepractice.data.sql.migration;

import ga.strikepractice.StrikePractice;

import kotlin.jdk7.AutoCloseableKt;
import kotlin.jvm.internal.Intrinsics;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.sql.Connection;
import java.sql.PreparedStatement;

public final class FightPlayersMigration_v3_3_1 {
    public final void perform(StrikePractice plugin, Connection conn) {
        String migrationKey = "database-migration.fight-players-v3_3_1";
        YamlConfiguration config = plugin.getFileManager().getDataConfig();
        Intrinsics.checkNotNull(config);
        if (!config.getBoolean(migrationKey)) {
            Bukkit.getLogger().warning("Migrating SQL database (" + migrationKey + ").");
            config = plugin.getFileManager().getDataConfig();
            Intrinsics.checkNotNull(config);
            config.set(migrationKey, true);
            plugin.getFileManager().saveDataFile();
        }
        String[] parts = new String[] {
            "ALTER IGNORE TABLE fight_players ADD UNIQUE INDEX uniq_players (uuid, fight);"
        };
        String[] statements = parts;
        int index = 0;
        for (int i = statements.length; index < i; index++) {
            String statement = statements[index];
            try {
                java.sql.PreparedStatement preparedQuery = conn.prepareStatement(statement);
                Throwable primaryFailure = null;
                try {
                    PreparedStatement activeStatement = (PreparedStatement) preparedQuery;
                    boolean unusedFlag = activeStatement.execute();
                } catch (Throwable failure) {
                    primaryFailure = failure;
                    throw failure;
                } finally {
                    AutoCloseableKt.closeFinally(preparedQuery, primaryFailure);
                }
            } catch (Exception ignored) {
            }
        }
    }
}
