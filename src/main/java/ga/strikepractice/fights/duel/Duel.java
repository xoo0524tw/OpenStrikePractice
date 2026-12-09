package ga.strikepractice.fights.duel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.events.DuelStartEvent;
import ga.strikepractice.events.RoundEndEvent;
import ga.strikepractice.events.RoundStartEvent;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.EloChange;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.FightStatistics;
import ga.strikepractice.fights.WrappedPlayer;
import ga.strikepractice.fights.elo.EloCalculator;
import ga.strikepractice.fights.elo.EloChanges;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.fights.savedfights.LegacySavedFight;
import ga.strikepractice.hostedevents.brackets.Brackets;
import ga.strikepractice.hostedevents.brackets.BracketsCommand;
import ga.strikepractice.matchrecorder.recorder.Recordable;
import ga.strikepractice.matchrecorder.recorder.fightrecorder.FightRecorder;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.spectator.SpectatorHandler;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.stats.Stats;
import ga.strikepractice.utils.ClickableMessage;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SoundManager;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@APIClass
public class Duel extends AbstractFight implements BestOfFight, Recordable {

    public static final Map<UUID, List<EloChange>> eloFights = new ConcurrentHashMap<>();

    private final StrikePractice plugin;

    private final WrappedPlayer firstPlayer;

    private final WrappedPlayer secondPlayer;

    private boolean breaktime;

    private boolean cancelled;

    private boolean doNotTeleport;

    private boolean queue;

    private boolean ended;

    private boolean premiumQueue;

    public int winnerEloChange;

    public int loserEloChange;

    private int winnerOldElo;

    private int loserOldElo;

    private FightRecorder recorder;

    private BestOf bestOf;

    public Duel(StrikePractice var1, Player var2, Player var3, BattleKit var4) {
        Objects.requireNonNull(var2, "First player cannot be null");
        Objects.requireNonNull(var3, "Second player cannot be null");
        this.plugin = var1;
        this.firstPlayer = new WrappedPlayer(var2);
        this.secondPlayer = new WrappedPlayer(var3);
        super.kit = var4;
        this.handleStart();
    }

    public Duel(StrikePractice var1, Player var2, Player var3) {
        Objects.requireNonNull(var2, "First player cannot be null");
        Objects.requireNonNull(var3, "Second player cannot be null");
        this.plugin = var1;
        this.firstPlayer = new WrappedPlayer(var2);
        this.secondPlayer = new WrappedPlayer(var3);
    }

    @Deprecated
    public Duel(StrikePractice var1, String var2, String var3, BattleKit var4) {
        this(var1, PlayerUtil.getPlayer(var2), PlayerUtil.getPlayer(var3), var4);
    }

    @Deprecated
    public Duel(StrikePractice var1, String var2, String var3) {
        this(var1, PlayerUtil.getPlayer(var2), PlayerUtil.getPlayer(var3));
    }

    public void handleStart() {
        DuelStartEvent var1 =
                new DuelStartEvent(
                        this,
                        this.firstPlayer.getPlayer(),
                        this.secondPlayer.getPlayer(),
                        this.kit);
        Bukkit.getPluginManager().callEvent(var1);
        this.cancelled = var1.isCancelled();
        super.kit = var1.getKit();
        if (this.kit != null && this.bestOf == null) {
            this.bestOf = new BestOf(this.kit.getBestOf());
        }
    }

