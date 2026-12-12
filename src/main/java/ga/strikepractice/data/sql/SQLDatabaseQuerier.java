package ga.strikepractice.data.sql;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.data.DatabaseManager;
import ga.strikepractice.data.DatabaseQuerier;
import ga.strikepractice.stats.PlayerStats;
import ga.strikepractice.stats.Stats;
import ga.strikepractice.utils.SPDebugger;

import kotlin.Unit;
import kotlin.jdk7.AutoCloseableKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Ref.IntRef;
import kotlin.text.Regex;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class SQLDatabaseQuerier implements DatabaseQuerier {
    private final StrikePractice plugin;
    private String eloColumnsSql;
    private String defaultEloValuesSql;
    private String updateStatsSql;

    public SQLDatabaseQuerier(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @Override
    public void initialize() {
        StringBuilder builder = new StringBuilder();
        StringBuilder columnBuilder = new StringBuilder();
        for (BattleKit kit : StrikePractice.getInstance().kits) {
            if (kit.isElo()) {
                builder.append(Stats.eloColumn(kit)).append(", ");
                columnBuilder.append("'").append(DatabaseManager.startingElo).append("'").append(", ");
            }
        }
        builder.append("global_elo");
        this.eloColumnsSql = builder.toString();
        columnBuilder.append("'").append(DatabaseManager.startingElo).append("'");
        this.defaultEloValuesSql = columnBuilder.toString();
        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("kills");
        queryBuilder.append(" = ?,");
        queryBuilder.append("deaths");
        queryBuilder.append(" = ?,");
        queryBuilder.append("lms");
        queryBuilder.append(" = ?,");
        queryBuilder.append("brackets");
        queryBuilder.append(" = ?,");
        queryBuilder.append("party_vs_party_wins");
        queryBuilder.append(" = ?,");
        queryBuilder.append("global_elo");
        queryBuilder.append(" = ?,");
        queryBuilder.append("sumo_wins");
        queryBuilder.append(" = ?,");
        queryBuilder.append("juggernaut");
        queryBuilder.append(" = ?,");
        for (BattleKit kit : this.plugin.kits) {
            if (kit.isElo()) {
                String eloColumn = Stats.eloColumn(kit);
                queryBuilder.append(eloColumn);
                queryBuilder.append(" = ?,");
            }
        }
        queryBuilder.deleteCharAt(queryBuilder.length() - 1);
        this.updateStatsSql = queryBuilder.toString();
    }

    @Override
    public LinkedHashMap<String, Double> getTopStats(final String stats, final int limit) {
        if (stats.length() > 30 || StringsKt.contains(stats, " ", false)) {
            boolean unusedFlag = false;
            String errorMessage = "invalid 'stats':" + stats;
            throw new IllegalArgumentException(errorMessage.toString());
        }
        if (!Stats.allStatsColumns().contains(stats)) {
            boolean unusedFlag = false;
            String errorMessage = "invalid 'stats':" + stats;
            throw new IllegalArgumentException(errorMessage.toString());
        }
        CharSequence charSequence = stats;
        if (!new Regex("[a-zA-Z0-9_-]+").matches(charSequence)) {
            boolean unusedFlag = false;
            String errorMessage = "invalid 'stats':" + stats;
            throw new IllegalArgumentException(errorMessage.toString());
        }
        final LinkedHashMap linkedHashMap = new LinkedHashMap();
        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Unit> operation = new Function1<Connection, Unit>() {
            public final Unit invoke(Connection connection) {
                try {
                    java.sql.Statement statement = connection.createStatement();
                    String column = stats;
                    int rowLimit = limit;
                    LinkedHashMap capturedLinkedHashMap = linkedHashMap;
                    Throwable primaryFailure = null;
                    try {
                        Statement activeStatement = (Statement) statement;
                        String sql = "SELECT username, " + column + " from stats order by "
                                + column + " desc limit " + rowLimit;
                        java.sql.ResultSet resultSet = activeStatement.executeQuery(sql);
                        Throwable resultFailure = null;
                        try {
                            ResultSet rows = (ResultSet) resultSet;
                            while (rows.next()) {
                                String username = rows.getString("username");
                                if (!capturedLinkedHashMap.containsKey(username)) {
                                    Map mapping = capturedLinkedHashMap;
                                    mapping.put(username, rows.getDouble(column));
                                }
                            }
                            Unit instance = Unit.INSTANCE;
                        } catch (Throwable failure) {
                            resultFailure = failure;
                            throw failure;
                        } finally {
                            AutoCloseableKt.closeFinally(resultSet, resultFailure);
                        }
                        Unit instance = Unit.INSTANCE;
                    } catch (Throwable failure) {
                        primaryFailure = failure;
                        throw failure;
                    } finally {
                        AutoCloseableKt.closeFinally(statement, primaryFailure);
                    }
                    return kotlin.Unit.INSTANCE;
                } catch (java.sql.SQLException _sqlEx) {
                    throw new RuntimeException(_sqlEx);
                }
            }
        };
        SQLDatabaseQuerierKt.withConnection(mySQL, (Function1) operation);
        return linkedHashMap;
    }

    @Override
    public LinkedHashMap<String, Double> getTopWins(BattleKit kit, int limit) {
        return this.saveStat(kit, limit, true);
    }

    @Override
    public LinkedHashMap<String, Double> getTopLosses(BattleKit kit, int limit) {
        return this.saveStat(kit, limit, false);
    }

    private final LinkedHashMap<String, Double> saveStat(final BattleKit kit, final int limit, final boolean wins) {
        final LinkedHashMap linkedHashMap = new LinkedHashMap();
        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Unit> operation = new Function1<Connection, Unit>() {
            public final Unit invoke(Connection connection) {
                try {
                    java.sql.PreparedStatement statement = connection.prepareStatement(StringsKt.trimIndent(
                            "\n                    SELECT username, COUNT(*) as count\n                    FROM fight_players fp\n                             JOIN fights f ON f.started = fp.fight\n                    WHERE is_winner = ? "
                            + (kit != null ? "AND kit=?" : "")
                            + "\n                    GROUP BY uuid\n                    ORDER BY count DESC\n                    LIMIT "
                            + limit + "\n                        "));
                    boolean filterWins = wins;
                    BattleKit capturedKit = kit;
                    LinkedHashMap capturedLinkedHashMap = linkedHashMap;
                    Throwable primaryFailure = null;
                    try {
                        PreparedStatement activeStatement = (PreparedStatement) statement;
                        activeStatement.setBoolean(1, filterWins);
                        if (capturedKit != null) {
                            activeStatement.setString(2, capturedKit.getName());
                        }
                        java.sql.ResultSet resultSet = activeStatement.executeQuery();
                        Throwable resultFailure = null;
                        try {
                            ResultSet rows = (ResultSet) resultSet;
                            while (rows.next()) {
                                String username = rows.getString("username");
                                if (!capturedLinkedHashMap.containsKey(username)) {
                                    Map mapping = capturedLinkedHashMap;
                                    mapping.put(username, rows.getDouble("count"));
                                }
                            }
                            Unit instance = Unit.INSTANCE;
                        } catch (Throwable failure) {
                            resultFailure = failure;
                            throw failure;
                        } finally {
                            AutoCloseableKt.closeFinally(resultSet, resultFailure);
                        }
                        Unit instance = Unit.INSTANCE;
                    } catch (Throwable failure) {
                        primaryFailure = failure;
                        throw failure;
                    } finally {
                        AutoCloseableKt.closeFinally(statement, primaryFailure);
                    }
                    return kotlin.Unit.INSTANCE;
                } catch (java.sql.SQLException _sqlEx) {
                    throw new RuntimeException(_sqlEx);
                }
            }
        };
        SQLDatabaseQuerierKt.withConnection(mySQL, (Function1) operation);
        return linkedHashMap;
    }

    @Override
    public int getStat(final UUID uuid, final String stats) {
        if (!this.hasPlayerRow(uuid)) {
            return StringsKt.startsWith(stats, "elo_", false) ? DatabaseManager.startingElo : 0;
        }

        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Integer> operation = new Function1<Connection, Integer>() {
            public final Integer invoke(Connection connection) {
                try {
                    java.sql.PreparedStatement statement =
                            connection.prepareStatement("SELECT * FROM stats WHERE uuid= ?");
                    UUID playerId = uuid;
                    String statColumn = stats;
                    Throwable primaryFailure = null;
                    try {
                        PreparedStatement activeStatement = (PreparedStatement) statement;
                        activeStatement.setString(1, playerId.toString());
                        java.sql.ResultSet resultSet = activeStatement.executeQuery();
                        Throwable resultFailure = null;
                        int statValue;
                        try {
                            ResultSet rows = (ResultSet) resultSet;
                            statValue = rows.next() ? rows.getInt(statColumn) : (StringsKt.startsWith(
                                    statColumn, "elo_", false) ? DatabaseManager.startingElo : 0);
                        } catch (Throwable failure) {
                            resultFailure = failure;
                            throw failure;
                        } finally {
                            AutoCloseableKt.closeFinally(resultSet, resultFailure);
                        }
                        return statValue;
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
        return SQLDatabaseQuerierKt.<Number>withConnection(
                mySQL, (Function1<? super Connection, ? extends Number>) operation).intValue();
    }

    @Override
    public void loadStats(final PlayerStats stats) {
        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Unit> operation = new Function1<Connection, Unit>() {
            public final Unit invoke(Connection connection) {
                try {
                    java.sql.PreparedStatement statement =
                            connection.prepareStatement("SELECT * FROM stats WHERE uuid = ?");
                    PlayerStats playerStats = stats;
                    SQLDatabaseQuerier querier = SQLDatabaseQuerier.this;
                    Throwable primaryFailure = null;
                    try {
                        PreparedStatement activeStatement = (PreparedStatement) statement;
                        activeStatement.setString(1, playerStats.getUUID().toString());
                        java.sql.ResultSet resultSet = activeStatement.executeQuery();
                        Throwable resultFailure = null;
                        try {
                            ResultSet rows = (ResultSet) resultSet;
                            if (rows.next()) {
                                playerStats.setBracketsWins(rows.getInt("brackets"));
                                playerStats.setDeaths(rows.getInt("deaths"));
                                playerStats.setKills(rows.getInt("kills"));
                                playerStats.setLmsWins(rows.getInt("lms"));
                                playerStats.setPartyVsPartyWins(rows.getInt("party_vs_party_wins"));
                                HashMap<String, Integer> ratings = new HashMap<>(querier.plugin.kits.size());
                                for (BattleKit kit : querier.plugin.kits) {
                                    if (!kit.isElo()) {
                                        continue;
                                    }
                                    String column = Stats.eloColumn(kit);
                                    int elo = rows.getInt(column);
                                    ratings.put(column, elo == 0 ? DatabaseManager.startingElo : elo);
                                }
                                playerStats.setPlayerElos(ratings);
                            }
                            Unit instance = Unit.INSTANCE;
                        } catch (Throwable failure) {
                            resultFailure = failure;
                            throw failure;
                        } finally {
                            AutoCloseableKt.closeFinally(resultSet, resultFailure);
                        }
                        Unit instance = Unit.INSTANCE;
                    } catch (Throwable failure) {
                        primaryFailure = failure;
                        throw failure;
                    } finally {
                        AutoCloseableKt.closeFinally(statement, primaryFailure);
                    }
                    return kotlin.Unit.INSTANCE;
                } catch (java.sql.SQLException _sqlEx) {
                    throw new RuntimeException(_sqlEx);
                }
            }
        };
        SQLDatabaseQuerierKt.withConnection(mySQL, (Function1) operation);
    }

    @Override
    public void saveStat(final UUID uuid, final String stats, final int statValue) {
        this.hasPlayerNameRow(uuid);
        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Integer> operation = new Function1<Connection, Integer>() {
            public final Integer invoke(Connection connection) {
                try {
                    java.sql.PreparedStatement statement =
                            connection.prepareStatement("UPDATE stats SET " + stats + " = ? WHERE uuid = ?");
                    int amount = statValue;
                    UUID playerId = uuid;
                    Throwable primaryFailure = null;
                    try {
                        PreparedStatement activeStatement = (PreparedStatement) statement;
                        activeStatement.setInt(1, amount);
                        activeStatement.setString(2, playerId.toString());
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
    }

    @Override
    public void saveStats(final PlayerStats stats) {
        final UUID playerId = stats.getUUID();
        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Integer> operation = new Function1<Connection, Integer>() {
            public final Integer invoke(Connection connection) {
                try {
                    java.sql.PreparedStatement statement = connection.prepareStatement("UPDATE stats SET "
                            + SQLDatabaseQuerier.this.updateStatsSql + " WHERE uuid = ?");
                    PlayerStats playerStats = stats;
                    SQLDatabaseQuerier querier = SQLDatabaseQuerier.this;
                    UUID capturedPlayerId = playerId;
                    Throwable primaryFailure = null;
                    try {
                        PreparedStatement activeStatement = (PreparedStatement) statement;
                        int count = 1;
                        activeStatement.setInt(count++, playerStats.getKills());
                        activeStatement.setInt(count++, playerStats.getDeaths());
                        activeStatement.setInt(count++, playerStats.getLMSWins());
                        activeStatement.setInt(count++, playerStats.getBracketsWins());
                        activeStatement.setInt(count++, playerStats.getPartyVsPartyWins());
                        activeStatement.setInt(count++, playerStats.getGlobalElo());
                        activeStatement.setInt(count++, playerStats.getSumoWins());
                        activeStatement.setInt(count++, playerStats.getJuggernautWins());
                        for (BattleKit kit : querier.plugin.kits) {
                            if (kit.isElo()) {
                                activeStatement.setInt(count++, playerStats.getElo(kit));
                            }
                        }
                        activeStatement.setString(count, capturedPlayerId.toString());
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
    }

    @Override
    public void loadPlayer(final Player player) {
        final UUID playerId = player.getUniqueId();
        this.hasPlayerNameRow(playerId);
        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Integer> operation = new Function1<Connection, Integer>() {
            public final Integer invoke(Connection connection) {
                try {
                    java.sql.PreparedStatement statement =
                            connection.prepareStatement("UPDATE stats SET username = ? WHERE uuid = ?");
                    Player targetPlayer = player;
                    UUID capturedPlayerId = playerId;
                    Throwable primaryFailure = null;
                    try {
                        PreparedStatement activeStatement = (PreparedStatement) statement;
                        activeStatement.setString(1, targetPlayer.getName());
                        activeStatement.setString(2, capturedPlayerId.toString());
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
    }

    @Override
    public int countLosses(UUID uuid, BattleKit kit) {
        return this.saveStat(uuid, kit, false);
    }

    @Override
    public int countWins(UUID uuid, BattleKit kit) {
        return this.saveStat(uuid, kit, true);
    }

    @Override
    public int countWinStreak(final UUID uuid, final BattleKit kit) {
        final IntRef intRef = new IntRef();
        long now = System.currentTimeMillis();
        try {
            SPDebugger.debug("Starting countWinStreak for " + uuid + " with kit="
                    + (kit != null ? kit.getName() : null));
            MySQL mySQL = this.plugin.mySQL;
            Function1<Connection, Unit> operation = new Function1<Connection, Unit>() {
                public final Unit invoke(Connection connection) {
                    try {
                        java.sql.PreparedStatement statement = connection.prepareStatement(StringsKt.trimIndent(
                                "\n                SELECT is_winner FROM fight_players fp\n                JOIN fights f ON f.started = fp.fight\n                WHERE uuid = ? \n                "
                                + (kit != null ? "AND kit = ?" : "")
                                + "\n                ORDER BY f.started DESC LIMIT 200\n            "));
                        UUID playerId = uuid;
                        BattleKit capturedKit = kit;
                        IntRef capturedIntRef = intRef;
                        Throwable primaryFailure = null;
                        try {
                            PreparedStatement activeStatement = (PreparedStatement) statement;
                            activeStatement.setString(1, playerId.toString());
                            if (capturedKit != null) {
                                activeStatement.setString(2, capturedKit.getName());
                            }
                            java.sql.ResultSet resultSet = activeStatement.executeQuery();
                            Throwable resultFailure = null;
                            try {
                                ResultSet rows = (ResultSet) resultSet;
                                while (rows.next() && rows.getBoolean("is_winner")) {
                                    int previousCount = capturedIntRef.element++;
                                }
                                Unit instance = Unit.INSTANCE;
                            } catch (Throwable failure) {
                                resultFailure = failure;
                                throw failure;
                            } finally {
                                AutoCloseableKt.closeFinally(resultSet, resultFailure);
                            }
                            Unit instance = Unit.INSTANCE;
                        } catch (Throwable failure) {
                            primaryFailure = failure;
                            throw failure;
                        } finally {
                            AutoCloseableKt.closeFinally(statement, primaryFailure);
                        }
                        return kotlin.Unit.INSTANCE;
                    } catch (java.sql.SQLException _sqlEx) {
                        throw new RuntimeException(_sqlEx);
                    }
                }
            };
            SQLDatabaseQuerierKt.withConnection(mySQL, (Function1) operation);
        } finally {
            SPDebugger.Companion companion = SPDebugger.Companion;
            SPDebugger.debug("countWinStreak took " + (System.currentTimeMillis() - now) + "ms");
            if (System.currentTimeMillis() - now > 2000L) {
                Bukkit.getLogger().warning("[StrikePractice] Counting win streak took "
                        + (System.currentTimeMillis() - now) + " ms. Your database may be slow.");
            }
        }
        return intRef.element;
    }

    private final int saveStat(final UUID playerId, final BattleKit kit, final boolean wins) {
        long now = System.currentTimeMillis();
        try {
            SPDebugger.debug("counting fights for " + playerId + " kit=" + (kit != null ? kit.getName() : null)
                    + " wins=" + wins);
            MySQL mySQL = this.plugin.mySQL;
            Function1<Connection, Integer> operation = new Function1<Connection, Integer>() {
                public final Integer invoke(Connection connection) {
                    try {
                        int fightCount;
                        if (kit != null) {
                            java.sql.PreparedStatement statement = connection.prepareStatement(
                                    "SELECT COUNT(*) FROM fight_players fp JOIN fights f ON f.started=fp.fight WHERE kit=? AND is_winner=? AND uuid=? ");
                            BattleKit capturedKit = kit;
                            boolean filterWins = wins;
                            UUID capturedPlayerId = playerId;
                            Throwable primaryFailure = null;
                            int filteredCount;
                            try {
                                PreparedStatement activeStatement = (PreparedStatement) statement;
                                activeStatement.setString(1, capturedKit.getName());
                                activeStatement.setBoolean(2, filterWins);
                                activeStatement.setString(3, capturedPlayerId.toString());
                                java.sql.ResultSet resultSet = activeStatement.executeQuery();
                                Throwable resultFailure = null;
                                int count;
                                try {
                                    ResultSet rows = (ResultSet) resultSet;
                                    count = rows.next() ? rows.getInt(1) : 0;
                                } catch (Throwable failure) {
                                    resultFailure = failure;
                                    throw failure;
                                } finally {
                                    AutoCloseableKt.closeFinally(resultSet, resultFailure);
                                }
                                filteredCount = count;
                            } catch (Throwable failure) {
                                primaryFailure = failure;
                                throw failure;
                            } finally {
                                AutoCloseableKt.closeFinally(statement, primaryFailure);
                            }
                            fightCount = filteredCount;
                        } else {
                            java.sql.PreparedStatement statement = connection.prepareStatement(
                                    "SELECT COUNT(*) FROM fight_players WHERE is_winner=? AND uuid=?");
                            boolean filterWins = wins;
                            UUID capturedPlayerId = playerId;
                            Throwable primaryFailure = null;
                            int totalCount;
                            try {
                                PreparedStatement activeStatement = (PreparedStatement) statement;
                                activeStatement.setBoolean(1, filterWins);
                                activeStatement.setString(2, capturedPlayerId.toString());
                                java.sql.ResultSet resultSet = activeStatement.executeQuery();
                                Throwable resultFailure = null;
                                int count;
                                try {
                                    ResultSet rows = (ResultSet) resultSet;
                                    count = rows.next() ? rows.getInt(1) : 0;
                                } catch (Throwable failure) {
                                    resultFailure = failure;
                                    throw failure;
                                } finally {
                                    AutoCloseableKt.closeFinally(resultSet, resultFailure);
                                }
                                totalCount = count;
                            } catch (Throwable failure) {
                                primaryFailure = failure;
                                throw failure;
                            } finally {
                                AutoCloseableKt.closeFinally(statement, primaryFailure);
                            }
                            fightCount = totalCount;
                        }
                        return fightCount;
                    } catch (java.sql.SQLException _sqlEx) {
                        throw new RuntimeException(_sqlEx);
                    }
                }
            };
            return SQLDatabaseQuerierKt.<Number>withConnection(
                    mySQL, (Function1<? super Connection, ? extends Number>) operation).intValue();
        } finally {
            SPDebugger.Companion companion = SPDebugger.Companion;
            SPDebugger.debug("counting fights took " + (System.currentTimeMillis() - now) + "ms");
            if (System.currentTimeMillis() - now > 2000L) {
                Bukkit.getLogger().warning("[StrikePractice] Counting some stats based on fights took "
                        + (System.currentTimeMillis() - now) + " ms. Your database may be slow.");
            }
        }
    }

    private final boolean hasPlayerRow(final UUID playerId) {
        boolean hasRow;
        try {
            MySQL mySQL = this.plugin.mySQL;
            Function1<Connection, Boolean> operation = new Function1<Connection, Boolean>() {
                public final Boolean invoke(Connection connection) {
                    try {
                        java.sql.PreparedStatement statement =
                                connection.prepareStatement("SELECT * FROM stats WHERE uuid=?");
                        UUID capturedPlayerId = playerId;
                        Throwable primaryFailure = null;
                        try {
                            PreparedStatement activeStatement = (PreparedStatement) statement;
                            activeStatement.setString(1, capturedPlayerId.toString());
                            java.sql.ResultSet resultSet = activeStatement.executeQuery();
                            Throwable resultFailure = null;
                            boolean found;
                            try {
                                ResultSet rows = (ResultSet) resultSet;
                                found = rows.next();
                            } catch (Throwable failure) {
                                resultFailure = failure;
                                throw failure;
                            } finally {
                                AutoCloseableKt.closeFinally(resultSet, resultFailure);
                            }
                            return found;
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
            hasRow = SQLDatabaseQuerierKt.<Boolean>withConnection(
                    mySQL, (Function1<? super Connection, ? extends Boolean>) operation);
        } catch (Exception failure) {
            failure.printStackTrace();
            hasRow = false;
        }
        return hasRow;
    }

    private final boolean hasPlayerNameRow(final UUID playerId) {
        if (this.hasPlayerRow(playerId)) {
            return false;
        }

        final String name = Bukkit.getPlayer(playerId) != null ? Bukkit.getPlayer(playerId).getName()
                : Bukkit.getOfflinePlayer(playerId).getName();
        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Integer> operation = new Function1<Connection, Integer>() {
            public final Integer invoke(Connection connection) {
                try {
                    java.sql.PreparedStatement statement = connection.prepareStatement(StringsKt.trimIndent(
                            "\n                INSERT INTO stats \n                (uuid, username, kills, deaths, lms, brackets, \n                party_vs_party_wins, "
                            + SQLDatabaseQuerier.this.eloColumnsSql
                            + ")\n                VALUES (?, ?, '0', '0', '0', '0', '0', "
                            + SQLDatabaseQuerier.this.defaultEloValuesSql + ")\n                "));
                    UUID capturedPlayerId = playerId;
                    String username = name;
                    Throwable primaryFailure = null;
                    try {
                        PreparedStatement activeStatement = (PreparedStatement) statement;
                        activeStatement.setString(1, capturedPlayerId.toString());
                        String playerName = username;
                        if (username == null) {
                            playerName = "unknown";
                        }
                        activeStatement.setString(2, playerName);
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
        return true;
    }
}
