package ga.strikepractice.matchrecorder.storage;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.data.sql.MySQL;
import ga.strikepractice.data.sql.SQLDatabaseQuerierKt;

import kotlin.Unit;
import kotlin.jdk7.AutoCloseableKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.Ref.ObjectRef;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.StringReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

public final class DatabaseStoredReplay implements StoredReplay {

    private final StrikePractice plugin;

    private final String name;

    private final UUID uuid;

    private YamlConfiguration config;

    public DatabaseStoredReplay(StrikePractice var1, String name, UUID uuid) {
        this.plugin = var1;
        this.name = name;
        this.uuid = uuid;
        this.load();
    }

    private final void load() {
        try {
            final ObjectRef var1 = new ObjectRef();
            var1.element = "";
            MySQL var10000 = this.plugin.mySQL;
            SQLDatabaseQuerierKt.withConnection(
                    var10000,
                    (Function1)
                            (new Function1<Connection, Unit>() {

                                public final Unit invoke(Connection var1x) {
                                    try {
                                        java.sql.PreparedStatement var2 =
                                                var1x.prepareStatement(
                                                        "SELECT * FROM replays WHERE replay_id = ?");
                                        DatabaseStoredReplay var3 = DatabaseStoredReplay.this;
                                        ObjectRef var4 = var1;
                                        Throwable var5 = null;
                                        try {
                                            PreparedStatement var6 = (PreparedStatement) var2;
                                            var6.setString(1, var3.uuid.toString());
                                            ResultSet var8 = var6.executeQuery();
                                            if (var8.next()) {
                                                String var10001 = var8.getString("replay_data");
                                                var4.element = var10001;
                                                var8.close();
                                            }
                                            Unit var13 = Unit.INSTANCE;
                                        } catch (Throwable var11) {
                                            var5 = var11;
                                            throw var11;
                                        } finally {
                                            AutoCloseableKt.closeFinally(var2, var5);
                                        }
                                        DatabaseStoredReplay.this.config =
                                                YamlConfiguration.loadConfiguration(
                                                        new StringReader((String) var1.element));
                                        return kotlin.Unit.INSTANCE;
                                    } catch (java.sql.SQLException _sqlEx) {
                                        throw new RuntimeException(_sqlEx);
                                    }
                                }
                            }));
        } catch (Exception var2) {
            var2.printStackTrace();
        }
    }

    @Override
    public YamlConfiguration getConfig() {
        YamlConfiguration var10000 = this.config;
        Intrinsics.checkNotNull(this.config);
        return var10000;
    }

    @Override
    public void save() {
        try {
            MySQL var10000 = this.plugin.mySQL;
            SQLDatabaseQuerierKt.withConnection(
                    var10000,
                    (Function1)
                            (new Function1<Connection, Integer>() {

                                public final Integer invoke(Connection var1) {
                                    try {
                                        java.sql.PreparedStatement var2 =
                                                var1.prepareStatement(
                                                        "INSERT INTO replays (replay_id, name, replay_data) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE name = ?, replay_data = ?");
                                        DatabaseStoredReplay var3 = DatabaseStoredReplay.this;
                                        Throwable var4 = null;
                                        try {
                                            PreparedStatement var5 = (PreparedStatement) var2;
                                            YamlConfiguration var10000x = var3.config;
                                            Intrinsics.checkNotNull(var10000x);
                                            String var7 = var10000x.saveToString();
                                            var5.setString(1, var3.uuid.toString());
                                            var5.setString(2, var3.name);
                                            var5.setString(3, var7);
                                            var5.setString(4, var3.name);
                                            var5.setString(5, var7);
                                            return var5.executeUpdate();
                                        } catch (Throwable var10) {
                                            var4 = var10;
                                            throw var10;
                                        } finally {
                                            AutoCloseableKt.closeFinally(var2, var4);
                                        }
                                    } catch (java.sql.SQLException _sqlEx) {
                                        throw new RuntimeException(_sqlEx);
                                    }
                                }
                            }));
        } catch (Exception var2) {
            var2.printStackTrace();
        }
    }

    @Override
    public void reload() {
        this.load();
    }
}
