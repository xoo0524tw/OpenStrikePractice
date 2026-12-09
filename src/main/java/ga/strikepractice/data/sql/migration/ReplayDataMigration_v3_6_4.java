package ga.strikepractice.data.sql.migration;

import ga.strikepractice.StrikePractice;

import kotlin.jvm.internal.Intrinsics;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.sql.Connection;
import java.sql.PreparedStatement;

public final class ReplayDataMigration_v3_6_4 {
    public final void perform(StrikePractice plugin, Connection var2) {
        String var3 = "database-migration.replay-data-column-length-v3_6_4";
        YamlConfiguration var10000 = plugin.getFileManager().getDataConfig();
        Intrinsics.checkNotNull(var10000);
        if (!var10000.getBoolean(var3)) {
            Bukkit.getLogger().info("Starting SQL migration " + var3 + "...");
            String var4 = "ALTER TABLE replays MODIFY replay_data MEDIUMTEXT NOT NULL";
            if (var2 != null) {
                try {
                    PreparedStatement var5 = var2.prepareStatement(var4);
                    if (var5 != null) {
                        var5.executeUpdate();
                    }
                } catch (java.sql.SQLException var6) {
                    throw new RuntimeException(var6);
                }
            }
            Bukkit.getLogger().info("Finished SQL migration " + var3 + 46);
        }
    }
}