    @Override
    public void start() {
        if (!this.cancelled) {
            Player var1 = this.firstPlayer.getPlayer();
            Player var2 = this.secondPlayer.getPlayer();
            super.start();
            this.setStartedAfterCountdown();
            this.plugin.getFileManager().addFight(this.kit);
            Fight var3 = AbstractFight.getCurrentFight(var1);
            boolean var4 = false;
            if (var3 != null) {
                Bukkit.getLogger()
                        .warning(
                                var1.getName()
                                        + " was kicked because they were in 2 different fights.");
                var4 = true;
            }
            Fight var5 = AbstractFight.getCurrentFight(var2);
            if (var5 != null) {
                Bukkit.getLogger()
                        .warning(
                                var2.getName()
                                        + " was kicked because they were in 2 different fights.");
                var4 = true;
            }
            if (this.arena.isUsing()) {
                Bukkit.getLogger()
                        .warning(
                                "Both players were kicked because somehow the arena was already in use.");
                var4 = true;
            }
            if (var4) {
                String var10 =
                        "Fight ended ("
                                + this.secondPlayer.getName()
                                + " and "
                                + this.firstPlayer.getName()
                                + ") because player was already in another fight.";
                var1.sendMessage(var10);
                var2.sendMessage(var10);
                Bukkit.broadcast(var10, Permission.STAFF.getNode());
                var1.kickPlayer("Something went wrong... Please relog");
                var2.kickPlayer("Something went wrong... Please relog");
                Bukkit.getLogger().warning("Some debug: ");
                Bukkit.getLogger().warning("New fight " + this);
                Bukkit.getLogger().warning("f1: " + var3 + ", f2: " + var5);
                throw new IllegalStateException(var10);
            }
            QueueManager.leaveQueue(var1, true);
            QueueManager.leaveQueue(var2, true);
            DefaultPlayerStats var6 = DefaultPlayerStats.getStats(var1.getUniqueId(), true, true);
            DefaultPlayerStats var7 = DefaultPlayerStats.getStats(var2.getUniqueId(), true, true);
            if (this.premiumQueue) {
                var6.setPremiumMatches(var6.getPremiumMatches() - 1);
                var7.setPremiumMatches(var7.getPremiumMatches() - 1);
            } else if (this.queue) {
                if (this.kit.isElo()) {
                    if (this.plugin.getConfiguration().getBoolean("limit-rankeds")) {
                        var6.removeRanked();
                        var7.removeRanked();
                    }
                } else if (this.plugin.getConfiguration().getBoolean("limit-unrankeds")) {
                    var6.removeUnranked();
                    var7.removeUnranked();
                }
            }
            this.startRound(var1, var2, false);
            if (this.kit.isElo()) {
                int var8 = var6.getElo(this.kit);
                int var9 = var7.getElo(this.kit);
                this.plugin.sendMessage(
                        var1,
                        "fight-start-message.elo",
                        MapUtil.mapOf(
                                "<your_elo>",
                                var8,
                                "<opponent_elo>",
                                var9,
                                "<you>",
                                var1.getName(),
                                "<opponent>",
                                var2.getName()));
                this.plugin.sendMessage(
                        var2,
                        "fight-start-message.elo",
                        MapUtil.mapOf(
                                "<your_elo>",
                                var9,
                                "<opponent_elo>",
                                var8,
                                "<you>",
                                var2.getName(),
                                "<opponent>",
                                var1.getName()));
            } else {
                this.plugin.sendMessage(
                        var1,
                        "fight-start-message.duel",
                        MapUtil.mapOf("<opponent>", var2.getName()));
                this.plugin.sendMessage(
                        var2,
                        "fight-start-message.duel",
                        MapUtil.mapOf("<opponent>", var1.getName()));
            }
            this.kit.sendFightInfo(var1);
            this.kit.sendFightInfo(var2);
            if (this.kit.isElo()
                    && this.plugin.getConfiguration().getBoolean("record-elo-fights")) {
                this.recorder =
                        new FightRecorder(
                                this, Arrays.asList(var1.getUniqueId(), var2.getUniqueId()));
                this.recorder.startRecording();
            }
            if (this.recorder == null
                    && this.plugin.getConfiguration().getBoolean("record-all-fights")) {
                this.recorder =
                        new FightRecorder(
                                this, Arrays.asList(var1.getUniqueId(), var2.getUniqueId()));
                this.recorder.startRecording();
            }
        }
    }

    @Override
    public boolean allowSpectating() {
        return !this.plugin.getConfiguration().getBoolean("no-duel-spectating");
    }

    @Override
    public void setArena(Arena var1) {
        this.arena = var1;
    }

    @Override
    public void setKit(BattleKit var1) {
        this.kit = var1;
    }

    @Override
    public boolean hasEnded() {
        return this.ended;
    }

