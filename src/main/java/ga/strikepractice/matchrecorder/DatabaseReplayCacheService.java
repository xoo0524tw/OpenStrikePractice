package ga.strikepractice.matchrecorder;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.data.sql.MySQL;
import ga.strikepractice.data.sql.SQLDatabaseQuerierKt;
import ga.strikepractice.matchrecorder.storage.DatabaseStoredReplay;
import ga.strikepractice.utils.SPDebugger;

import kotlin.jvm.functions.Function1;

import org.bukkit.Bukkit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DatabaseReplayCacheService implements ReplayCacheService {
    @Override
    public void loadCache(CacheInitContext context) {
        long now = System.currentTimeMillis();
        MySQL mySQL = context.getPlugin().mySQL;
        ResultSet resultSet = SQLDatabaseQuerierKt.withConnection(mySQL, (Connection conn) -> {
            try {
                return conn.prepareStatement("SELECT replay_id, name FROM replays").executeQuery();
            } catch (java.sql.SQLException e) {
                throw new RuntimeException(e);
            }
        });
        try {
            while (resultSet.next() && !context.isStopTask()) {
                try {
                    SPDebugger.debug("Loading replay " + resultSet.getString("name"));
                    UUID playerId = UUID.fromString(resultSet.getString("replay_id"));
                    StrikePractice plugin = context.getPlugin();
                    DatabaseStoredReplay databaseStoredReplay = new DatabaseStoredReplay(plugin, "", playerId);
                    Object match = databaseStoredReplay.getConfig().get("match");
                    if (match != null && match instanceof RecordedMatch) {
                        if (now - ((RecordedMatch) match).getStarted() > context.getDaysToRemove()) {
                            deleteReplay(context, playerId);
                            int removedMatches = context.getRemovedMatches();
                            context.setRemovedMatches(removedMatches + 1);
                        } else {
                            int loadedMatches = context.getLoadedMatches();
                            context.setLoadedMatches(loadedMatches + 1);
                            for (UUID currentPlayerId : ((RecordedMatch) match).getPlayers().keySet()) {
                                Map recordedDuels = context.getRecordedDuels();
                                List orDefault =
                                        (List) recordedDuels.getOrDefault(currentPlayerId, new ArrayList());
                                orDefault.add(match);
                                context.getRecordedDuels().put(currentPlayerId, orDefault);
                            }
                        }
                    } else {
                        deleteReplay(context, playerId);
                        Bukkit.getLogger().info("Deleted an invalid replay file in replays database: "
                                + resultSet.getString("name"));
                    }
                } catch (Exception failure) {
                    failure.printStackTrace();
                    try {
                        Bukkit.getLogger().warning("The database replay recorded match could not be loaded: "
                                + resultSet.getString("name"));
                    } catch (java.sql.SQLException ignored) {
                    }
                }
            }
        } catch (java.sql.SQLException sqlException) {
            throw new RuntimeException(sqlException);
        }
    }

    private static final void deleteReplay(CacheInitContext cacheInitContext, final UUID replayId) {
        MySQL mySQL = cacheInitContext.getPlugin().mySQL;
        SQLDatabaseQuerierKt.withConnection(mySQL, (Function1) (new Function1<Connection, PreparedStatement>() {
            public final PreparedStatement invoke(Connection connection) {
                try {
                    PreparedStatement statement =
                            connection.prepareStatement("DELETE FROM replays WHERE replay_id = ?");
                    UUID capturedPlayerId = replayId;
                    PreparedStatement activeStatement = statement;
                    activeStatement.setString(1, capturedPlayerId.toString());
                    activeStatement.executeUpdate();
                    return statement;
                } catch (java.sql.SQLException _sqlEx) {
                    throw new RuntimeException(_sqlEx);
                }
            }
        }));
    }
}
