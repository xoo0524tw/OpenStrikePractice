package ga.strikepractice.data.sql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.data.DatabaseManager;
import ga.strikepractice.data.sql.migration.FightPlayersMigration_v3_3_1;
import ga.strikepractice.data.sql.migration.FightsMigration_v3_3_0;
import ga.strikepractice.data.sql.migration.FightsReplaceMigration_v3_3_2;
import ga.strikepractice.data.sql.migration.ReplayDataMigration_v3_6_4;
import ga.strikepractice.data.sql.migration.StatsMigration_v3_8_1;
import ga.strikepractice.fights.savedfights.SavedFightDatabase;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.stats.Stats;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class MySQL {
    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String database;
    public boolean connected;
    public static final String STATS_TABLE = "stats";
    public static final String FIGHTS_TABLE = "fights";
    public static final String FIGHT_PLAYERS_TABLE = "fight_players";
    public SavedFightDatabase savedFightDatabase;
    public boolean shouldSaveFights;
    private HikariDataSource dataSource;

    public MySQL(String host, int port, String username, String password, String database) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.database = database;
        this.savedFightDatabase = new SavedFightDatabase(StrikePractice.getInstance());
        StrikePractice plugin = StrikePractice.getInstance();
        this.shouldSaveFights = plugin.getConfiguration().getBoolean("save-elo-fights")
                || plugin.getConfiguration().getBoolean("save-all-fights");
    }

    public void connect() {
        try {
            HikariConfig hikariConfig = new HikariConfig();
            String databaseOverrideConnectionUrl = StrikePractice.getInstance()
                    .getConfiguration().getString("database.override-connection-url");
            if (databaseOverrideConnectionUrl == null) {
                databaseOverrideConnectionUrl = "jdbc:mysql://" + this.host + ":" + this.port + "/" + this.database;
                if (!databaseOverrideConnectionUrl.contains("?")) {
                    databaseOverrideConnectionUrl = databaseOverrideConnectionUrl + "?";
                }
                databaseOverrideConnectionUrl = databaseOverrideConnectionUrl + "&autoReconnect=true";
            } else {
                Bukkit.getLogger().warning(
                        "Using database.override-connection-url and ignoring some database.* values (host, port, db)");
            }
            hikariConfig.setJdbcUrl(databaseOverrideConnectionUrl);
            hikariConfig.setUsername(this.username);
            hikariConfig.setPassword(this.password);
            hikariConfig.setPoolName("StrikePracticePool");
            hikariConfig.setMaximumPoolSize(10);
            hikariConfig.setMinimumIdle(2);
            hikariConfig.setIdleTimeout(300000L);
            hikariConfig.setMaxLifetime(600000L);
            hikariConfig.setConnectionTimeout(10000L);
            hikariConfig.setConnectionTestQuery("SELECT 1");
            hikariConfig.addDataSourceProperty("cachePrepStmts", "true");
            hikariConfig.addDataSourceProperty("prepStmtCacheSize", "250");
            hikariConfig.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            hikariConfig.addDataSourceProperty("useServerPrepStmts", "true");
            this.dataSource = new HikariDataSource(hikariConfig);
            this.connected = true;
            this.getConnection().close();
            Bukkit.getLogger().info("------------------------------------------");
            Bukkit.getLogger().info("Connected to the StrikePractice database");
            Bukkit.getLogger().info("------------------------------------------");
        } catch (Exception failure) {
            Bukkit.getLogger().warning("There was an error while connecting to the MySQL...");
            failure.printStackTrace();
        }
    }

    public void createTables() {
        StrikePractice plugin = StrikePractice.getInstance();
        try {
            Connection connection = this.getConnection();
            try {
                this.query(
                        "CREATE TABLE IF NOT EXISTS stats (uuid VARCHAR(36) NOT NULL UNIQUE PRIMARY KEY,username VARCHAR(16) NOT NULL, global_elo int NOT NULL, kills int NOT NULL, deaths int NOT NULL, lms int NOT NULL, brackets int NOT NULL, party_vs_party_wins int NOT NULL,INDEX username_index (username))");
                for (BattleKit kit : plugin.kits) {
                    if (kit.isElo()) {
                        this.addKitColumn(kit);
                    }
                }
                new FightsMigration_v3_3_0().migrate(plugin, connection);
                this.query(
                        "CREATE TABLE IF NOT EXISTS fights(id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, started  BIGINT NOT NULL UNIQUE,ended BIGINT NOT NULL UNIQUE,replay_id VARCHAR(36),arena VARCHAR(36),kit VARCHAR(36),mode VARCHAR(36),fight_data TEXT,INDEX f_started_index (started),INDEX f_ended_index (ended),INDEX f_replay_id_index (replay_id),INDEX f_mode_index (mode),INDEX f_kit_index (kit))");
                this.query(
                        "CREATE TABLE IF NOT EXISTS fight_players(uuid VARCHAR(36) NOT NULL,fight VARCHAR(16) NOT NULL,username VARCHAR(16) NOT NULL,is_winner BOOLEAN, player_data TEXT,INDEX fp_uuid_index(uuid),INDEX fp_fight_id_index(fight),INDEX fp_is_winner_index(is_winner))");
                this.query(
                        "CREATE TABLE IF NOT EXISTS replays (replay_id VARCHAR(36) PRIMARY KEY,name VARCHAR(512) NOT NULL,replay_data MEDIUMTEXT NOT NULL)");
                new FightPlayersMigration_v3_3_1().perform(plugin, connection);
                new FightsReplaceMigration_v3_3_2().perform(plugin, connection);
                new ReplayDataMigration_v3_6_4().perform(plugin, connection);
                new StatsMigration_v3_8_1().migrate(plugin, connection);
            } catch (Throwable failure) {
                if (connection != null) {
                    try {
                        connection.close();
                    } catch (Throwable throwable) {
                        failure.addSuppressed(throwable);
                    }
                }
                throw failure;
            }
            if (connection != null) {
                connection.close();
            }
        } catch (SQLException sqlException) {
            sqlException.printStackTrace();
        }
    }

    public void addKitColumn(BattleKit kit) {
        String eloColumn = Stats.eloColumn(kit);
        try {
            Connection connection = this.getConnection();
            try {
                PreparedStatement statement = connection.prepareStatement("ALTER TABLE stats ADD "
                        + eloColumn + " int NOT NULL DEFAULT " + DatabaseManager.startingElo);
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
            } catch (Throwable failure) {
                if (connection != null) {
                    try {
                        connection.close();
                    } catch (Throwable throwable) {
                        failure.addSuppressed(throwable);
                    }
                }
                throw failure;
            }
            if (connection != null) {
                connection.close();
            }
        } catch (Exception ignored) {
        }
    }

    public void close() {
        if (this.dataSource != null && !this.dataSource.isClosed()) {
            this.dataSource.close();
        }
        this.connected = false;
    }

    public Connection getConnection() {
        try {
            return this.dataSource.getConnection();
        } catch (SQLException sqlException) {
            throw new RuntimeException(sqlException);
        }
    }

    public void query(String sql, Object... parameters) {
        try {
            Connection connection = this.getConnection();
            try {
                PreparedStatement statement = connection.prepareStatement(sql);
                try {
                    for (int index = 0; index < parameters.length; index++) {
                        Object rawInteger = parameters[index];
                        if (rawInteger instanceof Integer) {
                            statement.setInt(index + 1, (Integer) rawInteger);
                        } else if (rawInteger instanceof Boolean) {
                            statement.setBoolean(index + 1, (Boolean) rawInteger);
                        } else {
                            statement.setString(index + 1, rawInteger == null ? null : rawInteger.toString());
                        }
                    }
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
            } catch (Throwable failure) {
                if (connection != null) {
                    try {
                        connection.close();
                    } catch (Throwable throwable) {
                        failure.addSuppressed(throwable);
                    }
                }
                throw failure;
            }
            if (connection != null) {
                connection.close();
            }
        } catch (SQLException sqlException) {
            sqlException.printStackTrace();
            Scheduler.runSync(() -> {
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (PermissionsManager.hasPermission(onlinePlayer, Permission.ADMIN)) {
                        onlinePlayer.sendMessage(ChatColor.RED
                                + "Failed to update data. Be sure you restart the server after editing kits etc! (Query: "
                                + sql + ")");
                    }
                }
            });
        }
    }

    @Deprecated
    public ResultSet getResult(String sql) {
        try {
            Connection connection = this.getConnection();
            ResultSet resultSet;
            try {
                Statement statement = connection.createStatement();
                try {
                    resultSet = statement.executeQuery(sql);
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
            } catch (Throwable failure) {
                if (connection != null) {
                    try {
                        connection.close();
                    } catch (Throwable throwable) {
                        failure.addSuppressed(throwable);
                    }
                }
                throw failure;
            }
            if (connection != null) {
                connection.close();
            }
            return resultSet;
        } catch (SQLException sqlException) {
            sqlException.printStackTrace();
            Scheduler.runSync(() -> {
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (PermissionsManager.hasPermission(onlinePlayer, Permission.ADMIN)) {
                        onlinePlayer.sendMessage(ChatColor.RED + "Failed to collect data (Query: " + sql + ")");
                    }
                }
            });
            return null;
        }
    }
}
