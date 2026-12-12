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

    public SavedFight(UUID replayUUID, Arena arena, BattleKit kit, long ended,
            long started, Fight fight, List<SavedPlayer> losers, List<SavedPlayer> winners) {
        this.replayUUID = replayUUID;
        this.arena = arena;
        this.kit = kit;
        this.ended = ended;
        this.started = started;
        this.fight = fight;
        this.losers = losers;
        this.winners = winners;
        this.jsonVersion = 1;
        String pluginVersion = StrikePractice.getInstance().getDescription().getVersion();
        this.pluginVersion = pluginVersion;
        pluginVersion = Bukkit.getVersion();
        this.serverVersion = pluginVersion;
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
        String json = SavedFightKt.createGson().toJson(this);
        return json;
    }

    @Override
    public String toString() {
        return this.toJson();
    }

    public final List<FightInventory> getLosersInventories() {
        Iterable losers = this.losers;
        Iterable source = losers;
        ArrayList results = new ArrayList(CollectionsKt.collectionSizeOrDefault(losers, 10));
        for (Object rawSavedPlayer : source) {
            SavedPlayer savedPlayer = (SavedPlayer) rawSavedPlayer;
            ArrayList destination = results;
            destination.add(savedPlayer.getFightInventory());
        }
        return results;
    }

    public final List<FightInventory> getWinnersInventories() {
        Iterable winners = this.winners;
        Iterable source = winners;
        ArrayList results = new ArrayList(CollectionsKt.collectionSizeOrDefault(winners, 10));
        for (Object rawSavedPlayer : source) {
            SavedPlayer savedPlayer = (SavedPlayer) rawSavedPlayer;
            ArrayList destination = results;
            destination.add(savedPlayer.getFightInventory());
        }
        return results;
    }

    public final void saveToDatabase() {
        Scheduler.runAsync(() -> SavedFight.saveToDatabase$lambda$10(this));
    }

    private static final void saveToDatabase$lambda$10$insertPlayer(
            StrikePractice plugin, long fightId, SavedPlayer savedPlayer, boolean winner) {
        DatabaseManager databaseManager = plugin.getDatabaseManager();
        Object[] arguments = new Object[] {
            savedPlayer.getUuid(), savedPlayer.getName(), fightId, winner, savedPlayer.toJson()
        };
        databaseManager.executeQuery(
                "INSERT INTO fight_players(uuid, username, fight, is_winner, player_data)VALUES(?, ?, ?, ?, ?)",
                arguments);
        Unit instance = Unit.INSTANCE;
        SPDebugger.debug("Saving player " + savedPlayer.getName());
    }

    private static final void saveToDatabase$lambda$10(SavedFight this$0) {
        SPDebugger.Companion companion = SPDebugger.Companion;
        boolean loopFlag = false;
        SPDebugger.debug("Saving fight to database: " + this$0);
        companion = SPDebugger.Companion;
        loopFlag = false;
        if (companion.getDEBUG()) {
            Logger logger = Bukkit.getLogger();
            StringBuilder builder = new StringBuilder().append("[SP DEBUG] ");
            Logger serverLogger = logger;
            StringBuilder logBuilder = new StringBuilder().append("winners: ");
            Iterable source = this$0.winners;
            StringBuilder messageBuilder = logBuilder;
            boolean playerFlag = false;
            Iterable playerSource = source;
            ArrayList results = new ArrayList(CollectionsKt.collectionSizeOrDefault(source, 10));
            boolean inventoryFlag = false;
            for (Object rawSavedPlayer : playerSource) {
                SavedPlayer savedPlayer = (SavedPlayer) rawSavedPlayer;
                ArrayList destination = results;
                destination.add(savedPlayer.toJson());
            }
            StringBuilder detailsBuilder = messageBuilder.append(results).append(", losers: ");
            source = this$0.losers;
            messageBuilder = detailsBuilder;
            playerFlag = false;
            playerSource = source;
            results = new ArrayList(CollectionsKt.collectionSizeOrDefault(source, 10));
            inventoryFlag = false;
            for (Object rawSavedPlayer : playerSource) {
                SavedPlayer savedPlayer = (SavedPlayer) rawSavedPlayer;
                ArrayList destination = results;
                destination.add(savedPlayer.toJson());
            }
            String message = messageBuilder.append(results).toString();
            serverLogger.info(builder.append(message).toString());
        }
        StrikePractice plugin = StrikePractice.getInstance();
        long startedAt = this$0.started;
        DatabaseManager databaseManager = plugin.getDatabaseManager();
        Object[] arguments = new Object[] {
            this$0.replayUUID, this$0.kit.getName(), this$0.arena != null ? this$0.arena.getName() : null,
                    this$0.started, this$0.ended, SavedFight.FightOutcome.Companion.resolve(this$0), this$0.toJson()
        };
        databaseManager.executeQuery(
                "INSERT INTO fights(replay_id, kit, arena, started, ended, mode, fight_data)VALUES(?, ?, ?, ?, ?, ?, ?)",
                arguments);
        Iterable source = this$0.winners;
        boolean insertFlag = false;
        for (Object rawSavedPlayer : source) {
            SavedPlayer savedPlayer = (SavedPlayer) rawSavedPlayer;
            saveToDatabase$lambda$10$insertPlayer(plugin, startedAt, savedPlayer, true);
        }
        Iterable loserSource = this$0.losers;
        insertFlag = false;
        for (Object rawSavedPlayer : loserSource) {
            SavedPlayer savedPlayer = (SavedPlayer) rawSavedPlayer;
            saveToDatabase$lambda$10$insertPlayer(plugin, startedAt, savedPlayer, false);
        }
    }

    public static final SavedFight byReplayId(UUID replayId) {
        return Companion.byReplayId(replayId);
    }

    public static final SavedFight fromJson(String json) {
        return Companion.fromJson(json);
    }

    public static final class Companion {
        private Companion() {}

        public final SavedFight byReplayId(final UUID uuid) {
            StrikePractice plugin = StrikePractice.getInstance();
            if (!plugin.isMySQL) {
                Bukkit.getLogger().warning("Replay inventories are only available with MySQL database.");
                return null;
            }
            SavedFight savedFight;
            try {
                MySQL mySQL = plugin.mySQL;
                savedFight = SQLDatabaseQuerierKt.withConnection(mySQL,
                        (Function1<? super Connection, ? extends SavedFight>)
                        (new Function1<Connection, SavedFight>() {
                    public final SavedFight invoke(Connection connection) {
                        try {
                            java.sql.PreparedStatement statement = connection.prepareStatement(
                                    "SELECT fight_data FROM fights WHERE replay_id = ?");
                            UUID playerId = uuid;
                            Throwable primaryFailure = null;
                            try {
                                PreparedStatement activeStatement = (PreparedStatement) statement;
                                activeStatement.setString(1, playerId.toString());
                                java.sql.ResultSet resultSet = activeStatement.executeQuery();
                                Throwable resultFailure = null;
                                SavedFight savedFight;
                                try {
                                    ResultSet rows = (ResultSet) resultSet;
                                    SavedFight loadedFight;
                                    if (rows.next()) {
                                        String fightData = rows.getString("fight_data");
                                        loadedFight = SavedFight.Companion.fromJson(fightData);
                                    } else {
                                        SPDebugger.debug("No fight found with replay_id: " + playerId);
                                        loadedFight = null;
                                    }
                                    savedFight = loadedFight;
                                } catch (Throwable failure) {
                                    resultFailure = failure;
                                    throw failure;
                                } finally {
                                    AutoCloseableKt.closeFinally(resultSet, resultFailure);
                                }
                                return savedFight;
                            } catch (Throwable failure) {
                                primaryFailure = failure;
                                throw failure;
                            } finally {
                                AutoCloseableKt.closeFinally(statement, primaryFailure);
                            }
                        } catch (java.sql.SQLException sqlException) {
                            throw new RuntimeException(sqlException);
                        }
                    }
                }));
            } catch (Exception failure) {
                Bukkit.getLogger().warning("Failed to load fight by replay id: " + uuid);
                failure.printStackTrace();
                savedFight = null;
            }
            return savedFight;
        }

        public final SavedFight fromJson(String json) {
            return (SavedFight) SavedFightKt.createGson().fromJson(json, SavedFight.class);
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

        public static final SavedFight.FightOutcome.Companion Companion = new SavedFight.FightOutcome.Companion();

        public static final class Companion {
            private Companion() {}

            public final SavedFight.FightOutcome resolve(SavedFight sf) {
                return sf.getKit().getKitTypes().contains(BattleKitType.PREMIUM_QUEUE)
                        ? SavedFight.FightOutcome.DUEL_QUEUE_PREMIUM
                        : (sf.getKit().isElo() ? SavedFight.FightOutcome.DUEL_QUEUE_RANKED
                        : (sf.getFight() instanceof Duel && ((Duel) sf.getFight()).isQueue()
                        ? SavedFight.FightOutcome.DUEL_QUEUE : SavedFight.FightOutcome.DUEL));
            }
        }
    }
}
