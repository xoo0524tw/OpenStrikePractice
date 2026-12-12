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
import ga.strikepractice.utils.CheckedFailure;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import kotlin.Unit;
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
    private transient List<SavedPlayer> losers;
    private transient List<SavedPlayer> winners;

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

    private void loadPlayers(Connection connection) throws java.sql.SQLException {
        // The fight JSON omits both teams. The writer keys the separate rows by start time.
        winners = new ArrayList<>();
        losers = new ArrayList<>();
        String query = "SELECT is_winner, player_data FROM fight_players WHERE fight = ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, Long.toString(started));
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    SavedPlayer player = SavedPlayer.fromJson(rows.getString("player_data"));
                    if (player.getFightInventory() != null) {
                        player.getFightInventory().setStatistics(player.getFightStatistics());
                    }
                    List<SavedPlayer> team = rows.getBoolean("is_winner") ? winners : losers;
                    team.add(player);
                }
            }
        }
    }

    public final List<FightInventory> getLosersInventories() {
        ArrayList<FightInventory> loserInventories = new ArrayList<>(this.losers.size());
        for (SavedPlayer savedPlayer : this.losers) {
            loserInventories.add(savedPlayer.getFightInventory());
        }
        return loserInventories;
    }

    public final List<FightInventory> getWinnersInventories() {
        ArrayList<FightInventory> winnerInventories = new ArrayList<>(this.winners.size());
        for (SavedPlayer savedPlayer : this.winners) {
            winnerInventories.add(savedPlayer.getFightInventory());
        }
        return winnerInventories;
    }

    public final void saveToDatabase() {
        Scheduler.runAsync(() -> SavedFight.persistFight(this));
    }

    private static final void insertPlayer(
            StrikePractice plugin, long fightId, SavedPlayer savedPlayer, boolean winner) {
        DatabaseManager databaseManager = plugin.getDatabaseManager();
        Object[] playerParameters = new Object[] {
            savedPlayer.getUuid(), savedPlayer.getName(), fightId, winner, savedPlayer.toJson()
        };
        databaseManager.executeQuery(
                "INSERT INTO fight_players(uuid, username, fight, is_winner, player_data)VALUES(?, ?, ?, ?, ?)",
                playerParameters);
        Unit instance = Unit.INSTANCE;
        SPDebugger.debug("Saving player " + savedPlayer.getName());
    }

    private static final void persistFight(SavedFight savedFight) {
        SPDebugger.Companion companion = SPDebugger.Companion;
        SPDebugger.debug("Saving fight to database: " + savedFight);
        companion = SPDebugger.Companion;
        if (companion.getDEBUG()) {
            Logger logger = Bukkit.getLogger();
            StringBuilder builder = new StringBuilder().append("[SP DEBUG] ");
            StringBuilder logBuilder = new StringBuilder().append("winners: ");
            List<SavedPlayer> winnersList = savedFight.winners;
            List<String> winners = new ArrayList<>(winnersList.size());
            for (SavedPlayer player : winnersList) {
                winners.add(player.toJson());
            }
            StringBuilder details = logBuilder.append(winners).append(", losers: ");
            List<SavedPlayer> losersList = savedFight.losers;
            List<String> losers = new ArrayList<>(losersList.size());
            for (SavedPlayer player : losersList) {
                losers.add(player.toJson());
            }
            String message = details.append(losers).toString();
            logger.info(builder.append(message).toString());
        }
        StrikePractice plugin = StrikePractice.getInstance();
        long startedAt = savedFight.started;
        DatabaseManager databaseManager = plugin.getDatabaseManager();
        Object[] fightParameters = new Object[] {
            savedFight.replayUUID, savedFight.kit.getName(), savedFight.arena != null ? savedFight.arena.getName() : null,
                    savedFight.started, savedFight.ended, SavedFight.FightOutcome.Companion.resolve(savedFight), savedFight.toJson()
        };
        databaseManager.executeQuery(
                "INSERT INTO fights(replay_id, kit, arena, started, ended, mode, fight_data)VALUES(?, ?, ?, ?, ?, ?, ?)",
                fightParameters);
        for (SavedPlayer savedPlayer : savedFight.winners) {
            insertPlayer(plugin, startedAt, savedPlayer, true);
        }
        for (SavedPlayer savedPlayer : savedFight.losers) {
            insertPlayer(plugin, startedAt, savedPlayer, false);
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
                            Throwable primaryFailure = null;
                            try {
                                statement.setString(1, uuid.toString());
                                java.sql.ResultSet resultSet = statement.executeQuery();
                                Throwable resultFailure = null;
                                SavedFight savedFight;
                                try {
                                    SavedFight loadedFight;
                                    if (resultSet.next()) {
                                        String fightData = resultSet.getString("fight_data");
                                        loadedFight = SavedFight.Companion.fromJson(fightData);
                                    } else {
                                        SPDebugger.debug("No fight found with replay_id: " + uuid);
                                        loadedFight = null;
                                    }
                                    savedFight = loadedFight;
                                } catch (Throwable failure) {
                                    resultFailure = failure;
                                    throw failure;
                                } finally {
                                    AutoCloseableKt.closeFinally(resultSet, resultFailure);
                                }
                                if (savedFight != null) {
                                    savedFight.loadPlayers(connection);
                                }
                                return savedFight;
                            } catch (Throwable failure) {
                                primaryFailure = failure;
                                throw failure;
                            } finally {
                                AutoCloseableKt.closeFinally(statement, primaryFailure);
                            }
                        } catch (java.sql.SQLException sqlException) {
                            throw CheckedFailure.propagate(sqlException);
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
            return SavedFightKt.createGson().fromJson(json, SavedFight.class);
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
