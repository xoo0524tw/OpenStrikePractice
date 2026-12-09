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
        String var3 = "database-migration.fight-players-v3_3_1";
        YamlConfiguration var10000 = plugin.getFileManager().getDataConfig();
        Intrinsics.checkNotNull(var10000);
        if (!var10000.getBoolean(var3)) {
            Bukkit.getLogger().warning("Migrating SQL database (" + var3 + ").");
            var10000 = plugin.getFileManager().getDataConfig();
            Intrinsics.checkNotNull(var10000);
            var10000.set(var3, true);
            plugin.getFileManager().saveDataFile();
        }
        String[] var5 =
                new String[] {
                    "ALTER IGNORE TABLE fight_players ADD UNIQUE INDEX uniq_players (uuid, fight);"
                };
        String[] var4 = var5;
        int var18 = 0;
        for (int var6 = var4.length; var18 < var6; var18++) {
            String var7 = var4[var18];
            try {
                java.sql.PreparedStatement var8 = conn.prepareStatement(var7);
                Throwable var9 = null;
                try {
                    PreparedStatement var10 = (PreparedStatement) var8;
                    boolean var19 = var10.execute();
                } catch (Throwable var15) {
                    var9 = var15;
                    throw var15;
                } finally {
                    AutoCloseableKt.closeFinally(var8, var9);
                }
            } catch (Exception var17) {
            }
        }
    }
}
