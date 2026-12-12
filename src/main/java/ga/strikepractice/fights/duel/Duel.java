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

    public Duel(StrikePractice plugin, Player firstPlayer, Player secondPlayer, BattleKit kit) {
        Objects.requireNonNull(firstPlayer, "First player cannot be null");
        Objects.requireNonNull(secondPlayer, "Second player cannot be null");
        this.plugin = plugin;
        this.firstPlayer = new WrappedPlayer(firstPlayer);
        this.secondPlayer = new WrappedPlayer(secondPlayer);
        super.kit = kit;
        this.handleStart();
    }

    public Duel(StrikePractice plugin, Player firstPlayer, Player secondPlayer) {
        Objects.requireNonNull(firstPlayer, "First player cannot be null");
        Objects.requireNonNull(secondPlayer, "Second player cannot be null");
        this.plugin = plugin;
        this.firstPlayer = new WrappedPlayer(firstPlayer);
        this.secondPlayer = new WrappedPlayer(secondPlayer);
    }

    @Deprecated
    public Duel(StrikePractice plugin, String firstPlayerName, String secondPlayerName, BattleKit kit) {
        this(plugin, PlayerUtil.getPlayer(firstPlayerName), PlayerUtil.getPlayer(secondPlayerName), kit);
    }

    @Deprecated
    public Duel(StrikePractice plugin, String firstPlayerName, String secondPlayerName) {
        this(plugin, PlayerUtil.getPlayer(firstPlayerName), PlayerUtil.getPlayer(secondPlayerName));
    }

    public void handleStart() {
        DuelStartEvent event = new DuelStartEvent(this, this.firstPlayer.getPlayer(),
                this.secondPlayer.getPlayer(), this.kit);
        Bukkit.getPluginManager().callEvent(event);
        this.cancelled = event.isCancelled();
        super.kit = event.getKit();
        if (this.kit != null && this.bestOf == null) {
            this.bestOf = new BestOf(this.kit.getBestOf());
        }
    }

    @Override
    public void start() {
        if (this.cancelled) {
            return;
        }

        Player player = this.firstPlayer.getPlayer();
        Player targetPlayer = this.secondPlayer.getPlayer();
        super.start();
        this.setStartedAfterCountdown();
        this.plugin.getFileManager().addFight(this.kit);
        Fight fight = AbstractFight.getCurrentFight(player);
        boolean started = false;
        if (fight != null) {
            Bukkit.getLogger().warning(player.getName() + " was kicked because they were in 2 different fights.");
            started = true;
        }
        Fight opponentFight = AbstractFight.getCurrentFight(targetPlayer);
        if (opponentFight != null) {
            Bukkit.getLogger().warning(targetPlayer.getName()
                    + " was kicked because they were in 2 different fights.");
            started = true;
        }
        if (this.arena.isUsing()) {
            Bukkit.getLogger().warning("Both players were kicked because somehow the arena was already in use.");
            started = true;
        }
        if (started) {
            String message = "Fight ended (" + this.secondPlayer.getName()
                    + " and " + this.firstPlayer.getName() + ") because player was already in another fight.";
            player.sendMessage(message);
            targetPlayer.sendMessage(message);
            Bukkit.broadcast(message, Permission.STAFF.getNode());
            player.kickPlayer("Something went wrong... Please relog");
            targetPlayer.kickPlayer("Something went wrong... Please relog");
            Bukkit.getLogger().warning("Some debug: ");
            Bukkit.getLogger().warning("New fight " + this);
            Bukkit.getLogger().warning("f1: " + fight + ", f2: " + opponentFight);
            throw new IllegalStateException(message);
        }
        QueueManager.leaveQueue(player, true);
        QueueManager.leaveQueue(targetPlayer, true);
        DefaultPlayerStats stats = DefaultPlayerStats.getStats(player.getUniqueId(), true, true);
        DefaultPlayerStats opponentStats = DefaultPlayerStats.getStats(targetPlayer.getUniqueId(), true, true);
        if (this.premiumQueue) {
            stats.setPremiumMatches(stats.getPremiumMatches() - 1);
            opponentStats.setPremiumMatches(opponentStats.getPremiumMatches() - 1);
        } else if (this.queue) {
            if (this.kit.isElo()) {
                if (this.plugin.getConfiguration().getBoolean("limit-rankeds")) {
                    stats.removeRanked();
                    opponentStats.removeRanked();
                }
            } else if (this.plugin.getConfiguration().getBoolean("limit-unrankeds")) {
                stats.removeUnranked();
                opponentStats.removeUnranked();
            }
        }
        this.startRound(player, targetPlayer, false);
        if (this.kit.isElo()) {
            int elo = stats.getElo(this.kit);
            int opponentElo = opponentStats.getElo(this.kit);
            this.plugin.sendMessage(player, "fight-start-message.elo", MapUtil.mapOf("<your_elo>",
                    elo, "<opponent_elo>", opponentElo, "<you>", player.getName(),
                    "<opponent>", targetPlayer.getName()));
            this.plugin.sendMessage(targetPlayer, "fight-start-message.elo",
                    MapUtil.mapOf("<your_elo>", opponentElo, "<opponent_elo>",
                    elo, "<you>", targetPlayer.getName(), "<opponent>", player.getName()));
        } else {
            this.plugin.sendMessage(player, "fight-start-message.duel",
                    MapUtil.mapOf("<opponent>", targetPlayer.getName()));
            this.plugin.sendMessage(targetPlayer, "fight-start-message.duel",
                    MapUtil.mapOf("<opponent>", player.getName()));
        }
        this.kit.sendFightInfo(player);
        this.kit.sendFightInfo(targetPlayer);
        if (this.kit.isElo() && this.plugin.getConfiguration().getBoolean("record-elo-fights")) {
            this.recorder =
                    new FightRecorder(this, Arrays.asList(player.getUniqueId(), targetPlayer.getUniqueId()));
            this.recorder.startRecording();
        }
        if (!(this.recorder == null && this.plugin.getConfiguration().getBoolean("record-all-fights"))) {
            return;
        }

        this.recorder = new FightRecorder(this, Arrays.asList(player.getUniqueId(), targetPlayer.getUniqueId()));
        this.recorder.startRecording();
    }

    @Override
    public boolean allowSpectating() {
        return !this.plugin.getConfiguration().getBoolean("no-duel-spectating");
    }

    @Override
    public void setArena(Arena arena) {
        this.arena = arena;
    }

    @Override
    public void setKit(BattleKit kit) {
        this.kit = kit;
    }

    @Override
    public boolean hasEnded() {
        return this.ended;
    }

    @Override
    public boolean canStart() {
        if (super.arena == null) {
            this.arena = this.plugin.getArenasManager()
                    .getRandomArenaForKit(this.firstPlayer.getPlayer(), this.kit);
        }
        return this.firstPlayer.isOnline() && this.secondPlayer.isOnline() && this.arena != null
                && !this.arena.needsRollback() && !this.arena.isUsing() && this.arena.getLoc1() != null
                && this.arena.getLoc2() != null && this.arena.getLoc1().getWorld() != null;
    }

    private void scheduleNextRound(Player winner, Player loser) {
        this.sendRoundEndTitles(winner, loser);
        this.breaktime = true;
        this.arena.rollbackArena(this);
        int ticksBeforeNextRound = BestOf.getTicksBeforeNextRound();
        if (ticksBeforeNextRound > 3) {
            this.plugin.getSpectatorHandler().addSpectator(loser, this);
        }
        SPDebugger.debug("bestof duel arena resetting (if set so)...");
        (new BukkitRunnable() {
            public void run() {
                if (!Duel.this.ended && Duel.this.firstPlayer.isOnline() && Duel.this.secondPlayer.isOnline()) {
                    SPDebugger.debug("duel next round starting in " + this);
                    Duel.this.startRound(Duel.this.firstPlayer.getPlayer(),
                            Duel.this.secondPlayer.getPlayer(), true);
                    Duel.this.breaktime = false;
                } else {
                    SPDebugger.debug("could not start next round in " + this + " (ended=" + Duel.this.ended + ")");
                }
            }
        }).runTaskLater(this.plugin, ticksBeforeNextRound);
    }

    @Override
    public void handleDeath(Player loser) {
        SPDebugger.debug(loser.getName() + " handling death in " + this);
        if (!this.ended && (!this.breaktime || this.bestOf == null)) {
            WrappedPlayer wrappedOpponent = loser.getUniqueId().equals(this.firstPlayer.getUuid())
                    ? this.secondPlayer : this.firstPlayer;
            if (!wrappedOpponent.isOnline()) {
                AbstractFight.setCurrentFight(loser, null);
                this.plugin.clear(loser, true, true);
                this.arena.setUsing(false, null);
                loser.sendMessage(ChatColor.RED + "An error occurred: opponent was not found");
                Bukkit.getLogger().warning(wrappedOpponent.getName() + " player was not found. "
                        + loser.getName() + " was teleported from fight alone: " + this);
            } else {
                Player winner = wrappedOpponent.getPlayer();
                if (this.bestOf != null) {
                    boolean roundResult;
                    if (this.bestOf.getRounds() > 1) {
                        boolean matchPoint = this.bestOf.endsNow(loser.getUniqueId());
                        Bukkit.getPluginManager().callEvent(new RoundEndEvent(this, matchPoint,
                                Collections.singletonList(winner), Collections.singletonList(loser)));
                        roundResult = this.bestOf.handleWin(winner.getUniqueId());
                        if (!roundResult) {
                            scheduleNextRound(winner, loser);
                            return;
                        }
                    } else {
                        roundResult = this.bestOf.handleWin(winner.getUniqueId());
                    }
                    if (!roundResult) {
                        return;
                    }
                }
                SPDebugger.debug("Ending fight " + this);
                this.ended = true;
                super.ended = System.currentTimeMillis();
                Bukkit.getPluginManager().callEvent(new DuelEndEvent(this, winner, loser));
                FightInventory loserInventory = new FightInventory(loser, this.plugin);
                FightInventory winnerInventory = new FightInventory(winner, this.plugin);
                loserInventory.setNextInventory(winnerInventory);
                winnerInventory.setNextInventory(loserInventory);
                this.plugin.clear(loser, !this.allowSpectating() || this.kit.isBedwars()
                        || this.kit.isBridges() || this.kit.isParkour(), true);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(loser);
                    this.plugin.getTagManager().removeFromTeams(winner);
                }
                UUID loserId = loser.getUniqueId();
                UUID winnerId = winner.getUniqueId();
                SpectatorHandler spectatorHandler = this.plugin.getSpectatorHandler();
                if (!this.doNotTeleport) {
                    Scheduler.runLater(() -> {
                        this.arena.setUsing(false, null);
                        AbstractFight.setCurrentFight(winner, null);
                        this.plugin.clear(winner, true, true);
                        if (spectatorHandler.getSpectatedFight(loser) == this) {
                            spectatorHandler.removeSpectator(loser, true);
                        }
                    },
                    20L * this.plugin.getConfiguration().getInt("wait-before-teleport").intValue() + 1L);
                } else {
                    if (spectatorHandler.isSpectator(loser)) {
                        spectatorHandler.removeSpectator(loser, false);
                    }
                    AbstractFight.setCurrentFight(loser, null);
                    AbstractFight.setCurrentFight(winner, null);
                    this.plugin.clear(winner, false, true);
                    this.arena.setUsing(false, null);
                }
                SoundManager.playSound(winner, "fight-win");
                SoundManager.playSound(loser, "fight-loss");
                Scheduler.execute(this.plugin.getConfiguration().getBoolean("async-match-end"), () -> {
                    Map<String, Object> replacements = MapUtil.mapOf("<winner>", winner.getName(), "<loser>",
                            loser.getName(), "<health>", Math.round(winnerInventory.getHealth()) + "");
                    this.plugin.sendMessage(winner, "you-won", replacements);
                    this.plugin.sendTitle(winner, "you-won-title", "you-won-subtitle", replacements);
                    this.plugin.sendMessage(loser, "did-not-win", replacements);
                    this.plugin.sendTitle(loser, "did-not-win-title", "did-not-win-subtitle", replacements);
                    if (this.kit.isElo()) {
                        loser.setMetadata("StrikePracticeEloFightsCooldown",
                                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                        winner.setMetadata("StrikePracticeEloFightsCooldown",
                                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                        int winnerElo = DefaultPlayerStats.getStats(winnerId).getElo(this.kit);
                        int loserElo = DefaultPlayerStats.getStats(loserId).getElo(this.kit);
                        this.doElo(winner, winnerElo, loser, loserElo);
                    }
                    FightInventory.duelMessage(this, winner, loser, winnerInventory, loserInventory);
                    if (!this.doNotTeleport) {
                        AbstractFight.setCurrentFight(loser, null);
                    }
                    if (this.isQueue()) {
                        loser.setMetadata("StrikePracticeQueueFightsCooldown",
                                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                        winner.setMetadata("StrikePracticeQueueFightsCooldown",
                                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
                    }
                    boolean matchLinkAfterFight = this.plugin.getConfiguration()
                            .getBoolean("match-link-after-fight");
                    if (matchLinkAfterFight) {
                        String matchLink = CommonUtil.translateColors(this.plugin.getConfiguration()
                                .getString("match-link")).replace("<ended>", Long.toString(this.getEnded()))
                                .replace("<started>", Long.toString(this.getStarted()));
                        loser.sendMessage(matchLink);
                        winner.sendMessage(matchLink);
                    }
                    final boolean saveAllFights = this.plugin.getConfiguration().getBoolean("save-all-fights")
                            || this.kit.isElo() && this.plugin.getConfiguration().getBoolean("save-elo-fights");
                    SPDebugger.debug("fight saving enabled: " + saveAllFights);
                    if (this.recorder != null && this.recorder.getRecordedMatch() != null
                            && this.recorder.isRecording()) {
                        (new BukkitRunnable() {
                            public void run() {
                                ArrayList<FightInventory> participants = new ArrayList<>();
                                participants.add(loserInventory);
                                participants.add(winnerInventory);
                                UUID playbackId = Duel.this.recorder.stopRecording(participants).getUUID();
                                if (saveAllFights) {
                                    SPDebugger.debug("Saving with replays...");
                                    LegacySavedFight legacySavedFight = Duel.this.saveFight(
                                        Collections.singletonList(winnerId), Collections.singletonList(loserId),
                                        Collections.singletonList(winnerInventory),
                                        Collections.singletonList(loserInventory), playbackId);
                                    Duel.this.saveSavedFight(legacySavedFight);
                                }
                                if (!(playbackId != null && Duel.this.plugin.getConfiguration()
                                        .getBoolean("kill-cam"))) {
                                    return;
                                }

                                ClickableMessage.sendMessage(winner, Duel.this.plugin.translateMessageLines(winner,
                                        "kill-cam", true, null)[0], "/replay " + playbackId + " killcam 20");
                                ClickableMessage.sendMessage(loser, Duel.this.plugin.translateMessageLines(loser,
                                        "kill-cam", true, null)[0], "/replay " + playbackId + " killcam 20");
                            }
                        }).runTaskLaterAsynchronously(this.plugin, 40L);
                    } else if (saveAllFights) {
                        SPDebugger.debug("Saving without replays...");
                        LegacySavedFight legacySavedFight = this.saveFight(Collections.singletonList(winnerId),
                                Collections.singletonList(loserId), Collections.singletonList(winnerInventory),
                                Collections.singletonList(loserInventory), null);
                        this.saveSavedFight(legacySavedFight);
                    }
                });
            }
        } else {
            SPDebugger.debug(loser.getName() + " died but not handled because ended="
                    + this.ended + ", breaktime=" + this.breaktime + ". This may be a bug.");
        }
    }

    private void saveSavedFight(LegacySavedFight legacySavedFight) {
        SPDebugger.debug("Saving SavedFight " + legacySavedFight + ", total players:"
                + legacySavedFight.getLosers().size() + "/" + legacySavedFight.getWinners().size());
        if (StrikePractice.getInstance().mySQL == null) {
            SPDebugger.debug("Never mind, SQL database is disabled...");
        } else {
            if (this.plugin.getConfiguration().getBoolean("legacy-fight-format")) {
                SPDebugger.debug("Saving legacy");
                legacySavedFight.saveToDatabase();
            } else {
                SPDebugger.debug("Saving non-legacy");
                legacySavedFight.toSavedFight().saveToDatabase();
            }
        }
    }

    @Override
    public void forceEnd(String reason) {
        try {
            if (this.firstPlayer.isOnline()) {
                this.sendEndReasonAndClear(reason, this.firstPlayer.getPlayer());
            }
            if (this.secondPlayer.isOnline()) {
                this.sendEndReasonAndClear(reason, this.secondPlayer.getPlayer());
            }
            Bukkit.getPluginManager().callEvent(new DuelEndEvent(this, null, null));
            Brackets brackets = BracketsCommand.brackets;
            if (brackets != null && (brackets.getP1() != null && brackets.getP1().equals(this.firstPlayer.getName())
                    || brackets.getP1() != null && brackets.getP1().equals(this.secondPlayer.getName())
                    || brackets.getP2() != null && brackets.getP2().equals(this.firstPlayer.getName())
                    || brackets.getP2() != null && brackets.getP2().equals(this.secondPlayer.getName()))) {
                if (reason != null) {
                    for (String playerName : brackets.getPlayers().keySet()) {
                        Player player = PlayerUtil.getPlayer(playerName);
                        if (player != null) {
                            player.sendMessage(reason);
                        }
                    }
                }
                brackets.stop();
            }
        } catch (Exception failure) {
            failure.printStackTrace();
        } finally {
            this.arena.setUsing(false, null);
            this.ended = true;
            super.ended = System.currentTimeMillis();
        }
    }

    private void sendEndReasonAndClear(String reason, Player player) {
        if (player == null) {
            return;
        }

        if (reason != null) {
            player.sendMessage(reason);
        }
        AbstractFight.setCurrentFight(player, null);
        this.plugin.resetPlayer(player, true, true, true);
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(player);
        }
    }

    @Override
    public LegacySavedFight saveFight(List<UUID> winnerIds, List<UUID> loserIds,
            List<FightInventory> winnerInventories, List<FightInventory> loserInventories, UUID playbackId) {
        LegacySavedFight legacySavedFight = new LegacySavedFight();
        legacySavedFight.getWinners().put(winnerIds.get(0),
                Bukkit.getOfflinePlayer(winnerIds.get(0)).getName());
        legacySavedFight.getLosers().put(loserIds.get(0),
                Bukkit.getOfflinePlayer(loserIds.get(0)).getName());
        legacySavedFight.setArena(this.arena.getDisplayName());
        legacySavedFight.setKit(this.kit.getName());
        legacySavedFight.setCombo(this.kit.isCombo());
        legacySavedFight.setElo(this.kit.isElo());
        legacySavedFight.setBuild(this.kit.isBuild());
        legacySavedFight.setHorse(this.kit.isHorse());
        legacySavedFight.setOnlyBow(this.kit.isOnlyBow());
        legacySavedFight.setLosersInventories(loserInventories);
        legacySavedFight.setWinnersInventories(winnerInventories);
        legacySavedFight.getLosersNewElo().add(this.loserOldElo + this.loserEloChange);
        legacySavedFight.getLosersOldElo().add(this.loserOldElo);
        legacySavedFight.getWinnersNewElo().add(this.winnerOldElo + this.winnerEloChange);
        legacySavedFight.getWinnersOldElo().add(this.winnerOldElo);
        legacySavedFight.setStarted(this.getStarted());
        legacySavedFight.setEnded(this.getEnded());
        legacySavedFight.setPlaybackUUID(playbackId);
        this.createSavedFight(winnerIds, legacySavedFight);
        this.createSavedFight(loserIds, legacySavedFight);
        legacySavedFight.fightStatistics = this.getFightStatistics();
        return legacySavedFight;
    }

    @Override
    public List<String> getTeammates(Player player) {
        return Collections.singletonList(player.getName());
    }

    @Override
    public List<String> getOpponents(Player player) {
        return Collections.singletonList(player.getName().equals(this.firstPlayer.getName())
                ? this.secondPlayer.getName() : this.firstPlayer.getName());
    }

    @Nullable
    public Player getOpponent(Player player) {
        if (player == null) {
            return null;
        }
        if (player.getUniqueId().equals(this.firstPlayer.getUuid())) {
            return this.secondPlayer.getPlayer();
        }
        return player.getUniqueId().equals(this.secondPlayer.getUuid()) ? this.firstPlayer.getPlayer() : null;
    }

    @Override
    public boolean playersAreTeammates(Player firstPlayer, Player secondPlayer) {
        return false;
    }

    @Override
    public boolean playersAreOpponents(Player firstPlayer, Player secondPlayer) {
        return firstPlayer.getUniqueId().equals(this.firstPlayer.getUuid())
                && secondPlayer.getUniqueId().equals(this.secondPlayer.getUuid())
                ? true : secondPlayer.getUniqueId().equals(this.firstPlayer.getUuid())
                && firstPlayer.getUniqueId().equals(this.secondPlayer.getUuid());
    }

    private void createSavedFight(List<UUID> playerIds, LegacySavedFight legacySavedFight) {
        for (UUID playerId : playerIds) {
            FightStatistics fightStatistics = this.getStatistics(playerId);
            legacySavedFight.getHits().add(fightStatistics.getHits());
            legacySavedFight.getLongestCombo().add(fightStatistics.getLongestCombo());
            legacySavedFight.getPotionsThrown().add(fightStatistics.getPotionsThrown());
            legacySavedFight.getPotionsMissed().add(fightStatistics.getPotionsMissed());
            legacySavedFight.getPotionAccuracy().add(fightStatistics.getAccuracy());
        }
    }

    private void startRound(Player firstPlayer, Player secondPlayer, boolean teleportDirectly) {
        Bukkit.getPluginManager().callEvent(new RoundStartEvent(this));
        if (firstPlayer.isDead()) {
            firstPlayer.spigot().respawn();
        }
        if (secondPlayer.isDead()) {
            secondPlayer.spigot().respawn();
        }
        if (this.plugin.getSpectatorHandler().isSpectator(firstPlayer)) {
            this.plugin.getSpectatorHandler().removeSpectator(firstPlayer, false);
        }
        if (this.plugin.getSpectatorHandler().isSpectator(secondPlayer)) {
            this.plugin.getSpectatorHandler().removeSpectator(secondPlayer, false);
        }
        this.plugin.clear(firstPlayer, false, false);
        this.plugin.clear(secondPlayer, false, false);
        this.arena.setUsing(true, this);
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().setTagForUUIDs(firstPlayer, "team2",
                    Collections.singletonList(secondPlayer.getUniqueId()));
            this.plugin.getTagManager().setTagForUUIDs(secondPlayer, "team2",
                    Collections.singletonList(firstPlayer.getUniqueId()));
            this.plugin.getTagManager().setTagForUUIDs(firstPlayer, "team1",
                    Collections.singletonList(firstPlayer.getUniqueId()));
            this.plugin.getTagManager().setTagForUUIDs(secondPlayer, "team1",
                    Collections.singletonList(secondPlayer.getUniqueId()));
        }
        if (Teleporter.teleport(firstPlayer, this.arena.getLoc1(), teleportDirectly)
                && Teleporter.teleport(secondPlayer, this.arena.getLoc2(), teleportDirectly)) {
            firstPlayer.hidePlayer(secondPlayer);
            secondPlayer.hidePlayer(firstPlayer);
            firstPlayer.showPlayer(secondPlayer);
            secondPlayer.showPlayer(firstPlayer);
            AbstractFight.setCurrentFight(firstPlayer, this);
            AbstractFight.setCurrentFight(secondPlayer, this);
            this.kit.giveKit(firstPlayer);
            this.kit.giveKit(secondPlayer);
            this.startCountdown();
            firstPlayer.updateInventory();
            secondPlayer.updateInventory();
            if (this.bestOf != null && this.bestOf.getRounds() > 1) {
                this.bestOf.message(firstPlayer, secondPlayer);
            }
            if (this.kit.isBedwars()) {
                this.bed1Broken = this.bed2Broken = false;
            }
            if (this.bestOf != null && this.bestOf.getRounds() > 1) {
                this.resetFightStatisticsForNextRound();
            }
        } else {
            this.forceEndDelayed(ChatColor.RED
                    + "An error occurred in your fight and the fight was forced to end!");
        }
    }

    private void sendRoundEndTitles(Player winner, Player loser) {
        if (this.bestOf == null) {
            return;
        }

        int round = Math.max(1, this.bestOf.getCurrentRound() - 1);
        int rounds = this.bestOf.getRounds();
        int wins = this.bestOf.getWins(winner);
        int loserWins = this.bestOf.getWins(loser);
        Map<String, Object> replacements = MapUtil.mapOf("<round>", round, "<total_rounds>",
                rounds, "<own_wins>", wins, "<opponent_wins>", loserWins, "<opponent>", loser.getName());
        this.plugin.sendTitle(winner, "round-won-title", "round-won-subtitle", replacements);
        SoundManager.playSound(winner, "round-win");
        Map<String, Object> loserReplacements = MapUtil.mapOf("<round>", round, "<total_rounds>",
                rounds, "<own_wins>", loserWins, "<opponent_wins>", wins, "<opponent>", winner.getName());
        this.plugin.sendTitle(loser, "round-lost-title", "round-lost-subtitle", loserReplacements);
        SoundManager.playSound(loser, "round-loss");
    }

    private void startCountdown() {
        Countdown.startCountdown(this, Arrays.asList(this.firstPlayer.getPlayer(), this.secondPlayer.getPlayer()),
                this.kit == null || this.kit.isStickSpawn());
    }

    private void doElo(Player firstPlayer, int firstElo, Player secondPlayer, int secondElo) {
        this.winnerOldElo = firstElo;
        this.loserOldElo = secondElo;
        EloChanges eloChanges =
                new EloChanges(this.winnerOldElo, this.loserOldElo, this.winnerOldElo, this.loserOldElo);
        EloCalculator.getEloCalculator().calculateElo(eloChanges);
        int winnerNewElo = eloChanges.getWinnerNewElo();
        int loserNewElo = eloChanges.getLoserNewElo();
        int winnerEloChange = eloChanges.getWinnerChange();
        int loserEloChange = eloChanges.getLoserChange();
        this.winnerEloChange = winnerEloChange;
        this.loserEloChange = loserEloChange;
        UUID playerId = firstPlayer.getUniqueId();
        UUID targetId = secondPlayer.getUniqueId();
        DefaultPlayerStats stats = DefaultPlayerStats.getStats(playerId);
        DefaultPlayerStats opponentStats = DefaultPlayerStats.getStats(targetId);
        if (this.plugin.getConfiguration().getBoolean("elo-is-global-elo")) {
            this.plugin.kits.forEach(kit -> {
                if (kit.isElo()) {
                    stats.getPlayerElos().put(Stats.eloColumn(kit), winnerNewElo);
                    opponentStats.getPlayerElos().put(Stats.eloColumn(kit), loserNewElo);
                }
            });
        } else {
            stats.getPlayerElos().put(Stats.eloColumn(this.kit), winnerNewElo);
            opponentStats.getPlayerElos().put(Stats.eloColumn(this.kit), loserNewElo);
        }
        this.sendEloChangeMsg(firstPlayer, secondPlayer, firstElo, secondElo,
                winnerNewElo, loserNewElo, winnerEloChange, loserEloChange, secondPlayer.getName());
        this.sendEloChangeMsg(firstPlayer, firstPlayer, firstElo, secondElo,
                winnerNewElo, loserNewElo, winnerEloChange, loserEloChange, secondPlayer.getName());
        this.saveEloHistory(playerId, winnerEloChange);
        this.saveEloHistory(targetId, loserEloChange);
    }

    private void sendEloChangeMsg(Player player, Player opponent, int oldElo, int opponentOldElo,
            int newElo, int opponentNewElo, int eloChange, int opponentChange, String opponentName) {
        this.plugin.sendMessage(opponent, "elo-fight", MapUtil.mapOf("<player1>", player.getName(),
                "<player2>", opponentName, "<elo1>", newElo, "<elo2>", opponentNewElo, "<old1>",
                oldElo, "<old2>", opponentOldElo, "<diff1>", eloChange, "<diff2>", opponentChange));
    }

    private void saveEloHistory(UUID playerId, int elo) {
        eloFights.compute(playerId, (candidatePlayerId, eloChanges) -> {
            if (eloChanges == null) {
                eloChanges = new ArrayList<>();
            }
            if (eloChanges.size() >= 10) {
                eloChanges.remove(0);
            }
            eloChanges.add(new EloChange(this.kit, elo));
            return eloChanges;
        });
    }

    @Override
    public FightRecorder getRecorder() {
        return this.recorder;
    }

    public boolean isPremiumQueue() {
        return this.premiumQueue;
    }

    public void setPremiumQueue(boolean premiumQueue) {
        this.premiumQueue = premiumQueue;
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
    public void setBestOf(BestOf bestOf) {
        this.bestOf = bestOf;
    }

    public boolean isQueue() {
        return this.queue;
    }

    public void setQueue(boolean queue) {
        this.queue = queue;
    }

    public boolean isDoNotTeleport() {
        return this.doNotTeleport;
    }

    public void setDoNotTeleport(boolean doNotTeleport) {
        this.doNotTeleport = doNotTeleport;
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
        return "Duel{p1='" + this.firstPlayer.getName() + '\'' + ", p2='" + this.secondPlayer.getName()
                + '\'' + ", breaktime=" + this.breaktime + ", cancelled=" + this.cancelled
                + ", doNotTeleport=" + this.doNotTeleport + ", queue=" + this.queue
                + ", ended=" + this.ended + ", premiumQueue=" + this.premiumQueue
                + ", winnerEloChange=" + this.winnerEloChange + ", loserEloChange=" + this.loserEloChange
                + ", winnerOldElo=" + this.winnerOldElo + ", loserOldElo=" + this.loserOldElo + '}';
    }
}
