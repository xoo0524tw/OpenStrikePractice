package ga.strikepractice.fights.botduel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.bot.PracticeBot;
import ga.strikepractice.events.BotDuelEndEvent;
import ga.strikepractice.events.BotDuelStartEvent;
import ga.strikepractice.events.RoundEndEvent;
import ga.strikepractice.events.RoundStartEvent;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.BotFight;
import ga.strikepractice.fights.WrappedPlayer;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.matchrecorder.recorder.Recordable;
import ga.strikepractice.matchrecorder.recorder.fightrecorder.FightRecorder;
import ga.strikepractice.npc.CitizensNPC;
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
import org.bukkit.metadata.Metadatable;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@APIClass
public class BotDuel extends AbstractFight implements BotFight, BestOfFight, Recordable {
    private final StrikePractice plugin;
    private final WrappedPlayer p1;
    private String botName;
    private PracticeBot p2;
    private boolean ended;
    private String difficulty;
    private BestOf bestOf;
    private UUID fakeBotUUIDForBestOf;
    private boolean breaktime;
    private FightRecorder recorder;

    public BotDuel(StrikePractice plugin, Player player, BattleKit kit) {
        this.plugin = plugin;
        this.p1 = new WrappedPlayer(player);
        super.kit = kit;
        if (kit != null) {
            this.bestOf = new BestOf(kit.getBestOf());
            this.fakeBotUUIDForBestOf = UUID.randomUUID();
        }
    }

    @Override
    public boolean canStart() {
        if (super.arena == null) {
            this.arena = this.plugin.getArenasManager().getRandomArenaForKit(this.p1.getPlayer(), this.kit);
        }
        return this.p1 != null && this.arena != null && !this.arena.needsRollback()
                && !this.arena.isUsing() && this.arena.getLoc1() != null && this.arena.getLoc2() != null
                && this.arena.getLoc1().getWorld() != null && this.arena.getLoc1()
                .getWorld().getName().equals(this.arena.getLoc2().getWorld().getName());
    }

    @Override
    public void start() {
        super.start();
        Player player = this.p1.getPlayer();
        BotDuelStartEvent event = new BotDuelStartEvent(this, player, this.p2);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        this.setStartedAfterCountdown();
        QueueManager.leaveQueue(player, true);
        if (this.plugin.getSpectatorHandler().isSpectator(player)) {
            this.plugin.getSpectatorHandler().removeSpectator(player, false);
        }
        if (player.isDead()) {
            player.spigot().respawn();
        }
        this.plugin.clear(player, false, false);
        this.arena.setUsing(true, this);
        this.doStuff(player);
        this.plugin.getFileManager().addFight(this.kit);
        if (this.p2 == null) {
            this.forceEndDelayed(ChatColor.RED + "Failed to create bot. The fight has been cancelled.");
        } else {
            this.plugin.sendMessage(player, "fight-start-message.duel",
                    MapUtil.mapOf("<opponent>", this.p2.getNPC().getName()));
            this.kit.sendFightInfo(player);
            if (!(this.recorder == null && this.plugin.getConfiguration().getBoolean("record-all-fights"))) {
                return;
            }

            this.recorder = new FightRecorder(this, Collections.singletonList(player.getUniqueId()),
                    Collections.singletonList(this.p2));
            Scheduler.runLater(() -> {
                if (!this.hasEnded()) {
                    this.recorder.startRecording();
                }
            },
            100L);
        }
    }

