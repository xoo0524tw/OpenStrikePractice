package ga.strikepractice.fights.savedfights;

import com.google.gson.annotations.SerializedName;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.data.DatabaseManager;
import ga.strikepractice.data.sql.MySQL;
import ga.strikepractice.data.sql.SQLDatabaseQuerierKt;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.jdk7.AutoCloseableKt;
import kotlin.jvm.functions.Function1;

import org.bukkit.Bukkit;

import java.io.Serializable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

@APIClass
public final class SavedFight implements Serializable {

    public static final SavedFight.Companion Companion = new SavedFight.Companion();

    @SerializedName("replayUUID")
    private final UUID replayUUID;

    private final transient Arena arena;

    @SerializedName("kit")
    private final BattleKit kit;

    @SerializedName("ended")
    private final long ended;

    @SerializedName("started")
    private final long started;

    private final transient Fight fight;

    private final transient List<SavedPlayer> losers;

    private final transient List<SavedPlayer> winners;

    @SerializedName("jsonVersion")
    private final int jsonVersion;

    @SerializedName("pluginVersion")
    private final String pluginVersion;

    @SerializedName("serverVersion")
    private final String serverVersion;

    public SavedFight(
            UUID var1,
            Arena var2,
            BattleKit var3,
            long var4,
            long var6,
            Fight var8,
            List<SavedPlayer> var9,
            List<SavedPlayer> var10) {
        this.replayUUID = var1;
        this.arena = var2;
        this.kit = var3;
        this.ended = var4;
        this.started = var6;
        this.fight = var8;
        this.losers = var9;
        this.winners = var10;
        this.jsonVersion = 1;
        String var10001 = StrikePractice.getInstance().getDescription().getVersion();
        this.pluginVersion = var10001;
        var10001 = Bukkit.getVersion();
        this.serverVersion = var10001;
    }

    public final UUID getReplayUUID() {
        return this.replayUUID;
    }

    public final Arena getArena() {
        return this.arena;
    }

    public final BattleKit getKit() {
        return this.kit;
    }

    public final long getEnded() {
        return this.ended;
    }

    public final long getStarted() {
        return this.started;
    }

    public final Fight getFight() {
        return this.fight;
    }

    public final List<SavedPlayer> getLosers() {
        return this.losers;
    }

    public final List<SavedPlayer> getWinners() {
        return this.winners;
    }

    public final int getJsonVersion() {
        return this.jsonVersion;
    }

    public final String getPluginVersion() {
        return this.pluginVersion;
    }

    public final String getServerVersion() {
        return this.serverVersion;
    }

    private final String toJson() {
        String var10000 = SavedFightKt.createGson().toJson(this);
        return var10000;
    }

    @Override
    public String toString() {
        return this.toJson();
    }