    @Override
    public boolean canStart() {
        if (super.arena == null) {
            this.arena =
                    this.plugin
                            .getArenasManager()
                            .getRandomArenaForKit(this.firstPlayer.getPlayer(), this.kit);
        }
        return this.firstPlayer.isOnline()
                && this.secondPlayer.isOnline()
                && this.arena != null
                && !this.arena.needsRollback()
                && !this.arena.isUsing()
                && this.arena.getLoc1() != null
                && this.arena.getLoc2() != null
                && this.arena.getLoc1().getWorld() != null;
    }

    @Override
    public void handleDeath(Player var1) {
        SPDebugger.debug(var1.getName() + " handling death in " + this);
        if (!this.ended && (!this.breaktime || this.bestOf == null)) {
            WrappedPlayer var2 =
                    var1.getUniqueId().equals(this.firstPlayer.getUuid())
                            ? this.secondPlayer
                            : this.firstPlayer;
            if (!var2.isOnline()) {
                AbstractFight.setCurrentFight(var1, null);
                this.plugin.clear(var1, true, true);
                this.arena.setUsing(false, null);
                var1.sendMessage(ChatColor.RED + "An error occurred: opponent was not found");
                Bukkit.getLogger()
                        .warning(
                                var2.getName()
                                        + " player was not found. "
                                        + var1.getName()
                                        + " was teleported from fight alone: "
                                        + this);
            } else {
                Player var3 = var2.getPlayer();
                if (this.bestOf != null) {
                    boolean var4;
                    if (this.bestOf.getRounds() > 1) {
                        boolean var5 = this.bestOf.endsNow(var1.getUniqueId());
                        Bukkit.getPluginManager()
                                .callEvent(
                                        new RoundEndEvent(
                                                this,
                                                var5,
                                                Collections.singletonList(var3),
                                                Collections.singletonList(var1)));
                        var4 = this.bestOf.handleWin(var3.getUniqueId());
                        if (!var4) {
                            this.sendRoundEndTitles(var3, var1);
                            this.breaktime = true;
                            this.arena.rollbackArena(this);
                            int var6 = BestOf.getTicksBeforeNextRound();
                            if (var6 > 3) {
                                this.plugin.getSpectatorHandler().addSpectator(var1, this);
                            }
                            SPDebugger.debug("bestof duel arena resetting (if set so)...");
                            (new BukkitRunnable() {

                                        public void run() {
                                            if (!Duel.this.ended
                                                    && Duel.this.firstPlayer.isOnline()
                                                    && Duel.this.secondPlayer.isOnline()) {
                                                SPDebugger.debug(
                                                        "duel next round starting in " + this);
                                                Duel.this.startRound(
                                                        Duel.this.firstPlayer.getPlayer(),
                                                        Duel.this.secondPlayer.getPlayer(),
                                                        true);
                                                Duel.this.breaktime = false;
                                            } else {
                                                SPDebugger.debug(
                                                        "could not start next round in "
                                                                + this
                                                                + " (ended="
                                                                + Duel.this.ended
                                                                + ")");
                                            }
                                        }
                                    })
                                    .runTaskLater(this.plugin, var6);
                            return;
                        }
                    } else {
                        var4 = this.bestOf.handleWin(var3.getUniqueId());
                    }
                    if (!var4) {
                        return;
                    }
                }
                SPDebugger.debug("Ending fight " + this);
                this.ended = true;
                super.ended = System.currentTimeMillis();
                Bukkit.getPluginManager().callEvent(new DuelEndEvent(this, var3, var1));
                FightInventory var9 = new FightInventory(var1, this.plugin);
                FightInventory var10 = new FightInventory(var3, this.plugin);
                var9.setNextInventory(var10);
                var10.setNextInventory(var9);
                this.plugin.clear(
                        var1,
                        !this.allowSpectating()
                                || this.kit.isBedwars()
                                || this.kit.isBridges()
                                || this.kit.isParkour(),
                        true);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(var1);
                    this.plugin.getTagManager().removeFromTeams(var3);
                }
                UUID var11 = var1.getUniqueId();
                UUID var7 = var3.getUniqueId();
                SpectatorHandler var8 = this.plugin.getSpectatorHandler();
                if (!this.doNotTeleport) {
                    Scheduler.runLater(
                            () -> {
                                this.arena.setUsing(false, null);
                                AbstractFight.setCurrentFight(var3, null);
                                this.plugin.clear(var3, true, true);
                                if (var8.getSpectatedFight(var1) == this) {
                                    var8.removeSpectator(var1, true);
                                }
                            },
                            20L
                                            * this.plugin
                                                    .getConfiguration()
                                                    .getInt("wait-before-teleport")
                                                    .intValue()
                                    + 1L);
                } else {
                    if (var8.isSpectator(var1)) {
                        var8.removeSpectator(var1, false);
                    }
                    AbstractFight.setCurrentFight(var1, null);
                    AbstractFight.setCurrentFight(var3, null);
                    this.plugin.clear(var3, false, true);
                    this.arena.setUsing(false, null);
                }
                SoundManager.playSound(var3, "fight-win");
                SoundManager.playSound(var1, "fight-loss");
                Scheduler.execute(
                        this.plugin.getConfiguration().getBoolean("async-match-end"),
                        () -> {
                            Map var7x =
                                    MapUtil.mapOf(
                                            "<winner>",
                                            var3.getName(),
                                            "<loser>",
                                            var1.getName(),
                                            "<health>",
                                            Math.round(var10.getHealth()) + "");
                            this.plugin.sendMessage(var3, "you-won", var7x);
                            this.plugin.sendTitle(var3, "you-won-title", "you-won-subtitle", var7x);
                            this.plugin.sendMessage(var1, "did-not-win", var7x);
                            this.plugin.sendTitle(
                                    var1, "did-not-win-title", "did-not-win-subtitle", var7x);
                            if (this.kit.isElo()) {
                                var1.setMetadata(
                                        "StrikePracticeEloFightsCooldown",
                                        new FixedMetadataValue(
                                                this.plugin, System.currentTimeMillis()));
                                var3.setMetadata(
                                        "StrikePracticeEloFightsCooldown",
                                        new FixedMetadataValue(
                                                this.plugin, System.currentTimeMillis()));
                                int var8x = DefaultPlayerStats.getStats(var7).getElo(this.kit);
                                int var9x = DefaultPlayerStats.getStats(var11).getElo(this.kit);
                                this.doElo(var3, var8x, var1, var9x);
                            }
                            FightInventory.duelMessage(this, var3, var1, var10, var9);
                            if (!this.doNotTeleport) {
                                AbstractFight.setCurrentFight(var1, null);
                            }
                            if (this.isQueue()) {
                                var1.setMetadata(
                                        "StrikePracticeQueueFightsCooldown",
                                        new FixedMetadataValue(
                                                this.plugin, System.currentTimeMillis()));
                                var3.setMetadata(
                                        "StrikePracticeQueueFightsCooldown",
                                        new FixedMetadataValue(
                                                this.plugin, System.currentTimeMillis()));
                            }
                            boolean var12 =
                                    this.plugin
                                            .getConfiguration()
                                            .getBoolean("match-link-after-fight");
                            if (var12) {
                                String var13 =
                                        CommonUtil.translateColors(
                                                        this.plugin
                                                                .getConfiguration()
                                                                .getString("match-link"))
                                                .replace("<ended>", Long.toString(this.getEnded()))
                                                .replace(
                                                        "<started>",
                                                        Long.toString(this.getStarted()));
                                var1.sendMessage(var13);
                                var3.sendMessage(var13);
                            }
                            final boolean var10x =
                                    this.plugin.getConfiguration().getBoolean("save-all-fights")
                                            || this.kit.isElo()
                                                    && this.plugin
                                                            .getConfiguration()
                                                            .getBoolean("save-elo-fights");
                            SPDebugger.debug("fight saving enabled: " + var10x);
                            if (this.recorder != null
                                    && this.recorder.getRecordedMatch() != null
                                    && this.recorder.isRecording()) {
                                (new BukkitRunnable() {

                                            public void run() {
                                                ArrayList var1x = new ArrayList();
                                                var1x.add(var9);
                                                var1x.add(var10);
                                                UUID var2 =
                                                        Duel.this
                                                                .recorder
                                                                .stopRecording(var1x)
                                                                .getUUID();
                                                if (var10x) {
                                                    SPDebugger.debug("Saving with replays...");
                                                    LegacySavedFight var3x =
                                                            Duel.this.saveFight(
                                                                    Collections.singletonList(var7),
                                                                    Collections.singletonList(
                                                                            var11),
                                                                    Collections.singletonList(
                                                                            var10),
                                                                    Collections.singletonList(var9),
                                                                    var2);
                                                    Duel.this.saveSavedFight(var3x);
                                                }
                                                if (var2 != null
                                                        && Duel.this
                                                                .plugin
                                                                .getConfiguration()
                                                                .getBoolean("kill-cam")) {
                                                    ClickableMessage.sendMessage(
                                                            var3,
                                                            Duel.this
                                                                    .plugin
                                                                    .translateMessageLines(
                                                                            var3,
                                                                            "kill-cam",
                                                                            true,
                                                                            null)[0],
                                                            "/replay " + var2 + " killcam 20");
                                                    ClickableMessage.sendMessage(
                                                            var1,
                                                            Duel.this
                                                                    .plugin
                                                                    .translateMessageLines(
                                                                            var1,
                                                                            "kill-cam",
                                                                            true,
                                                                            null)[0],
                                                            "/replay " + var2 + " killcam 20");
                                                }
                                            }
                                        })
                                        .runTaskLaterAsynchronously(this.plugin, 40L);
                            } else if (var10x) {
                                SPDebugger.debug("Saving without replays...");
                                LegacySavedFight var11x =
                                        this.saveFight(
                                                Collections.singletonList(var7),
                                                Collections.singletonList(var11),
                                                Collections.singletonList(var10),
                                                Collections.singletonList(var9),
                                                null);
                                this.saveSavedFight(var11x);
                            }
                        });
            }
        } else {
            SPDebugger.debug(
                    var1.getName()
                            + " died but not handled because ended="
                            + this.ended
                            + ", breaktime="
                            + this.breaktime
                            + ". This may be a bug.");
        }
    }

    private void saveSavedFight(LegacySavedFight var1) {
        SPDebugger.debug(
                "Saving SavedFight "
                        + var1
                        + ", total players:"
                        + var1.getLosers().size()
                        + "/"
                        + var1.getWinners().size());
        if (StrikePractice.getInstance().mySQL == null) {
            SPDebugger.debug("Never mind, SQL database is disabled...");
        } else {
            if (this.plugin.getConfiguration().getBoolean("legacy-fight-format")) {
                SPDebugger.debug("Saving legacy");
                var1.saveToDatabase();
            } else {
                SPDebugger.debug("Saving non-legacy");
                var1.toSavedFight().saveToDatabase();
            }
        }
    }

    @Override
    public void forceEnd(String var1) {
        try {
            if (this.firstPlayer.isOnline()) {
                this.sendEndReasonAndClear(var1, this.firstPlayer.getPlayer());
            }
            if (this.secondPlayer.isOnline()) {
                this.sendEndReasonAndClear(var1, this.secondPlayer.getPlayer());
            }
            Bukkit.getPluginManager().callEvent(new DuelEndEvent(this, null, null));
            Brackets var2 = BracketsCommand.brackets;
            if (var2 != null
                    && (var2.getP1() != null && var2.getP1().equals(this.firstPlayer.getName())
                            || var2.getP1() != null
                                    && var2.getP1().equals(this.secondPlayer.getName())
                            || var2.getP2() != null
                                    && var2.getP2().equals(this.firstPlayer.getName())
                            || var2.getP2() != null
                                    && var2.getP2().equals(this.secondPlayer.getName()))) {
                if (var1 != null) {
                    for (String var4 : var2.getPlayers().keySet()) {
                        Player var5 = PlayerUtil.getPlayer(var4);
                        if (var5 != null) {
                            var5.sendMessage(var1);
                        }
                    }
                }
                var2.stop();
            }
        } catch (Exception var9) {
            var9.printStackTrace();
        } finally {
            this.arena.setUsing(false, null);
            this.ended = true;
            super.ended = System.currentTimeMillis();
        }
    }

    private void sendEndReasonAndClear(String var1, Player var2) {
        if (var2 != null) {
            if (var1 != null) {
                var2.sendMessage(var1);
            }
            AbstractFight.setCurrentFight(var2, null);
            this.plugin.resetPlayer(var2, true, true, true);
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                this.plugin.getTagManager().removeFromTeams(var2);
            }
        }
    }

    @Override
    public LegacySavedFight saveFight(
            List<UUID> var1,
            List<UUID> var2,
            List<FightInventory> var3,
            List<FightInventory> var4,
            UUID var5) {
        LegacySavedFight var6 = new LegacySavedFight();
        var6.getWinners()
                .put((UUID) var1.get(0), Bukkit.getOfflinePlayer((UUID) var1.get(0)).getName());
        var6.getLosers()
                .put((UUID) var2.get(0), Bukkit.getOfflinePlayer((UUID) var2.get(0)).getName());
        var6.setArena(this.arena.getDisplayName());
        var6.setKit(this.kit.getName());
        var6.setCombo(this.kit.isCombo());
        var6.setElo(this.kit.isElo());
        var6.setBuild(this.kit.isBuild());
        var6.setHorse(this.kit.isHorse());
        var6.setOnlyBow(this.kit.isOnlyBow());
        var6.setLosersInventories(var4);
        var6.setWinnersInventories(var3);
        var6.getLosersNewElo().add(this.loserOldElo + this.loserEloChange);
        var6.getLosersOldElo().add(this.loserOldElo);
        var6.getWinnersNewElo().add(this.winnerOldElo + this.winnerEloChange);
        var6.getWinnersOldElo().add(this.winnerOldElo);
        var6.setStarted(this.getStarted());
        var6.setEnded(this.getEnded());
        var6.setPlaybackUUID(var5);
        this.createSavedFight(var1, var6);
        this.createSavedFight(var2, var6);
        var6.fightStatistics = this.getFightStatistics();
        return var6;
    }

    @Override
    public List<String> getTeammates(Player var1) {
        return Collections.singletonList(var1.getName());
    }

    @Override
    public List<String> getOpponents(Player var1) {
        return Collections.singletonList(
                var1.getName().equals(this.firstPlayer.getName())
                        ? this.secondPlayer.getName()
                        : this.firstPlayer.getName());
    }

    @Nullable
    public Player getOpponent(Player var1) {
        if (var1 == null) {
            return null;
        } else if (var1.getUniqueId().equals(this.firstPlayer.getUuid())) {
            return this.secondPlayer.getPlayer();
        } else {
            return var1.getUniqueId().equals(this.secondPlayer.getUuid())
                    ? this.firstPlayer.getPlayer()
                    : null;
        }
    }

    @Override
    public boolean playersAreTeammates(Player var1, Player var2) {
        return false;
    }

    @Override
    public boolean playersAreOpponents(Player var1, Player var2) {
        return var1.getUniqueId().equals(this.firstPlayer.getUuid())
                        && var2.getUniqueId().equals(this.secondPlayer.getUuid())
                ? true
                : var2.getUniqueId().equals(this.firstPlayer.getUuid())
                        && var1.getUniqueId().equals(this.secondPlayer.getUuid());
    }

    private void createSavedFight(List<UUID> var1, LegacySavedFight var2) {
        for (UUID var4 : var1) {
            FightStatistics var5 = this.getStatistics(var4);
            var2.getHits().add(var5.getHits());
            var2.getLongestCombo().add(var5.getLongestCombo());
            var2.getPotionsThrown().add(var5.getPotionsThrown());
            var2.getPotionsMissed().add(var5.getPotionsMissed());
            var2.getPotionAccuracy().add(var5.getAccuracy());
        }
    }

    private void startRound(Player var1, Player var2, boolean var3) {
        Bukkit.getPluginManager().callEvent(new RoundStartEvent(this));
        if (var1.isDead()) {
            var1.spigot().respawn();
        }
        if (var2.isDead()) {
            var2.spigot().respawn();
        }
        if (this.plugin.getSpectatorHandler().isSpectator(var1)) {
            this.plugin.getSpectatorHandler().removeSpectator(var1, false);
        }
        if (this.plugin.getSpectatorHandler().isSpectator(var2)) {
            this.plugin.getSpectatorHandler().removeSpectator(var2, false);
        }
        this.plugin.clear(var1, false, false);
        this.plugin.clear(var2, false, false);
        this.arena.setUsing(true, this);
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin
                    .getTagManager()
                    .setTagForUUIDs(var1, "team2", Collections.singletonList(var2.getUniqueId()));
            this.plugin
                    .getTagManager()
                    .setTagForUUIDs(var2, "team2", Collections.singletonList(var1.getUniqueId()));
            this.plugin
                    .getTagManager()
                    .setTagForUUIDs(var1, "team1", Collections.singletonList(var1.getUniqueId()));
            this.plugin
                    .getTagManager()
                    .setTagForUUIDs(var2, "team1", Collections.singletonList(var2.getUniqueId()));
        }
        if (Teleporter.teleport(var1, this.arena.getLoc1(), var3)
                && Teleporter.teleport(var2, this.arena.getLoc2(), var3)) {
            var1.hidePlayer(var2);
            var2.hidePlayer(var1);
            var1.showPlayer(var2);
            var2.showPlayer(var1);
            AbstractFight.setCurrentFight(var1, this);
            AbstractFight.setCurrentFight(var2, this);
            this.kit.giveKit(var1);
            this.kit.giveKit(var2);
            this.startCountdown();
            var1.updateInventory();
            var2.updateInventory();
            if (this.bestOf != null && this.bestOf.getRounds() > 1) {
                this.bestOf.message(var1, var2);
            }
            if (this.kit.isBedwars()) {
                this.bed1Broken = this.bed2Broken = false;
            }
            if (this.bestOf != null && this.bestOf.getRounds() > 1) {
                this.resetFightStatisticsForNextRound();
            }
        } else {
            this.forceEndDelayed(
                    ChatColor.RED
                            + "An error occurred in your fight and the fight was forced to end!");
        }
    }

    private void sendRoundEndTitles(Player var1, Player var2) {
        if (this.bestOf != null) {
            int var3 = Math.max(1, this.bestOf.getCurrentRound() - 1);
            int var4 = this.bestOf.getRounds();
            int var5 = this.bestOf.getWins(var1);
            int var6 = this.bestOf.getWins(var2);
            Map var7 =
                    MapUtil.mapOf(
                            "<round>",
                            var3,
                            "<total_rounds>",
                            var4,
                            "<own_wins>",
                            var5,
                            "<opponent_wins>",
                            var6,
                            "<opponent>",
                            var2.getName());
            this.plugin.sendTitle(var1, "round-won-title", "round-won-subtitle", var7);
            SoundManager.playSound(var1, "round-win");
            Map var8 =
                    MapUtil.mapOf(
                            "<round>",
                            var3,
                            "<total_rounds>",
                            var4,
                            "<own_wins>",
                            var6,
                            "<opponent_wins>",
                            var5,
                            "<opponent>",
                            var1.getName());
            this.plugin.sendTitle(var2, "round-lost-title", "round-lost-subtitle", var8);
            SoundManager.playSound(var2, "round-loss");
        }
    }

    private void startCountdown() {
        Countdown.startCountdown(
                this,
                Arrays.asList(this.firstPlayer.getPlayer(), this.secondPlayer.getPlayer()),
                this.kit == null || this.kit.isStickSpawn());
    }

    private void doElo(Player var1, int var2, Player var3, int var4) {
        this.winnerOldElo = var2;
        this.loserOldElo = var4;
        EloChanges var5 =
                new EloChanges(
                        this.winnerOldElo, this.loserOldElo, this.winnerOldElo, this.loserOldElo);
        EloCalculator.getEloCalculator().calculateElo(var5);
        int var6 = var5.getWinnerNewElo();
        int var7 = var5.getLoserNewElo();
        int var8 = var5.getWinnerChange();
        int var9 = var5.getLoserChange();
        this.winnerEloChange = var8;
        this.loserEloChange = var9;
        UUID var10 = var1.getUniqueId();
        UUID var11 = var3.getUniqueId();
        DefaultPlayerStats var12 = DefaultPlayerStats.getStats(var10);
        DefaultPlayerStats var13 = DefaultPlayerStats.getStats(var11);
        if (this.plugin.getConfiguration().getBoolean("elo-is-global-elo")) {
            this.plugin.kits.forEach(
                    var4x -> {
                        if (var4x.isElo()) {
                            var12.getPlayerElos().put(Stats.eloColumn(var4x), var6);
                            var13.getPlayerElos().put(Stats.eloColumn(var4x), var7);
                        }
                    });
        } else {
            var12.getPlayerElos().put(Stats.eloColumn(this.kit), var6);
            var13.getPlayerElos().put(Stats.eloColumn(this.kit), var7);
        }
        this.sendEloChangeMsg(var1, var3, var2, var4, var6, var7, var8, var9, var3.getName());
        this.sendEloChangeMsg(var1, var1, var2, var4, var6, var7, var8, var9, var3.getName());
        this.saveEloHistory(var10, var8);
        this.saveEloHistory(var11, var9);
    }

    private void sendEloChangeMsg(
            Player var1,
            Player var2,
            int var3,
            int var4,
            int var5,
            int var6,
            int var7,
            int var8,
            String var9) {
        this.plugin.sendMessage(
                var2,
                "elo-fight",
                MapUtil.mapOf(
                        "<player1>",
                        var1.getName(),
                        "<player2>",
                        var9,
                        "<elo1>",
                        var5,
                        "<elo2>",
                        var6,
                        "<old1>",
                        var3,
                        "<old2>",
                        var4,
                        "<diff1>",
                        var7,
                        "<diff2>",
                        var8));
    }

    private void saveEloHistory(UUID var1, int var2) {
        eloFights.compute(
                var1,
                (var2x, var3) -> {
                    if (var3 == null) {
                        var3 = new ArrayList<>();
                    }
                    if (var3.size() >= 10) {
                        var3.remove(0);
                    }
                    var3.add(new EloChange(this.kit, var2));
                    return var3;
                });
    }

    @Override
    public FightRecorder getRecorder() {
        return this.recorder;
    }

    public boolean isPremiumQueue() {
        return this.premiumQueue;
    }

    public void setPremiumQueue(boolean var1) {
        this.premiumQueue = var1;
    }

    public Player getFirstPlayer() {
        return this.firstPlayer.getPlayer();
    }

    public Player getSecondPlayer() {
        return this.secondPlayer.getPlayer();
    }

    public String getP1() {
        return this.firstPlayer.getName();
    }

    public String getP2() {
        return this.secondPlayer.getName();
    }

    @Override
    public List<Player> getPlayersInFight() {
        return Arrays.asList(this.firstPlayer.getPlayer(), this.secondPlayer.getPlayer());
    }

    @Override
    public BestOf getBestOf() {
        return this.bestOf;
    }

    @Override
    public void setBestOf(BestOf var1) {
        this.bestOf = var1;
    }

    public boolean isQueue() {
        return this.queue;
    }

    public void setQueue(boolean var1) {
        this.queue = var1;
    }

    public boolean isDoNotTeleport() {
        return this.doNotTeleport;
    }

    public void setDoNotTeleport(boolean var1) {
        this.doNotTeleport = var1;
    }

    @Override
    public boolean isBed1Broken() {
        return super.isBed1Broken();
    }

    @Override
    public boolean isBed2Broken() {
        return super.isBed2Broken();
    }

    @Override
    public boolean isBreakTime() {
        return this.breaktime;
    }

    @Deprecated
    @Override
    public String toString() {
        return "Duel{p1='"
                + this.firstPlayer.getName()
                + 39
                + ", p2='"
                + this.secondPlayer.getName()
                + 39
                + ", breaktime="
                + this.breaktime
                + ", cancelled="
                + this.cancelled
                + ", doNotTeleport="
                + this.doNotTeleport
                + ", queue="
                + this.queue
                + ", ended="
                + this.ended
                + ", premiumQueue="
                + this.premiumQueue
                + ", winnerEloChange="
                + this.winnerEloChange
                + ", loserEloChange="
                + this.loserEloChange
                + ", winnerOldElo="
                + this.winnerOldElo
                + ", loserOldElo="
                + this.loserOldElo
                + 125;
    }
}