    private void doStuff(Player player) {
        if (!Teleporter.teleport(player, this.arena.getLoc1())) {
            this.forceEndDelayed(ChatColor.RED
                    + "An error occurred in your fight and the fight was forced to end!");
        } else {
            Bukkit.getPluginManager().callEvent(new RoundStartEvent(this));
            if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                this.plugin.getSpectatorHandler().removeSpectator(player, false);
            }
            player.setHealth(player.getMaxHealth());
            player.setFoodLevel(20);
            player.setFireTicks(0);
            this.kit.giveKit(player);
            if (this.plugin.getBotManager().isModernBotsEnabled()) {
                this.p2 = this.plugin.getBotManager().spawnModernBot(this.difficulty,
                        this.arena.getLoc2(), Collections.singletonList(player.getUniqueId()), this);
            } else {
                this.p2 = this.plugin.getBotManager().spawnLegacyBot(CommonUtil.translateColors(this.plugin
                        .getConfiguration().getString("bot-name").replace("<player>", player.getName())),
                        player.getName(), this.arena.getLoc2(), this,
                        Collections.singletonList(player.getUniqueId()),
                        CitizensNPC.Difficulty.of(this.difficulty));
            }
            if (this.p2 != null && this.p2.getNPC() != null) {
                this.botName = ChatColor.stripColor(this.p2.getNPC().getName());
            }
            this.startCountdown();
            AbstractFight.setCurrentFight(player, this);
            player.updateInventory();
            if (this.bestOf != null && this.bestOf.getRounds() > 1 && this.p2 != null && this.p2.getNPC() != null) {
                this.bestOf.message(player, this.fakeBotUUIDForBestOf, this.p2.getNPC().getName());
            }
            if (this.kit.isBedwars()) {
                this.bed1Broken = this.bed2Broken = false;
            }
            if (this.bestOf != null && this.bestOf.getRounds() > 1) {
                this.resetFightStatisticsForNextRound();
            }
        }
    }

    private void startCountdown() {
        Countdown.startCountdown(this, Arrays.asList(this.p1.getPlayer(), this.p2.getBukkitEntity()),
                this.kit == null || this.kit.isStickSpawn());
    }

    private void sendBotRoundEndTitle(Player player, boolean won) {
        if (this.bestOf == null) {
            return;
        }

        int round = Math.max(1, this.bestOf.getCurrentRound() - 1);
        int rounds = this.bestOf.getRounds();
        int wins = this.bestOf.getWins(player);
        int botWins = this.bestOf.getBotWins(player);
        String opponentName = this.p2 != null && this.p2.getNPC() != null ? this.p2.getNPC().getName() : "Bot";
        Map<String, Object> replacements = MapUtil.mapOf("<round>", round, "<total_rounds>",
                rounds, "<own_wins>", wins, "<opponent_wins>", botWins, "<opponent>", opponentName);
        String titleKey = won ? "round-won-title" : "round-lost-title";
        String subtitleKey = won ? "round-won-subtitle" : "round-lost-subtitle";
        this.plugin.sendTitle(player, titleKey, subtitleKey, replacements);
        SoundManager.playSound(player, won ? "round-win" : "round-loss");
    }

    @Override
    public void handleDeath(Player player) {
        try {
            if (this.ended || this.breaktime && this.bestOf != null) {
                return;
            }
            if (this.bestOf != null) {
                boolean roundResult;
                if (this.bestOf.getRounds() > 1) {
                    boolean matchPoint = this.bestOf.endsNow(player.getUniqueId());
                    Bukkit.getPluginManager().callEvent(new RoundEndEvent(this,
                            matchPoint, this.p2 != null && this.p2.getBukkitEntity() != null
                            ? Collections.singletonList(this.p2.getBukkitEntity()) : Collections.emptyList(),
                            Collections.singletonList(player)));
                    roundResult = this.bestOf.handleWin(this.fakeBotUUIDForBestOf);
                    if (!roundResult) {
                        this.sendBotRoundEndTitle(player, false);
                        this.breaktime = true;
                        this.p2.destroy();
                        this.arena.rollbackArena(this);
                        int ticksBeforeNextRound = BestOf.getTicksBeforeNextRound();
                        if (ticksBeforeNextRound > 3) {
                            this.plugin.getSpectatorHandler().addSpectator(player, this);
                        }
                        Scheduler.runLater(() -> {
                            if (!this.ended && player != null) {
                                this.doStuff(this.p1.getPlayer());
                                this.breaktime = false;
                            }
                        },
                        ticksBeforeNextRound);
                        return;
                    }
                } else {
                    roundResult = this.bestOf.handleWin(this.fakeBotUUIDForBestOf);
                }
                if (!roundResult) {
                    return;
                }
            }
            this.ended = true;
            super.ended = System.currentTimeMillis();
            if (this.p2 != null) {
                Bukkit.getPluginManager().callEvent(new BotDuelEndEvent(this, player,
                        this.p2, this.p2.getNPC() != null ? this.p2.getNPC().getName() : "Unknown Bot",
                        BotDuelEndEvent.WinnerType.BOT));
            } else {
                Bukkit.getPluginManager().callEvent(new BotDuelEndEvent(this,
                        player, null, "Unknown Bot", BotDuelEndEvent.WinnerType.BOT));
            }
            FightInventory fightInventory = new FightInventory(player, this.plugin);
            FightInventory botInventory = null;
            try {
                if (this.p2 != null && this.p2.getBukkitEntity() != null && this.p2.getNPC() != null) {
                    botInventory = new FightInventory(this.p2.getBukkitEntity(), this.p2.getNPC().getName(),
                            this.p2.getBukkitEntity().getInventory(), this.plugin);
                }
            } catch (Exception failure) {
                if (SPDebugger.getDEBUG()) {
                    failure.printStackTrace();
                }
            }
            try {
                if (this.p2 != null) {
                    this.p2.destroy();
                }
            } catch (Exception failure) {
                Bukkit.getLogger().warning("Failed to destroy bot");
                failure.printStackTrace();
            }
            if (botInventory != null) {
                fightInventory.setNextInventory(botInventory);
                botInventory.setNextInventory(fightInventory);
            }
            this.plugin.clear(player, true, true);
            this.arena.setUsing(false, null);
            Map<String, Object> replacements = MapUtil.mapOf("<loser>", player.getName(), "<winner>",
                    this.p2 != null && this.p2.getNPC() != null ? this.p2.getNPC().getName() : "Unknown Bot",
                    "<health>", botInventory == null ? "--" : String.valueOf(botInventory.getHealth()));
            this.plugin.sendMessage(player, "did-not-win", replacements);
            this.plugin.sendTitle(player, "did-not-win-title", "did-not-win-subtitle", replacements);
            SoundManager.playSound(player, "fight-loss");
            if (botInventory != null) {
                FightInventory savedInventory = botInventory;
                Scheduler.runAsync(() -> {
                    FightInventory.duelMessage(this, null, player, this.botName,
                            player.getName(), savedInventory, fightInventory);
                    AbstractFight.setCurrentFight(player, null);
                });
            }
            this.endRecording(fightInventory, botInventory, player.getUniqueId(),
                    this.p2 != null && this.p2.getNPC() != null ? this.p2.getNPC().getUniqueId() : null, player);
            this.p2 = null;
        } catch (Exception failure) {
            failure.printStackTrace();
        }
    }

    @Override
    public void handleBotDeath(Metadatable metadatable) {
        if (!(!this.ended && !this.breaktime)) {
            return;
        }

        final Player player = PlayerUtil.getPlayer(this.getP1());
        if (this.bestOf != null && this.bestOf.getRounds() > 0) {
            boolean matchPoint = this.bestOf.endsNow(this.fakeBotUUIDForBestOf);
            Bukkit.getPluginManager().callEvent(new RoundEndEvent(this, matchPoint,
                    Collections.singletonList(player), this.p2 != null && this.p2.getBukkitEntity() != null
                    ? Collections.singletonList(this.p2.getBukkitEntity()) : Collections.emptyList()));
            boolean roundResult = this.bestOf.handleWin(player.getUniqueId());
            if (!roundResult) {
                this.sendBotRoundEndTitle(player, true);
                this.breaktime = true;
                this.arena.rollbackArena(this);
                if (this.p2 != null) {
                    try {
                        this.p2.destroy();
                    } catch (Exception failure) {
                        Bukkit.getLogger().warning("Failed to destroy bot");
                        failure.printStackTrace();
                    }
                }
                (new BukkitRunnable() {
                    public void run() {
                        if (!BotDuel.this.ended) {
                            BotDuel.this.doStuff(player);
                            BotDuel.this.breaktime = false;
                        }
                    }
                }).runTaskLater(this.plugin, BestOf.getTicksBeforeNextRound());
                return;
            }
        }
        this.ended = true;
        super.ended = System.currentTimeMillis();
        Bukkit.getPluginManager().callEvent(new BotDuelEndEvent(this, player,
                this.p2, player.getName(), BotDuelEndEvent.WinnerType.PLAYER));
        FightInventory fightInventory = null;
        try {
            Player targetPlayer = (Player) metadatable;
            fightInventory =
                    new FightInventory(targetPlayer, this.botName, targetPlayer.getInventory(), this.plugin);
        } catch (Exception failure) {
            if (SPDebugger.getDEBUG()) {
                failure.printStackTrace();
            }
        }
        FightInventory playerInventory = new FightInventory(player, this.plugin);
        if (fightInventory != null && playerInventory != null) {
            fightInventory.setNextInventory(playerInventory);
            playerInventory.setNextInventory(fightInventory);
        }
        Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
            this.arena.setUsing(false, null);
            if (player != null) {
                AbstractFight.setCurrentFight(player, null);
                this.plugin.clear(player, true, true);
            }
        },
        20L * this.plugin.getConfiguration().getInt("wait-before-teleport").intValue());
        Map<String, Object> replacements = MapUtil.mapOf("<winner>", player.getName(), "<loser>",
                this.p2 != null && this.p2.getNPC() != null ? this.p2.getNPC().getName() : "Unknown Bot");
        this.plugin.sendMessage(player, "you-won", replacements);
        this.plugin.sendTitle(player, "you-won-title", "you-won-subtitle", replacements);
        SoundManager.playSound(player, "fight-win");
        if (fightInventory != null) {
            FightInventory savedInventory = fightInventory;
            Scheduler.runAsync(() -> FightInventory.duelMessage(this, player,
                    null, player.getName(), this.botName, playerInventory, savedInventory));
        }
        this.endRecording(fightInventory, playerInventory,
                this.p2 != null && this.p2.getNPC() != null ? this.p2.getNPC().getUniqueId() : null,
                player.getUniqueId(), player);
        if (this.p2 != null) {
            this.p2.destroy();
        }
        this.p2 = null;
    }

    private void endRecording(final FightInventory fightInventory, final FightInventory opponentInventory,
            UUID playerId, UUID opponentId, final Player player) {
        SPDebugger.debug("Recording ending soon: " + this.recorder);
        if (!(this.recorder != null && this.recorder.getRecordedMatch() != null && this.recorder.isRecording())) {
            return;
        }

        (new BukkitRunnable() {
            public void run() {
                SPDebugger.debug("Ending recording");
                ArrayList<FightInventory> participants = new ArrayList<>();
                participants.add(fightInventory);
                participants.add(opponentInventory);
                UUID playerId = BotDuel.this.recorder.stopRecording(participants).getUUID();
                if (!(playerId != null && BotDuel.this.plugin.getConfiguration().getBoolean("kill-cam"))) {
                    return;
                }

                ClickableMessage.sendMessage(player,
                        BotDuel.this.plugin.translateMessageLines(player, "kill-cam", true, null)[0],
                        "/replay " + playerId + " killcam 20");
            }
        }).runTaskLater(this.plugin, 40L);
    }

    @Override
    public void forceEnd(String reason) {
        Player player = this.p1.getPlayer();
        Bukkit.getPluginManager().callEvent(new BotDuelEndEvent(this, player, this.p2, null, null));
        this.arena.setUsing(false, null);
        try {
            if (this.p2 != null) {
                if (this.p2.isLegacy()) {
                    ((CitizensNPC) this.p2).destroy(true);
                } else {
                    this.p2.destroy();
                }
            }
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to destroy bot (forceEnd)");
            failure.printStackTrace();
        }
        if (player != null) {
            if (reason != null) {
                player.sendMessage(reason);
            }
            AbstractFight.setCurrentFight(player, null);
            this.plugin.resetPlayer(player, true, true, true);
        }
        this.p2 = null;
        this.ended = true;
        super.ended = System.currentTimeMillis();
    }

    @Override
    public boolean allowSpectating() {
        return false;
    }

    @Override
    public boolean hasEnded() {
        return this.ended;
    }

    @Override
    public void setArena(Arena arena) {
        this.arena = arena;
    }

    @Override
    public void setBestOf(BestOf bestOf) {
        this.bestOf = bestOf;
    }

    @Override
    public BestOf getBestOf() {
        return this.bestOf;
    }

    @Override
    public boolean isBreakTime() {
        return this.breaktime;
    }

    public String getP1() {
        return this.p1.getName();
    }

    public String getBotName() {
        return this.botName;
    }

    public PracticeBot getP2() {
        return this.p2;
    }

    @Override
    public String difficulty() {
        return this.difficulty;
    }

    @Override
    public CitizensNPC.Difficulty getDifficulty() {
        return CitizensNPC.Difficulty.of(this.difficulty);
    }

    @Override
    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty.toLowerCase(Locale.ENGLISH);
    }

    @Override
    public FightRecorder getRecorder() {
        return this.recorder;
    }

    @Override
    public List<String> getTeammates(Player player) {
        return Collections.singletonList(player.getName());
    }

    @Override
    public List<String> getOpponents(Player player) {
        return Collections.singletonList(this.botName);
    }

    @Override
    public boolean playersAreTeammates(Player firstPlayer, Player secondPlayer) {
        return false;
    }

    @Override
    public Collection<PracticeBot> getBots() {
        return this.p2 != null ? Collections.singletonList(this.p2) : Collections.emptyList();
    }
}
