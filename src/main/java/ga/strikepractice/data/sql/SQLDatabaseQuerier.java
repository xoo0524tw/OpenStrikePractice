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

    public SQLDatabaseQuerier(StrikePractice var1) {
        this.plugin = var1;
    }

    @Override
    public void initialize() {
        StringBuilder var1 = new StringBuilder();
        StringBuilder var2 = new StringBuilder();
        for (BattleKit var4 : StrikePractice.getInstance().kits) {
            if (var4.isElo()) {
                var1.append(Stats.eloColumn(var4)).append(", ");
                var2.append("'").append(DatabaseManager.startingElo).append("'").append(", ");
            }
        }
        var1.append("global_elo");
        this.eloColumnsSql = var1.toString();
        var2.append("'").append(DatabaseManager.startingElo).append("'");
        this.defaultEloValuesSql = var2.toString();
        StringBuilder var7 = new StringBuilder();
        var7.append("kills");
        var7.append(" = ?,");
        var7.append("deaths");
        var7.append(" = ?,");
        var7.append("lms");
        var7.append(" = ?,");
        var7.append("brackets");
        var7.append(" = ?,");
        var7.append("party_vs_party_wins");
        var7.append(" = ?,");
        var7.append("global_elo");
        var7.append(" = ?,");
        var7.append("sumo_wins");
        var7.append(" = ?,");
        var7.append("juggernaut");
        var7.append(" = ?,");
        for (BattleKit var5 : this.plugin.kits) {
            if (var5.isElo()) {
                String var6 = Stats.eloColumn(var5);
                var7.append(var6);
                var7.append(" = ?,");
            }
        }
        var7.deleteCharAt(var7.length() - 1);
        this.updateStatsSql = var7.toString();
    }

    @Override
    public LinkedHashMap<String, Double> getTopStats(final String stats, final int var2) {
        if (stats.length() > 30 || StringsKt.contains(stats, " ", false)) {
            boolean var9 = false;
            String var10 = "invalid 'stats':" + stats;
            throw new IllegalArgumentException(var10.toString());
        } else if (!Stats.allStatsColumns().contains(stats)) {
            boolean var7 = false;
            String var8 = "invalid 'stats':" + stats;
            throw new IllegalArgumentException(var8.toString());
        } else {
            CharSequence var3 = stats;
            if (!new Regex("[a-zA-Z0-9_-]+").matches(var3)) {
                boolean var4 = false;
                String var6 = "invalid 'stats':" + stats;
                throw new IllegalArgumentException(var6.toString());
            } else {
                final LinkedHashMap var5 = new LinkedHashMap();
                MySQL var10000 = this.plugin.mySQL;
                SQLDatabaseQuerierKt.withConnection(
                        var10000,
                        (Function1)
                                (new Function1<Connection, Unit>() {

                                    public final Unit invoke(Connection var1x) {
                                        try {
                                            java.sql.Statement var2x = var1x.createStatement();
                                            String var3x = stats;
                                            int var4 = var2;
                                            LinkedHashMap var5x = var5;
                                            Throwable var6 = null;
                                            try {
                                                Statement var7 = (Statement) var2x;
                                                String var9 =
                                                        "SELECT username, "
                                                                + var3x
                                                                + " from stats order by "
                                                                + var3x
                                                                + " desc limit "
                                                                + var4;
                                                java.sql.ResultSet var10 = var7.executeQuery(var9);
                                                Throwable var11 = null;
                                                try {
                                                    ResultSet var12 = (ResultSet) var10;
                                                    while (var12.next()) {
                                                        String var14 = var12.getString("username");
                                                        if (!var5x.containsKey(var14)) {
                                                            Map var10000x = var5x;
                                                            var10000x.put(
                                                                    var14, var12.getDouble(var3x));
                                                        }
                                                    }
                                                    Unit var28 = Unit.INSTANCE;
                                                } catch (Throwable var23) {
                                                    var11 = var23;
                                                    throw var23;
                                                } finally {
                                                    AutoCloseableKt.closeFinally(var10, var11);
                                                }
                                                Unit var27 = Unit.INSTANCE;
                                            } catch (Throwable var25) {
                                                var6 = var25;
                                                throw var25;
                                            } finally {
                                                AutoCloseableKt.closeFinally(var2x, var6);
                                            }
                                            return kotlin.Unit.INSTANCE;
                                        } catch (java.sql.SQLException _sqlEx) {
                                            throw new RuntimeException(_sqlEx);
                                        }
                                    }
                                }));
                return var5;
            }
        }
    }

    @Override
    public LinkedHashMap<String, Double> getTopWins(BattleKit var1, int var2) {
        return this.saveStat(var1, var2, true);
    }

    @Override
    public LinkedHashMap<String, Double> getTopLosses(BattleKit var1, int var2) {
        return this.saveStat(var1, var2, false);
    }

    private final LinkedHashMap<String, Double> saveStat(
            final BattleKit var1, final int var2, final boolean var3) {
        final LinkedHashMap var4 = new LinkedHashMap();
        MySQL var10000 = this.plugin.mySQL;
        SQLDatabaseQuerierKt.withConnection(
                var10000,
                (Function1)
                        (new Function1<Connection, Unit>() {

                            public final Unit invoke(Connection var1x) {
                                try {
                                    java.sql.PreparedStatement var2x =
                                            var1x.prepareStatement(
                                                    StringsKt.trimIndent(
                                                            "\n                    SELECT username, COUNT(*) as count\n                    FROM fight_players fp\n                             JOIN fights f ON f.started = fp.fight\n                    WHERE is_winner = ? "
                                                                    + (var1 != null
                                                                            ? "AND kit=?"
                                                                            : "")
                                                                    + "\n                    GROUP BY uuid\n                    ORDER BY count DESC\n                    LIMIT "
                                                                    + var2
                                                                    + "\n                        "));
                                    boolean var3x = var3;
                                    BattleKit var4x = var1;
                                    LinkedHashMap var5 = var4;
                                    Throwable var6 = null;
                                    try {
                                        PreparedStatement var7 = (PreparedStatement) var2x;
                                        var7.setBoolean(1, var3x);
                                        if (var4x != null) {
                                            var7.setString(2, var4x.getName());
                                        }
                                        java.sql.ResultSet var11 = var7.executeQuery();
                                        Throwable var9 = null;
                                        try {
                                            ResultSet var27 = (ResultSet) var11;
                                            while (var27.next()) {
                                                String var13 = var27.getString("username");
                                                if (!var5.containsKey(var13)) {
                                                    Map var10000x = var5;
                                                    var10000x.put(var13, var27.getDouble("count"));
                                                }
                                            }
                                            Unit var28 = Unit.INSTANCE;
                                        } catch (Throwable var22) {
                                            var9 = var22;
                                            throw var22;
                                        } finally {
                                            AutoCloseableKt.closeFinally(var11, var9);
                                        }
                                        Unit var26 = Unit.INSTANCE;
                                    } catch (Throwable var24) {
                                        var6 = var24;
                                        throw var24;
                                    } finally {
                                        AutoCloseableKt.closeFinally(var2x, var6);
                                    }
                                    return kotlin.Unit.INSTANCE;
                                } catch (java.sql.SQLException _sqlEx) {
                                    throw new RuntimeException(_sqlEx);
                                }
                            }
                        }));
        return var4;
    }

    @Override
    public int getStat(final UUID uuid, final String stats) {
        if (this.hasPlayerRow(uuid)) {
            MySQL var10000 = this.plugin.mySQL;
            return SQLDatabaseQuerierKt.<Number>withConnection(
                            var10000,
                            (Function1<? super Connection, ? extends Number>)
                                    (new Function1<Connection, Integer>() {

                                        public final Integer invoke(Connection var1x) {
                                            try {
                                                java.sql.PreparedStatement var2x =
                                                        var1x.prepareStatement(
                                                                "SELECT * FROM stats WHERE uuid= ?");
                                                UUID var3 = uuid;
                                                String var4 = stats;
                                                Throwable var5 = null;
                                                try {
                                                    PreparedStatement var6 =
                                                            (PreparedStatement) var2x;
                                                    var6.setString(1, var3.toString());
                                                    java.sql.ResultSet var8 = var6.executeQuery();
                                                    Throwable var9 = null;
                                                    int var24;
                                                    try {
                                                        ResultSet var10 = (ResultSet) var8;
                                                        var24 =
                                                                var10.next()
                                                                        ? var10.getInt(var4)
                                                                        : (StringsKt.startsWith(
                                                                                        var4,
                                                                                        "elo_",
                                                                                        false)
                                                                                ? DatabaseManager
                                                                                        .startingElo
                                                                                : 0);
                                                    } catch (Throwable var20) {
                                                        var9 = var20;
                                                        throw var20;
                                                    } finally {
                                                        AutoCloseableKt.closeFinally(var8, var9);
                                                    }
                                                    return var24;
                                                } catch (Throwable var22) {
                                                    var5 = var22;
                                                    throw var22;
                                                } finally {
                                                    AutoCloseableKt.closeFinally(var2x, var5);
                                                }
                                            } catch (java.sql.SQLException _sqlEx) {
                                                throw new RuntimeException(_sqlEx);
                                            }
                                        }
                                    }))
                    .intValue();
        } else {
            return StringsKt.startsWith(stats, "elo_", false) ? DatabaseManager.startingElo : 0;
        }
    }

    @Override
    public void loadStats(final PlayerStats stats) {
        MySQL var10000 = this.plugin.mySQL;
        SQLDatabaseQuerierKt.withConnection(
                var10000,
                (Function1)
                        (new Function1<Connection, Unit>() {

                            public final Unit invoke(Connection var1x) {
                                try {
                                    java.sql.PreparedStatement var2 =
                                            var1x.prepareStatement(
                                                    "SELECT * FROM stats WHERE uuid = ?");
                                    PlayerStats var3 = stats;
                                    SQLDatabaseQuerier var4 = SQLDatabaseQuerier.this;
                                    Throwable var5 = null;
                                    try {
                                        PreparedStatement var6 = (PreparedStatement) var2;
                                        var6.setString(1, var3.getUUID().toString());
                                        java.sql.ResultSet var8 = var6.executeQuery();
                                        Throwable var9 = null;
                                        try {
                                            ResultSet var10 = (ResultSet) var8;
                                            if (var10.next()) {
                                                var3.setBracketsWins(var10.getInt("brackets"));
                                                var3.setDeaths(var10.getInt("deaths"));
                                                var3.setKills(var10.getInt("kills"));
                                                var3.setLmsWins(var10.getInt("lms"));
                                                var3.setPartyVsPartyWins(
                                                        var10.getInt("party_vs_party_wins"));
                                                HashMap var12 =
                                                        new HashMap(var4.plugin.kits.size());
                                                for (BattleKit var14 : var4.plugin.kits) {
                                                    if (var14.isElo()) {
                                                        String var15 = Stats.eloColumn(var14);
                                                        int var16 = var10.getInt(var15);
                                                        if (var16 == 0) {
                                                            var16 = DatabaseManager.startingElo;
                                                        }
                                                        Integer var17 = var16;
                                                        Map var10000x = var12;
                                                        var10000x.put(var15, var17);
                                                    }
                                                }
                                                var3.setPlayerElos(var12);
                                            }
                                            Unit var31 = Unit.INSTANCE;
                                        } catch (Throwable var26) {
                                            var9 = var26;
                                            throw var26;
                                        } finally {
                                            AutoCloseableKt.closeFinally(var8, var9);
                                        }
                                        Unit var30 = Unit.INSTANCE;
                                    } catch (Throwable var28) {
                                        var5 = var28;
                                        throw var28;
                                    } finally {
                                        AutoCloseableKt.closeFinally(var2, var5);
                                    }
                                    return kotlin.Unit.INSTANCE;
                                } catch (java.sql.SQLException _sqlEx) {
                                    throw new RuntimeException(_sqlEx);
                                }
                            }
                        }));
    }

    @Override
    public void saveStat(final UUID uuid, final String stats, final int var3) {
        this.hasPlayerNameRow(uuid);
        MySQL var10000 = this.plugin.mySQL;
        SQLDatabaseQuerierKt.withConnection(
                var10000,
                (Function1)
                        (new Function1<Connection, Integer>() {

                            public final Integer invoke(Connection var1x) {
                                try {
                                    java.sql.PreparedStatement var2x =
                                            var1x.prepareStatement(
                                                    "UPDATE stats SET "
                                                            + stats
                                                            + " = ? WHERE uuid = ?");
                                    int var3x = var3;
                                    UUID var4 = uuid;
                                    Throwable var5 = null;
                                    try {
                                        PreparedStatement var6 = (PreparedStatement) var2x;
                                        var6.setInt(1, var3x);
                                        var6.setString(2, var4.toString());
                                        return var6.executeUpdate();
                                    } catch (Throwable var10) {
                                        var5 = var10;
                                        throw var10;
                                    } finally {
                                        AutoCloseableKt.closeFinally(var2x, var5);
                                    }
                                } catch (java.sql.SQLException _sqlEx) {
                                    throw new RuntimeException(_sqlEx);
                                }
                            }
                        }));
    }

    @Override
    public void saveStats(final PlayerStats stats) {
        final UUID var2 = stats.getUUID();
        MySQL var10000 = this.plugin.mySQL;
        SQLDatabaseQuerierKt.withConnection(
                var10000,
                (Function1)
                        (new Function1<Connection, Integer>() {

                            public final Integer invoke(Connection var1x) {
                                try {
                                    java.sql.PreparedStatement var2x =
                                            var1x.prepareStatement(
                                                    "UPDATE stats SET "
                                                            + SQLDatabaseQuerier.this.updateStatsSql
                                                            + " WHERE uuid = ?");
                                    PlayerStats var3 = stats;
                                    SQLDatabaseQuerier var4 = SQLDatabaseQuerier.this;
                                    UUID var5 = var2;
                                    Throwable var6 = null;
                                    try {
                                        PreparedStatement var7 = (PreparedStatement) var2x;
                                        int var9 = 1;
                                        var7.setInt(var9++, var3.getKills());
                                        var7.setInt(var9++, var3.getDeaths());
                                        var7.setInt(var9++, var3.getLMSWins());
                                        var7.setInt(var9++, var3.getBracketsWins());
                                        var7.setInt(var9++, var3.getPartyVsPartyWins());
                                        var7.setInt(var9++, var3.getGlobalElo());
                                        var7.setInt(var9++, var3.getSumoWins());
                                        var7.setInt(var9++, var3.getJuggernautWins());
                                        for (BattleKit var11 : var4.plugin.kits) {
                                            if (var11.isElo()) {
                                                var7.setInt(var9++, var3.getElo(var11));
                                            }
                                        }
                                        var7.setString(var9, var5.toString());
                                        return var7.executeUpdate();
                                    } catch (Throwable var14) {
                                        var6 = var14;
                                        throw var14;
                                    } finally {
                                        AutoCloseableKt.closeFinally(var2x, var6);
                                    }
                                } catch (java.sql.SQLException _sqlEx) {
                                    throw new RuntimeException(_sqlEx);
                                }
                            }
                        }));
    }

    @Override
    public void loadPlayer(final Player player) {
        final UUID var2 = player.getUniqueId();
        this.hasPlayerNameRow(var2);
        MySQL var10000 = this.plugin.mySQL;
        SQLDatabaseQuerierKt.withConnection(
                var10000,
                (Function1)
                        (new Function1<Connection, Integer>() {

                            public final Integer invoke(Connection var1x) {
                                try {
                                    java.sql.PreparedStatement var2x =
                                            var1x.prepareStatement(
                                                    "UPDATE stats SET username = ? WHERE uuid = ?");
                                    Player var3 = player;
                                    UUID var4 = var2;
                                    Throwable var5 = null;
                                    try {
                                        PreparedStatement var6 = (PreparedStatement) var2x;
                                        var6.setString(1, var3.getName());
                                        var6.setString(2, var4.toString());
                                        return var6.executeUpdate();
                                    } catch (Throwable var10) {
                                        var5 = var10;
                                        throw var10;
                                    } finally {
                                        AutoCloseableKt.closeFinally(var2x, var5);
                                    }
                                } catch (java.sql.SQLException _sqlEx) {
                                    throw new RuntimeException(_sqlEx);
                                }
                            }
                        }));
    }

    @Override
    public int countLosses(UUID uuid, BattleKit var2) {
        return this.saveStat(uuid, var2, false);
    }

    @Override
    public int countWins(UUID uuid, BattleKit var2) {
        return this.saveStat(uuid, var2, true);
    }

    @Override
    public int countWinStreak(final UUID uuid, final BattleKit var2) {
        final IntRef var3 = new IntRef();
        long var4 = System.currentTimeMillis();
        try {
            SPDebugger.debug(
                    "Starting countWinStreak for "
                            + uuid
                            + " with kit="
                            + (var2 != null ? var2.getName() : null));
            MySQL var21 = this.plugin.mySQL;
            SQLDatabaseQuerierKt.withConnection(
                    var21,
                    (Function1)
                            (new Function1<Connection, Unit>() {

                                public final Unit invoke(Connection var1x) {
                                    try {
                                        java.sql.PreparedStatement var2x =
                                                var1x.prepareStatement(
                                                        StringsKt.trimIndent(
                                                                "\n                SELECT is_winner FROM fight_players fp\n                JOIN fights f ON f.started = fp.fight\n                WHERE uuid = ? \n                "
                                                                        + (var2 != null
                                                                                ? "AND kit = ?"
                                                                                : "")
                                                                        + "\n                ORDER BY f.started DESC LIMIT 200\n            "));
                                        UUID var3x = uuid;
                                        BattleKit var4x = var2;
                                        IntRef var5 = var3;
                                        Throwable var6x = null;
                                        try {
                                            PreparedStatement var7 = (PreparedStatement) var2x;
                                            var7.setString(1, var3x.toString());
                                            if (var4x != null) {
                                                var7.setString(2, var4x.getName());
                                            }
                                            java.sql.ResultSet var11 = var7.executeQuery();
                                            Throwable var9 = null;
                                            try {
                                                ResultSet var27 = (ResultSet) var11;
                                                while (var27.next()
                                                        && var27.getBoolean("is_winner")) {
                                                    int var13 = var5.element++;
                                                }
                                                Unit var28 = Unit.INSTANCE;
                                            } catch (Throwable var22) {
                                                var9 = var22;
                                                throw var22;
                                            } finally {
                                                AutoCloseableKt.closeFinally(var11, var9);
                                            }
                                            Unit var26 = Unit.INSTANCE;
                                        } catch (Throwable var24) {
                                            var6x = var24;
                                            throw var24;
                                        } finally {
                                            AutoCloseableKt.closeFinally(var2x, var6x);
                                        }
                                        return kotlin.Unit.INSTANCE;
                                    } catch (java.sql.SQLException _sqlEx) {
                                        throw new RuntimeException(_sqlEx);
                                    }
                                }
                            }));
        } finally {
            SPDebugger.Companion var7 = SPDebugger.Companion;
            SPDebugger.debug("countWinStreak took " + (System.currentTimeMillis() - var4) + "ms");
            if (System.currentTimeMillis() - var4 > 2000L) {
                Bukkit.getLogger()
                        .warning(
                                "[StrikePractice] Counting win streak took "
                                        + (System.currentTimeMillis() - var4)
                                        + " ms. Your database may be slow.");
            }
        }
        return var3.element;
    }

    private final int saveStat(final UUID var1, final BattleKit var2, final boolean var3) {
        long var4 = System.currentTimeMillis();
        try {
            SPDebugger.debug(
                    "counting fights for "
                            + var1
                            + " kit="
                            + (var2 != null ? var2.getName() : null)
                            + " wins="
                            + var3);
            MySQL var21 = this.plugin.mySQL;
            return SQLDatabaseQuerierKt.<Number>withConnection(
                            var21,
                            (Function1<? super Connection, ? extends Number>)
                                    (new Function1<Connection, Integer>() {

                                        public final Integer invoke(Connection var1x) {
                                            try {
                                                int var10000;
                                                if (var2 != null) {
                                                    java.sql.PreparedStatement var2x =
                                                            var1x.prepareStatement(
                                                                    "SELECT COUNT(*) FROM fight_players fp JOIN fights f ON f.started=fp.fight WHERE kit=? AND is_winner=? AND uuid=? ");
                                                    BattleKit var3x = var2;
                                                    boolean var4x = var3;
                                                    UUID var5 = var1;
                                                    Throwable var6x = null;
                                                    int var59;
                                                    try {
                                                        PreparedStatement var7 =
                                                                (PreparedStatement) var2x;
                                                        var7.setString(1, var3x.getName());
                                                        var7.setBoolean(2, var4x);
                                                        var7.setString(3, var5.toString());
                                                        java.sql.ResultSet var9 =
                                                                var7.executeQuery();
                                                        Throwable var10 = null;
                                                        int var65;
                                                        try {
                                                            ResultSet var11 = (ResultSet) var9;
                                                            var65 =
                                                                    var11.next()
                                                                            ? var11.getInt(1)
                                                                            : 0;
                                                        } catch (Throwable var45) {
                                                            var10 = var45;
                                                            throw var45;
                                                        } finally {
                                                            AutoCloseableKt.closeFinally(
                                                                    var9, var10);
                                                        }
                                                        var59 = var65;
                                                    } catch (Throwable var47) {
                                                        var6x = var47;
                                                        throw var47;
                                                    } finally {
                                                        AutoCloseableKt.closeFinally(var2x, var6x);
                                                    }
                                                    var10000 = var59;
                                                } else {
                                                    java.sql.PreparedStatement var53 =
                                                            var1x.prepareStatement(
                                                                    "SELECT COUNT(*) FROM fight_players WHERE is_winner=? AND uuid=?");
                                                    boolean var54 = var3;
                                                    UUID var55 = var1;
                                                    Throwable var56 = null;
                                                    int var58;
                                                    try {
                                                        PreparedStatement var57 =
                                                                (PreparedStatement) var53;
                                                        var57.setBoolean(1, var54);
                                                        var57.setString(2, var55.toString());
                                                        java.sql.ResultSet var61 =
                                                                var57.executeQuery();
                                                        Throwable var62 = null;
                                                        int var64;
                                                        try {
                                                            ResultSet var63 = (ResultSet) var61;
                                                            var64 =
                                                                    var63.next()
                                                                            ? var63.getInt(1)
                                                                            : 0;
                                                        } catch (Throwable var49) {
                                                            var62 = var49;
                                                            throw var49;
                                                        } finally {
                                                            AutoCloseableKt.closeFinally(
                                                                    var61, var62);
                                                        }
                                                        var58 = var64;
                                                    } catch (Throwable var51) {
                                                        var56 = var51;
                                                        throw var51;
                                                    } finally {
                                                        AutoCloseableKt.closeFinally(var53, var56);
                                                    }
                                                    var10000 = var58;
                                                }
                                                return var10000;
                                            } catch (java.sql.SQLException _sqlEx) {
                                                throw new RuntimeException(_sqlEx);
                                            }
                                        }
                                    }))
                    .intValue();
        } finally {
            SPDebugger.Companion var7 = SPDebugger.Companion;
            SPDebugger.debug("counting fights took " + (System.currentTimeMillis() - var4) + "ms");
            if (System.currentTimeMillis() - var4 > 2000L) {
                Bukkit.getLogger()
                        .warning(
                                "[StrikePractice] Counting some stats based on fights took "
                                        + (System.currentTimeMillis() - var4)
                                        + " ms. Your database may be slow.");
            }
        }
    }

    private final boolean hasPlayerRow(final UUID var1) {
        boolean var2;
        try {
            MySQL var10000 = this.plugin.mySQL;
            var2 =
                    SQLDatabaseQuerierKt.<Boolean>withConnection(
                            var10000,
                            (Function1<? super Connection, ? extends Boolean>)
                                    (new Function1<Connection, Boolean>() {

                                        public final Boolean invoke(Connection var1x) {
                                            try {
                                                java.sql.PreparedStatement var2x =
                                                        var1x.prepareStatement(
                                                                "SELECT * FROM stats WHERE uuid=?");
                                                UUID var3 = var1;
                                                Throwable var4 = null;
                                                try {
                                                    PreparedStatement var5 =
                                                            (PreparedStatement) var2x;
                                                    var5.setString(1, var3.toString());
                                                    java.sql.ResultSet var7 = var5.executeQuery();
                                                    Throwable var8 = null;
                                                    boolean var23;
                                                    try {
                                                        ResultSet var9 = (ResultSet) var7;
                                                        var23 = var9.next();
                                                    } catch (Throwable var19) {
                                                        var8 = var19;
                                                        throw var19;
                                                    } finally {
                                                        AutoCloseableKt.closeFinally(var7, var8);
                                                    }
                                                    return var23;
                                                } catch (Throwable var21) {
                                                    var4 = var21;
                                                    throw var21;
                                                } finally {
                                                    AutoCloseableKt.closeFinally(var2x, var4);
                                                }
                                            } catch (java.sql.SQLException _sqlEx) {
                                                throw new RuntimeException(_sqlEx);
                                            }
                                        }
                                    }));
        } catch (Exception var4) {
            var4.printStackTrace();
            var2 = false;
        }
        return var2;
    }

    private final boolean hasPlayerNameRow(final UUID var1) {
        if (!this.hasPlayerRow(var1)) {
            final String var2 =
                    Bukkit.getPlayer(var1) != null
                            ? Bukkit.getPlayer(var1).getName()
                            : Bukkit.getOfflinePlayer(var1).getName();
            MySQL var10000 = this.plugin.mySQL;
            SQLDatabaseQuerierKt.withConnection(
                    var10000,
                    (Function1)
                            (new Function1<Connection, Integer>() {

                                public final Integer invoke(Connection var1x) {
                                    try {
                                        java.sql.PreparedStatement var2x =
                                                var1x.prepareStatement(
                                                        StringsKt.trimIndent(
                                                                "\n                INSERT INTO stats \n                (uuid, username, kills, deaths, lms, brackets, \n                party_vs_party_wins, "
                                                                        + SQLDatabaseQuerier.this
                                                                                .eloColumnsSql
                                                                        + ")\n                VALUES (?, ?, '0', '0', '0', '0', '0', "
                                                                        + SQLDatabaseQuerier.this
                                                                                .defaultEloValuesSql
                                                                        + ")\n                "));
                                        UUID var3 = var1;
                                        String var4 = var2;
                                        Throwable var5 = null;
                                        try {
                                            PreparedStatement var6 = (PreparedStatement) var2x;
                                            var6.setString(1, var3.toString());
                                            String var10002 = var4;
                                            if (var4 == null) {
                                                var10002 = "unknown";
                                            }
                                            var6.setString(2, var10002);
                                            return var6.executeUpdate();
                                        } catch (Throwable var10) {
                                            var5 = var10;
                                            throw var10;
                                        } finally {
                                            AutoCloseableKt.closeFinally(var2x, var5);
                                        }
                                    } catch (java.sql.SQLException _sqlEx) {
                                        throw new RuntimeException(_sqlEx);
                                    }
                                }
                            }));
            return true;
        } else {
            return false;
        }
    }
}
