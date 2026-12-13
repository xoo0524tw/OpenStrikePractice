package ga.strikepractice.matchrecorder.storage;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.data.sql.MySQL;
import ga.strikepractice.data.sql.SQLDatabaseQuerierKt;
import ga.strikepractice.utils.CheckedFailure;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Ref.ObjectRef;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.StringReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Objects;
import java.util.UUID;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class DatabaseStoredReplay implements StoredReplay {
    private final StrikePractice plugin;
    private final String name;
    private final UUID uuid;
    private YamlConfiguration config;

    public DatabaseStoredReplay(StrikePractice plugin, String name, UUID uuid) {
        checkNotNullParameter(plugin, "plugin");
        checkNotNullParameter(name, "name");
        checkNotNullParameter(uuid, "uuid");
        this.plugin = plugin;
        this.name = name;
        this.uuid = uuid;
        this.load();
    }

    private final void load() {
        try {
            final ObjectRef<String> replayDataRef = new ObjectRef<>();
            replayDataRef.element = "";
            MySQL mySQL = this.plugin.mySQL;
            Function1<Connection, Unit> operation = new Function1<Connection, Unit>() {
                public final Unit invoke(Connection connection) {
                    checkNotNullParameter(connection, "conn");
                    try {
                        DatabaseStoredReplay replay = DatabaseStoredReplay.this;
                        try (java.sql.PreparedStatement statement =
                                connection.prepareStatement("SELECT * FROM replays WHERE replay_id = ?")) {
                            statement.setString(1, replay.uuid.toString());
                            ResultSet resultSet = statement.executeQuery();
                            if (resultSet.next()) {
                                String replayData = resultSet.getString("replay_data");
                                replayDataRef.element = replayData;
                                resultSet.close();
                            }
                        }
                        DatabaseStoredReplay.this.config =
                                YamlConfiguration.loadConfiguration(new StringReader(replayDataRef.element));
                        return kotlin.Unit.INSTANCE;
                    } catch (java.sql.SQLException sqlException) {
                        throw CheckedFailure.propagate(sqlException);
                    }
                }
            };
            SQLDatabaseQuerierKt.withConnection(mySQL, (Function1) operation);
        } catch (Exception failure) {
            if (!(failure instanceof java.io.IOException)) {
                throw failure;
            }
            failure.printStackTrace();
        }
    }

    @Override
    public YamlConfiguration getConfig() {
        YamlConfiguration config = this.config;
        Objects.requireNonNull(this.config);
        return config;
    }

    @Override
    public void save() {
        try {
            MySQL mySQL = this.plugin.mySQL;
            Function1<Connection, Integer> operation = new Function1<Connection, Integer>() {
                public final Integer invoke(Connection connection) {
                    checkNotNullParameter(connection, "conn");
                    try {
                        DatabaseStoredReplay replay = DatabaseStoredReplay.this;
                        try (java.sql.PreparedStatement statement = connection.prepareStatement(
                                "INSERT INTO replays (replay_id, name, replay_data) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE name = ?, replay_data = ?")) {
                            YamlConfiguration config = replay.config;
                            Objects.requireNonNull(config);
                            String serialized = config.saveToString();
                            statement.setString(1, replay.uuid.toString());
                            statement.setString(2, replay.name);
                            statement.setString(3, serialized);
                            statement.setString(4, replay.name);
                            statement.setString(5, serialized);
                            return statement.executeUpdate();
                        }
                    } catch (java.sql.SQLException sqlException) {
                        throw CheckedFailure.propagate(sqlException);
                    }
                }
            };
            SQLDatabaseQuerierKt.withConnection(mySQL, (Function1) operation);
        } catch (Exception failure) {
            if (!(failure instanceof java.io.IOException)) {
                throw failure;
            }
            failure.printStackTrace();
        }
    }

    @Override
    public void reload() {
        this.load();
    }
}
