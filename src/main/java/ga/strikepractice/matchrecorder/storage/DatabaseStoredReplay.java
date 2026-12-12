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

    public DatabaseStoredReplay(StrikePractice plugin, String name, UUID uuid) {
        this.plugin = plugin;
        this.name = name;
        this.uuid = uuid;
        this.load();
    }

    private final void load() {
        try {
            final ObjectRef objectRef = new ObjectRef();
            objectRef.element = "";
            MySQL mySQL = this.plugin.mySQL;
            Function1<Connection, Unit> operation = new Function1<Connection, Unit>() {
                public final Unit invoke(Connection connection) {
                    try {
                        java.sql.PreparedStatement statement =
                                connection.prepareStatement("SELECT * FROM replays WHERE replay_id = ?");
                        DatabaseStoredReplay replay = DatabaseStoredReplay.this;
                        ObjectRef capturedObjectRef = objectRef;
                        Throwable primaryFailure = null;
                        try {
                            PreparedStatement activeStatement = (PreparedStatement) statement;
                            activeStatement.setString(1, replay.uuid.toString());
                            ResultSet resultSet = activeStatement.executeQuery();
                            if (resultSet.next()) {
                                String replayData = resultSet.getString("replay_data");
                                capturedObjectRef.element = replayData;
                                resultSet.close();
                            }
                            Unit instance = Unit.INSTANCE;
                        } catch (Throwable failure) {
                            primaryFailure = failure;
                            throw failure;
                        } finally {
                            AutoCloseableKt.closeFinally(statement, primaryFailure);
                        }
                        DatabaseStoredReplay.this.config =
                                YamlConfiguration.loadConfiguration(new StringReader((String) objectRef.element));
                        return kotlin.Unit.INSTANCE;
                    } catch (java.sql.SQLException _sqlEx) {
                        throw new RuntimeException(_sqlEx);
                    }
                }
            };
            SQLDatabaseQuerierKt.withConnection(mySQL, (Function1) operation);
        } catch (Exception failure) {
            failure.printStackTrace();
        }
    }

    @Override
    public YamlConfiguration getConfig() {
        YamlConfiguration config = this.config;
        Intrinsics.checkNotNull(this.config);
        return config;
    }

    @Override
    public void save() {
        try {
            MySQL mySQL = this.plugin.mySQL;
            Function1<Connection, Integer> operation = new Function1<Connection, Integer>() {
                public final Integer invoke(Connection connection) {
                    try {
                        java.sql.PreparedStatement statement = connection.prepareStatement(
                                "INSERT INTO replays (replay_id, name, replay_data) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE name = ?, replay_data = ?");
                        DatabaseStoredReplay replay = DatabaseStoredReplay.this;
                        Throwable primaryFailure = null;
                        try {
                            PreparedStatement activeStatement = (PreparedStatement) statement;
                            YamlConfiguration config = replay.config;
                            Intrinsics.checkNotNull(config);
                            String serialized = config.saveToString();
                            activeStatement.setString(1, replay.uuid.toString());
                            activeStatement.setString(2, replay.name);
                            activeStatement.setString(3, serialized);
                            activeStatement.setString(4, replay.name);
                            activeStatement.setString(5, serialized);
                            return activeStatement.executeUpdate();
                        } catch (Throwable failure) {
                            primaryFailure = failure;
                            throw failure;
                        } finally {
                            AutoCloseableKt.closeFinally(statement, primaryFailure);
                        }
                    } catch (java.sql.SQLException _sqlEx) {
                        throw new RuntimeException(_sqlEx);
                    }
                }
            };
            SQLDatabaseQuerierKt.withConnection(mySQL, (Function1) operation);
        } catch (Exception failure) {
            failure.printStackTrace();
        }
    }

    @Override
    public void reload() {
        this.load();
    }
}
