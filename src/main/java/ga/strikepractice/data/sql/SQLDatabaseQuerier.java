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

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
        if (stats.length() > 30 || stats.contains(" ")) {
            String errorMessage = "invalid 'stats':" + stats;
            throw new IllegalArgumentException(errorMessage.toString());
        }
        if (!Stats.allStatsColumns().contains(stats)) {
            String errorMessage = "invalid 'stats':" + stats;
            throw new IllegalArgumentException(errorMessage.toString());
        }
        CharSequence charSequence = stats;
        if (!new Regex("[a-zA-Z0-9_-]+").matches(charSequence)) {
            String errorMessage = "invalid 'stats':" + stats;
            throw new IllegalArgumentException(errorMessage.toString());
        }
        final LinkedHashMap<String, Double> scoresByPlayer = new LinkedHashMap<>();
        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Unit> operation = new Function1<Connection, Unit>() {
            public final Unit invoke(Connection connection) {
                try {
                    java.sql.Statement statement = connection.createStatement();
                    Throwable primaryFailure = null;
                    try {
                        String sql = "SELECT username, " + stats + " from stats order by "
                                + stats + " desc limit " + limit;
                        java.sql.ResultSet resultSet = statement.executeQuery(sql);
                        Throwable resultFailure = null;
                        try {
                            while (resultSet.next()) {
                                String username = resultSet.getString("username");
                                if (!scoresByPlayer.containsKey(username)) {
                                    scoresByPlayer.put(username, resultSet.getDouble(stats));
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
        return scoresByPlayer;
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
        final LinkedHashMap<String, Double> countsByPlayer = new LinkedHashMap<>();
        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Unit> operation = new Function1<Connection, Unit>() {
            public final Unit invoke(Connection connection) {
                try {
                    String query = "SELECT username, COUNT(*) as count\n"
                            + "FROM fight_players fp\n"
                            + "         JOIN fights f ON f.started = fp.fight\n"
                            + "WHERE is_winner = ? " + (kit != null ? "AND kit=?" : "")
                            + "\nGROUP BY uuid\nORDER BY count DESC\nLIMIT " + limit;
                    java.sql.PreparedStatement statement = connection.prepareStatement(query);
                    Throwable primaryFailure = null;
                    try {
                        statement.setBoolean(1, wins);
                        if (kit != null) {
                            statement.setString(2, kit.getName());
                        }
                        java.sql.ResultSet resultSet = statement.executeQuery();
                        Throwable resultFailure = null;
                        try {
                            while (resultSet.next()) {
                                String username = resultSet.getString("username");
                                if (!countsByPlayer.containsKey(username)) {
                                    countsByPlayer.put(username, resultSet.getDouble("count"));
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
        return countsByPlayer;
    }

    @Override
    public int getStat(final UUID uuid, final String stats) {
        if (!this.hasPlayerRow(uuid)) {
            return stats.startsWith("elo_") ? DatabaseManager.startingElo : 0;
        }

        MySQL mySQL = this.plugin.mySQL;
        Function1<Connection, Integer> operation = new Function1<Connection, Integer>() {
            public final Integer invoke(Connection connection) {
                try {
                    java.sql.PreparedStatement statement =
                            connection.prepareStatement("SELECT * FROM stats WHERE uuid= ?");
                    Throwable primaryFailure = null;
                    try {
                        statement.setString(1, uuid.toString());
                        java.sql.ResultSet resultSet = statement.executeQuery();
                        Throwable resultFailure = null;
                        int statValue;
                        try {
                            statValue = resultSet.next() ? resultSet.getInt(stats)
                                    : (stats.startsWith("elo_") ? DatabaseManager.startingElo : 0);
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
                    SQLDatabaseQuerier querier = SQLDatabaseQuerier.this;
                    Throwable primaryFailure = null;
                    try {
                        statement.setString(1, stats.getUUID().toString());
                        java.sql.ResultSet resultSet = statement.executeQuery();
                        Throwable resultFailure = null;
                        try {
                            if (resultSet.next()) {
                                stats.setBracketsWins(resultSet.getInt("brackets"));
                                stats.setDeaths(resultSet.getInt("deaths"));
                                stats.setKills(resultSet.getInt("kills"));
                                stats.setLmsWins(resultSet.getInt("lms"));
                                stats.setPartyVsPartyWins(resultSet.getInt("party_vs_party_wins"));
                                HashMap<String, Integer> ratings = new HashMap<>(querier.plugin.kits.size());
                                for (BattleKit kit : querier.plugin.kits) {
                                    if (!kit.isElo()) {
                                        continue;
                                    }
                                    String column = Stats.eloColumn(kit);
                                    int elo = resultSet.getInt(column);
                                    ratings.put(column, elo == 0 ? DatabaseManager.startingElo : elo);
                                }
                                stats.setPlayerElos(ratings);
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
                    Throwable primaryFailure = null;
                    try {
                        statement.setInt(1, statValue);
                        statement.setString(2, uuid.toString());
                        return statement.executeUpdate();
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
                    SQLDatabaseQuerier querier = SQLDatabaseQuerier.this;
                    Throwable primaryFailure = null;
                    try {
                        int count = 1;
                        statement.setInt(count++, stats.getKills());
                        statement.setInt(count++, stats.getDeaths());
                        statement.setInt(count++, stats.getLMSWins());
                        statement.setInt(count++, stats.getBracketsWins());
                        statement.setInt(count++, stats.getPartyVsPartyWins());
                        statement.setInt(count++, stats.getGlobalElo());
                        statement.setInt(count++, stats.getSumoWins());
                        statement.setInt(count++, stats.getJuggernautWins());
                        for (BattleKit kit : querier.plugin.kits) {
                            if (kit.isElo()) {
                                statement.setInt(count++, stats.getElo(kit));
                            }
                        }
                        statement.setString(count, playerId.toString());
                        return statement.executeUpdate();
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
                    Throwable primaryFailure = null;
                    try {
                        statement.setString(1, player.getName());
                        statement.setString(2, playerId.toString());
                        return statement.executeUpdate();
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
        final IntRef winStreak = new IntRef();
        long now = System.currentTimeMillis();
        try {
            SPDebugger.debug("Starting countWinStreak for " + uuid + " with kit="
                    + (kit != null ? kit.getName() : null));
            MySQL mySQL = this.plugin.mySQL;
            Function1<Connection, Unit> operation = new Function1<Connection, Unit>() {
                public final Unit invoke(Connection connection) {
                    try {
                        String query = "SELECT is_winner FROM fight_players fp\n"
                                + "JOIN fights f ON f.started = fp.fight\n"
                                + "WHERE uuid = ? \n" + (kit != null ? "AND kit = ?" : "")
                                + "\nORDER BY f.started DESC LIMIT 200";
                        java.sql.PreparedStatement statement = connection.prepareStatement(query);
                        Throwable primaryFailure = null;
                        try {
                            statement.setString(1, uuid.toString());
                            if (kit != null) {
                                statement.setString(2, kit.getName());
                            }
                            java.sql.ResultSet resultSet = statement.executeQuery();
                            Throwable resultFailure = null;
                            try {
                                while (resultSet.next() && resultSet.getBoolean("is_winner")) {
                                    winStreak.element++;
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
        return winStreak.element;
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
                            Throwable primaryFailure = null;
                            int filteredCount;
                            try {
                                statement.setString(1, kit.getName());
                                statement.setBoolean(2, wins);
                                statement.setString(3, playerId.toString());
                                java.sql.ResultSet resultSet = statement.executeQuery();
                                Throwable resultFailure = null;
                                int count;
                                try {
                                    count = resultSet.next() ? resultSet.getInt(1) : 0;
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
                            Throwable primaryFailure = null;
                            int totalCount;
                            try {
                                statement.setBoolean(1, wins);
                                statement.setString(2, playerId.toString());
                                java.sql.ResultSet resultSet = statement.executeQuery();
                                Throwable resultFailure = null;
                                int count;
                                try {
                                    count = resultSet.next() ? resultSet.getInt(1) : 0;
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
                        Throwable primaryFailure = null;
                        try {
                            statement.setString(1, playerId.toString());
                            java.sql.ResultSet resultSet = statement.executeQuery();
                            Throwable resultFailure = null;
                            boolean found;
                            try {
                                found = resultSet.next();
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
                    String query = "INSERT INTO stats \n"
                            + "(uuid, username, kills, deaths, lms, brackets, \n"
                            + "party_vs_party_wins, " + SQLDatabaseQuerier.this.eloColumnsSql
                            + ")\nVALUES (?, ?, '0', '0', '0', '0', '0', "
                            + SQLDatabaseQuerier.this.defaultEloValuesSql + ")";
                    java.sql.PreparedStatement statement = connection.prepareStatement(query);
                    Throwable primaryFailure = null;
                    try {
                        statement.setString(1, playerId.toString());
                        String playerName = name;
                        if (name == null) {
                            playerName = "unknown";
                        }
                        statement.setString(2, playerName);
                        return statement.executeUpdate();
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