    public final List<FightInventory> getLosersInventories() {
        Iterable var1 = this.losers;
        Iterable var3 = var1;
        ArrayList var4 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var1, 10));
        for (Object var7 : var3) {
            SavedPlayer var8 = (SavedPlayer) var7;
            ArrayList var10 = var4;
            var10.add(var8.getFightInventory());
        }
        return var4;
    }

    public final List<FightInventory> getWinnersInventories() {
        Iterable var1 = this.winners;
        Iterable var3 = var1;
        ArrayList var4 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var1, 10));
        for (Object var7 : var3) {
            SavedPlayer var8 = (SavedPlayer) var7;
            ArrayList var10 = var4;
            var10.add(var8.getFightInventory());
        }
        return var4;
    }

    public final void saveToDatabase() {
        Scheduler.runAsync(() -> SavedFight.saveToDatabase$lambda$10(this));
    }

    private static final void saveToDatabase$lambda$10$insertPlayer(
            StrikePractice var0, long var1, SavedPlayer var3, boolean var4) {
        DatabaseManager var10000 = var0.getDatabaseManager();
        Object[] var5 = new Object[] {var3.getUuid(), var3.getName(), var1, var4, var3.toJson()};
        var10000.executeQuery(
                "INSERT INTO fight_players(uuid, username, fight, is_winner, player_data)VALUES(?, ?, ?, ?, ?)",
                var5);
        Unit var14 = Unit.INSTANCE;
        SPDebugger.debug("Saving player " + var3.getName());
    }

    private static final void saveToDatabase$lambda$10(SavedFight this$0) {
        SPDebugger.Companion var1 = SPDebugger.Companion;
        boolean var2 = false;
        SPDebugger.debug("Saving fight to database: " + this$0);
        var1 = SPDebugger.Companion;
        var2 = false;
        if (var1.getDEBUG()) {
            Logger var50 = Bukkit.getLogger();
            StringBuilder var48 = new StringBuilder().append("[SP DEBUG] ");
            Logger var47 = var50;
            StringBuilder var51 = new StringBuilder().append("winners: ");
            Iterable var4 = this$0.winners;
            StringBuilder var5 = var51;
            boolean var6 = false;
            Iterable var7 = var4;
            ArrayList var8 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var4, 10));
            boolean var9 = false;
            for (Object var11 : var7) {
                SavedPlayer var12 = (SavedPlayer) var11;
                ArrayList var13 = var8;
                var13.add(var12.toJson());
            }
            StringBuilder var52 = var5.append(var8).append(", losers: ");
            var4 = this$0.losers;
            var5 = var52;
            var6 = false;
            var7 = var4;
            var8 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var4, 10));
            var9 = false;
            for (Object var43 : var7) {
                SavedPlayer var44 = (SavedPlayer) var43;
                ArrayList var45 = var8;
                var45.add(var44.toJson());
            }
            String var49 = var5.append(var8).toString();
            var47.info(var48.append(var49).toString());
        }
        StrikePractice var19 = StrikePractice.getInstance();
        long var21 = this$0.started;
        DatabaseManager var53 = var19.getDatabaseManager();
        Object[] var24 =
                new Object[] {
                    this$0.replayUUID,
                    this$0.kit.getName(),
                    this$0.arena != null ? this$0.arena.getName() : null,
                    this$0.started,
                    this$0.ended,
                    SavedFight.FightOutcome.Companion.resolve(this$0),
                    this$0.toJson()
                };
        var53.executeQuery(
                "INSERT INTO fights(replay_id, kit, arena, started, ended, mode, fight_data)VALUES(?, ?, ?, ?, ?, ?, ?)",
                var24);
        Iterable var25 = this$0.winners;
        boolean var28 = false;
        for (Object var34 : var25) {
            SavedPlayer var37 = (SavedPlayer) var34;
            saveToDatabase$lambda$10$insertPlayer(var19, var21, var37, true);
        }
        Iterable var26 = this$0.losers;
        var28 = false;
        for (Object var35 : var26) {
            SavedPlayer var38 = (SavedPlayer) var35;
            saveToDatabase$lambda$10$insertPlayer(var19, var21, var38, false);
        }
    }

    public static final SavedFight byReplayId(UUID var0) {
        return Companion.byReplayId(var0);
    }

    public static final SavedFight fromJson(String var0) {
        return Companion.fromJson(var0);
    }

    public static final class Companion {

        private Companion() {}

        public final SavedFight byReplayId(final UUID uuid) {
            StrikePractice var2 = StrikePractice.getInstance();
            if (!var2.isMySQL) {
                Bukkit.getLogger()
                        .warning("Replay inventories are only available with MySQL database.");
                return null;
            }
            SavedFight var3;
            try {
                MySQL var10000 = var2.mySQL;
                var3 =
                        SQLDatabaseQuerierKt.withConnection(
                                var10000,
                                (Function1<? super Connection, ? extends SavedFight>)
                                        (new Function1<Connection, SavedFight>() {

                                            public final SavedFight invoke(Connection var1x) {
                                                try {
                                                    java.sql.PreparedStatement var2x =
                                                            var1x.prepareStatement(
                                                                    "SELECT fight_data FROM fights WHERE replay_id = ?");
                                                    UUID var3x = uuid;
                                                    Throwable var4 = null;
                                                    try {
                                                        PreparedStatement var5 =
                                                                (PreparedStatement) var2x;
                                                        var5.setString(1, var3x.toString());
                                                        java.sql.ResultSet var7 =
                                                                var5.executeQuery();
                                                        Throwable var8 = null;
                                                        SavedFight var29;
                                                        try {
                                                            ResultSet var9 = (ResultSet) var7;
                                                            SavedFight var10000x;
                                                            if (var9.next()) {
                                                                String var11 =
                                                                        var9.getString(
                                                                                "fight_data");
                                                                var10000x =
                                                                        SavedFight.Companion
                                                                                .fromJson(var11);
                                                            } else {
                                                                SPDebugger.debug(
                                                                        "No fight found with replay_id: "
                                                                                + var3x);
                                                                var10000x = null;
                                                            }
                                                            var29 = var10000x;
                                                        } catch (Throwable var25) {
                                                            var8 = var25;
                                                            throw var25;
                                                        } finally {
                                                            AutoCloseableKt.closeFinally(
                                                                    var7, var8);
                                                        }
                                                        return var29;
                                                    } catch (Throwable var27) {
                                                        var4 = var27;
                                                        throw var27;
                                                    } finally {
                                                        AutoCloseableKt.closeFinally(var2x, var4);
                                                    }
                                                } catch (java.sql.SQLException var28) {
                                                    throw new RuntimeException(var28);
                                                }
                                            }
                                        }));
            } catch (Exception var5) {
                Bukkit.getLogger().warning("Failed to load fight by replay id: " + uuid);
                var5.printStackTrace();
                var3 = null;
            }
            return var3;
        }

        public final SavedFight fromJson(String var1) {
            return (SavedFight) SavedFightKt.createGson().fromJson(var1, SavedFight.class);
        }
    }

    public enum FightOutcome {
        @SerializedName("DUEL")
        DUEL,
        @SerializedName("DUEL_QUEUE")
        DUEL_QUEUE,
        @SerializedName("DUEL_QUEUE_RANKED")
        DUEL_QUEUE_RANKED,
        @SerializedName("DUEL_QUEUE_PREMIUM")
        DUEL_QUEUE_PREMIUM;

        public static final SavedFight.FightOutcome.Companion Companion =
                new SavedFight.FightOutcome.Companion();

        public static final class Companion {

            private Companion() {}

            public final SavedFight.FightOutcome resolve(SavedFight sf) {
                return sf.getKit().getKitTypes().contains(BattleKitType.PREMIUM_QUEUE)
                        ? SavedFight.FightOutcome.DUEL_QUEUE_PREMIUM
                        : (sf.getKit().isElo()
                                ? SavedFight.FightOutcome.DUEL_QUEUE_RANKED
                                : (sf.getFight() instanceof Duel && ((Duel) sf.getFight()).isQueue()
                                        ? SavedFight.FightOutcome.DUEL_QUEUE
                                        : SavedFight.FightOutcome.DUEL));
            }
        }
    }
}
