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
        long var2 = System.currentTimeMillis();
        MySQL var10000 = context.getPlugin().mySQL;
        ResultSet var4 =
                SQLDatabaseQuerierKt.withConnection(
                        var10000,
                        (Connection conn) -> {
                            try {
                                return conn.prepareStatement("SELECT replay_id, name FROM replays")
                                        .executeQuery();
                            } catch (java.sql.SQLException e) {
                                throw new RuntimeException(e);
                            }
                        });
        try {
            while (var4.next() && !context.isStopTask()) {
                try {
                    SPDebugger.debug("Loading replay " + var4.getString("name"));
                    UUID var15 = UUID.fromString(var4.getString("replay_id"));
                    StrikePractice var10002 = context.getPlugin();
                    DatabaseStoredReplay var16 = new DatabaseStoredReplay(var10002, "", var15);
                    Object var17 = var16.getConfig().get("match");
                    if (var17 != null && var17 instanceof RecordedMatch) {
                        if (var2 - ((RecordedMatch) var17).getStarted()
                                > context.getDaysToRemove()) {
                            deleteReplay(context, var15);
                            int var19 = context.getRemovedMatches();
                            context.setRemovedMatches(var19 + 1);
                        } else {
                            int var8 = context.getLoadedMatches();
                            context.setLoadedMatches(var8 + 1);
                            for (UUID var9 : ((RecordedMatch) var17).getPlayers().keySet()) {
                                Map var21 = context.getRecordedDuels();
                                List var10 = (List) var21.getOrDefault(var9, new ArrayList());
                                var10.add(var17);
                                context.getRecordedDuels().put(var9, var10);
                            }
                        }
                    } else {
                        deleteReplay(context, var15);
                        Bukkit.getLogger()
                                .info(
                                        "Deleted an invalid replay file in replays database: "
                                                + var4.getString("name"));
                    }
                } catch (Exception var14) {
                    var14.printStackTrace();
                    try {
                        Bukkit.getLogger()
                                .warning(
                                        "The database replay recorded match could not be loaded: "
                                                + var4.getString("name"));
                    } catch (java.sql.SQLException ignored) {
                    }
                }
            }
        } catch (java.sql.SQLException var15) {
            throw new RuntimeException(var15);
        }
    }

    private static final void deleteReplay(CacheInitContext var0, final UUID var1) {
        MySQL var10000 = var0.getPlugin().mySQL;
        SQLDatabaseQuerierKt.withConnection(
                var10000,
                (Function1)
                        (new Function1<Connection, PreparedStatement>() {

                            public final PreparedStatement invoke(Connection var1x) {
                                try {
                                    PreparedStatement var2 =
                                            var1x.prepareStatement(
                                                    "DELETE FROM replays WHERE replay_id = ?");
                                    UUID var3 = var1;
                                    PreparedStatement var4 = var2;
                                    var4.setString(1, var3.toString());
                                    var4.executeUpdate();
                                    return var2;
                                } catch (java.sql.SQLException _sqlEx) {
                                    throw new RuntimeException(_sqlEx);
                                }
                            }
                        }));
    }
}
