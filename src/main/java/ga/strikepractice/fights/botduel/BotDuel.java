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

    public BotDuel(StrikePractice var1, Player var2, BattleKit var3) {
        this.plugin = var1;
        this.p1 = new WrappedPlayer(var2);
        super.kit = var3;
        if (var3 != null) {
            this.bestOf = new BestOf(var3.getBestOf());
            this.fakeBotUUIDForBestOf = UUID.randomUUID();
        }
    }

    @Override
    public boolean canStart() {
        if (super.arena == null) {
            this.arena =
                    this.plugin
                            .getArenasManager()
                            .getRandomArenaForKit(this.p1.getPlayer(), this.kit);
        }
        return this.p1 != null
                && this.arena != null
                && !this.arena.needsRollback()
                && !this.arena.isUsing()
                && this.arena.getLoc1() != null
                && this.arena.getLoc2() != null
                && this.arena.getLoc1().getWorld() != null
                && this.arena
                        .getLoc1()
                        .getWorld()
                        .getName()
                        .equals(this.arena.getLoc2().getWorld().getName());
    }

    @Override
    public void start() {
        super.start();
        Player var1 = this.p1.getPlayer();
        BotDuelStartEvent var2 = new BotDuelStartEvent(this, var1, this.p2);
        Bukkit.getPluginManager().callEvent(var2);
        if (!var2.isCancelled()) {
            this.setStartedAfterCountdown();
            QueueManager.leaveQueue(var1, true);
            if (this.plugin.getSpectatorHandler().isSpectator(var1)) {
                this.plugin.getSpectatorHandler().removeSpectator(var1, false);
            }
            if (var1.isDead()) {
                var1.spigot().respawn();
            }
            this.plugin.clear(var1, false, false);
            this.arena.setUsing(true, this);
            this.doStuff(var1);
            this.plugin.getFileManager().addFight(this.kit);
            if (this.p2 == null) {
                this.forceEndDelayed(
                        ChatColor.RED + "Failed to create bot. The fight has been cancelled.");
            } else {
                this.plugin.sendMessage(
                        var1,
                        "fight-start-message.duel",
                        MapUtil.mapOf("<opponent>", this.p2.getNPC().getName()));
                this.kit.sendFightInfo(var1);
                if (this.recorder == null
                        && this.plugin.getConfiguration().getBoolean("record-all-fights")) {
                    this.recorder =
                            new FightRecorder(
                                    this,
                                    Collections.singletonList(var1.getUniqueId()),
                                    Collections.singletonList(this.p2));
                    Scheduler.runLater(
                            () -> {
                                if (!this.hasEnded()) {
                                    this.recorder.startRecording();
                                }
                            },
                            100L);
                }
            }
        }
    }

    private void doStuff(Player var1) {
        if (!Teleporter.teleport(var1, this.arena.getLoc1())) {
            this.forceEndDelayed(
                    ChatColor.RED
                            + "An error occurred in your fight and the fight was forced to end!");
        } else {
            Bukkit.getPluginManager().callEvent(new RoundStartEvent(this));
            if (this.plugin.getSpectatorHandler().isSpectator(var1)) {
                this.plugin.getSpectatorHandler().removeSpectator(var1, false);
            }
            var1.setHealth(var1.getMaxHealth());
            var1.setFoodLevel(20);
            var1.setFireTicks(0);
            this.kit.giveKit(var1);
            if (this.plugin.getBotManager().isModernBotsEnabled()) {
                this.p2 =
                        this.plugin
                                .getBotManager()
                                .spawnModernBot(
                                        this.difficulty,
                                        this.arena.getLoc2(),
                                        Collections.singletonList(var1.getUniqueId()),
                                        this);
            } else {
                this.p2 =
                        this.plugin
                                .getBotManager()
                                .spawnLegacyBot(
                                        CommonUtil.translateColors(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("bot-name")
                                                        .replace("<player>", var1.getName())),
                                        var1.getName(),
                                        this.arena.getLoc2(),
                                        this,
                                        Collections.singletonList(var1.getUniqueId()),
                                        CitizensNPC.Difficulty.of(this.difficulty));
            }
            if (this.p2 != null && this.p2.getNPC() != null) {
                this.botName = ChatColor.stripColor(this.p2.getNPC().getName());
            }
            this.startCountdown();
            AbstractFight.setCurrentFight(var1, this);
            var1.updateInventory();
            if (this.bestOf != null
                    && this.bestOf.getRounds() > 1
                    && this.p2 != null
                    && this.p2.getNPC() != null) {
                this.bestOf.message(var1, this.fakeBotUUIDForBestOf, this.p2.getNPC().getName());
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
        Countdown.startCountdown(
                this,
                Arrays.asList(this.p1.getPlayer(), this.p2.getBukkitEntity()),
                this.kit == null || this.kit.isStickSpawn());
    }

    private void sendBotRoundEndTitle(Player var1, boolean var2) {
        if (this.bestOf != null) {
            int var3 = Math.max(1, this.bestOf.getCurrentRound() - 1);
            int var4 = this.bestOf.getRounds();
            int var5 = this.bestOf.getWins(var1);
            int var6 = this.bestOf.getBotWins(var1);
            String var7 =
                    this.p2 != null && this.p2.getNPC() != null
                            ? this.p2.getNPC().getName()
                            : "Bot";
            Map var8 =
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
                            var7);
            String var9 = var2 ? "round-won-title" : "round-lost-title";
            String var10 = var2 ? "round-won-subtitle" : "round-lost-subtitle";
            this.plugin.sendTitle(var1, var9, var10, var8);
            SoundManager.playSound(var1, var2 ? "round-win" : "round-loss");
        }
    }

    @Override
    public void handleDeath(Player var1) {
        try {
            if (this.ended || this.breaktime && this.bestOf != null) {
                return;
            }
            if (this.bestOf != null) {
                boolean var2;
                if (this.bestOf.getRounds() > 1) {
                    boolean var3 = this.bestOf.endsNow(var1.getUniqueId());
                    Bukkit.getPluginManager()
                            .callEvent(
                                    new RoundEndEvent(
                                            this,
                                            var3,
                                            this.p2 != null && this.p2.getBukkitEntity() != null
                                                    ? Collections.singletonList(
                                                            this.p2.getBukkitEntity())
                                                    : Collections.emptyList(),
                                            Collections.singletonList(var1)));
                    var2 = this.bestOf.handleWin(this.fakeBotUUIDForBestOf);
                    if (!var2) {
                        this.sendBotRoundEndTitle(var1, false);
                        this.breaktime = true;
                        this.p2.destroy();
                        this.arena.rollbackArena(this);
                        int var4 = BestOf.getTicksBeforeNextRound();
                        if (var4 > 3) {
                            this.plugin.getSpectatorHandler().addSpectator(var1, this);
                        }
                        Scheduler.runLater(
                                () -> {
                                    if (!this.ended && var1 != null) {
                                        this.doStuff(this.p1.getPlayer());
                                        this.breaktime = false;
                                    }
                                },
                                var4);
                        return;
                    }
                } else {
                    var2 = this.bestOf.handleWin(this.fakeBotUUIDForBestOf);
                }
                if (!var2) {
                    return;
                }
            }
            this.ended = true;
            super.ended = System.currentTimeMillis();
            if (this.p2 != null) {
                Bukkit.getPluginManager()
                        .callEvent(
                                new BotDuelEndEvent(
                                        this,
                                        var1,
                                        this.p2,
                                        this.p2.getNPC() != null
                                                ? this.p2.getNPC().getName()
                                                : "Unknown Bot",
                                        BotDuelEndEvent.WinnerType.BOT));
            } else {
                Bukkit.getPluginManager()
                        .callEvent(
                                new BotDuelEndEvent(
                                        this,
                                        var1,
                                        null,
                                        "Unknown Bot",
                                        BotDuelEndEvent.WinnerType.BOT));
            }
            FightInventory var9 = new FightInventory(var1, this.plugin);
            FightInventory var10 = null;
            try {
                if (this.p2 != null
                        && this.p2.getBukkitEntity() != null
                        && this.p2.getNPC() != null) {
                    var10 =
                            new FightInventory(
                                    this.p2.getBukkitEntity(),
                                    this.p2.getNPC().getName(),
                                    this.p2.getBukkitEntity().getInventory(),
                                    this.plugin);
                }
            } catch (Exception var7) {
                if (SPDebugger.getDEBUG()) {
                    var7.printStackTrace();
                }
            }
            try {
                if (this.p2 != null) {
                    this.p2.destroy();
                }
            } catch (Exception var6) {
                Bukkit.getLogger().warning("Failed to destroy bot");
                var6.printStackTrace();
            }
            if (var10 != null) {
                var9.setNextInventory(var10);
                var10.setNextInventory(var9);
            }
            this.plugin.clear(var1, true, true);
            this.arena.setUsing(false, null);
            Map var11 =
                    MapUtil.mapOf(
                            "<loser>",
                            var1.getName(),
                            "<winner>",
                            this.p2 != null && this.p2.getNPC() != null
                                    ? this.p2.getNPC().getName()
                                    : "Unknown Bot",
                            "<health>",
                            var10 == null ? "--" : String.valueOf(var10.getHealth()));
            this.plugin.sendMessage(var1, "did-not-win", var11);
            this.plugin.sendTitle(var1, "did-not-win-title", "did-not-win-subtitle", var11);
            SoundManager.playSound(var1, "fight-loss");
            if (var10 != null) {
                FightInventory var5 = var10;
                Scheduler.runAsync(
                        () -> {
                            FightInventory.duelMessage(
                                    this, null, var1, this.botName, var1.getName(), var5, var9);
                            AbstractFight.setCurrentFight(var1, null);
                        });
            }
            this.endRecording(
                    var9,
                    var10,
                    var1.getUniqueId(),
                    this.p2 != null && this.p2.getNPC() != null
                            ? this.p2.getNPC().getUniqueId()
                            : null,
                    var1);
            this.p2 = null;
        } catch (Exception var8) {
            var8.printStackTrace();
        }
    }

    @Override
    public void handleBotDeath(Metadatable var1) {
        if (!this.ended && !this.breaktime) {
            final Player var2 = PlayerUtil.getPlayer(this.getP1());
            if (this.bestOf != null && this.bestOf.getRounds() > 0) {
                boolean var3 = this.bestOf.endsNow(this.fakeBotUUIDForBestOf);
                Bukkit.getPluginManager()
                        .callEvent(
                                new RoundEndEvent(
                                        this,
                                        var3,
                                        Collections.singletonList(var2),
                                        this.p2 != null && this.p2.getBukkitEntity() != null
                                                ? Collections.singletonList(
                                                        this.p2.getBukkitEntity())
                                                : Collections.emptyList()));
                boolean var4 = this.bestOf.handleWin(var2.getUniqueId());
                if (!var4) {
                    this.sendBotRoundEndTitle(var2, true);
                    this.breaktime = true;
                    this.arena.rollbackArena(this);
                    if (this.p2 != null) {
                        try {
                            this.p2.destroy();
                        } catch (Exception var7) {
                            Bukkit.getLogger().warning("Failed to destroy bot");
                            var7.printStackTrace();
                        }
                    }
                    (new BukkitRunnable() {

                                public void run() {
                                    if (!BotDuel.this.ended) {
                                        BotDuel.this.doStuff(var2);
                                        BotDuel.this.breaktime = false;
                                    }
                                }
                            })
                            .runTaskLater(this.plugin, BestOf.getTicksBeforeNextRound());
                    return;
                }
            }
            this.ended = true;
            super.ended = System.currentTimeMillis();
            Bukkit.getPluginManager()
                    .callEvent(
                            new BotDuelEndEvent(
                                    this,
                                    var2,
                                    this.p2,
                                    var2.getName(),
                                    BotDuelEndEvent.WinnerType.PLAYER));
            FightInventory var9 = null;
            try {
                Player var10 = (Player) var1;
                var9 = new FightInventory(var10, this.botName, var10.getInventory(), this.plugin);
            } catch (Exception var8) {
                if (SPDebugger.getDEBUG()) {
                    var8.printStackTrace();
                }
            }
            FightInventory var11 = new FightInventory(var2, this.plugin);
            if (var9 != null && var11 != null) {
                var9.setNextInventory(var11);
                var11.setNextInventory(var9);
            }
            Bukkit.getScheduler()
                    .scheduleSyncDelayedTask(
                            this.plugin,
                            () -> {
                                this.arena.setUsing(false, null);
                                if (var2 != null) {
                                    AbstractFight.setCurrentFight(var2, null);
                                    this.plugin.clear(var2, true, true);
                                }
                            },
                            20L
                                    * this.plugin
                                            .getConfiguration()
                                            .getInt("wait-before-teleport")
                                            .intValue());
            Map var5 =
                    MapUtil.mapOf(
                            "<winner>",
                            var2.getName(),
                            "<loser>",
                            this.p2 != null && this.p2.getNPC() != null
                                    ? this.p2.getNPC().getName()
                                    : "Unknown Bot");
            this.plugin.sendMessage(var2, "you-won", var5);
            this.plugin.sendTitle(var2, "you-won-title", "you-won-subtitle", var5);
            SoundManager.playSound(var2, "fight-win");
            if (var9 != null) {
                FightInventory var6 = var9;
                Scheduler.runAsync(
                        () ->
                                FightInventory.duelMessage(
                                        this,
                                        var2,
                                        null,
                                        var2.getName(),
                                        this.botName,
                                        var11,
                                        var6));
            }
            this.endRecording(
                    var9,
                    var11,
                    this.p2 != null && this.p2.getNPC() != null
                            ? this.p2.getNPC().getUniqueId()
                            : null,
                    var2.getUniqueId(),
                    var2);
            if (this.p2 != null) {
                this.p2.destroy();
            }
            this.p2 = null;
        }
    }

    private void endRecording(
            final FightInventory var1,
            final FightInventory var2,
            UUID var3,
            UUID var4,
            final Player var5) {
        SPDebugger.debug("Recording ending soon: " + this.recorder);
        if (this.recorder != null
                && this.recorder.getRecordedMatch() != null
                && this.recorder.isRecording()) {
            (new BukkitRunnable() {

                        public void run() {
                            SPDebugger.debug("Ending recording");
                            ArrayList var1x = new ArrayList();
                            var1x.add(var1);
                            var1x.add(var2);
                            UUID var2x = BotDuel.this.recorder.stopRecording(var1x).getUUID();
                            if (var2x != null
                                    && BotDuel.this
                                            .plugin
                                            .getConfiguration()
                                            .getBoolean("kill-cam")) {
                                ClickableMessage.sendMessage(
                                        var5,
                                        BotDuel.this
                                                .plugin
                                                .translateMessageLines(
                                                        var5, "kill-cam", true, null)[0],
                                        "/replay " + var2x + " killcam 20");
                            }
                        }
                    })
                    .runTaskLater(this.plugin, 40L);
        }
    }

    @Override
    public void forceEnd(String var1) {
        Player var2 = this.p1.getPlayer();
        Bukkit.getPluginManager().callEvent(new BotDuelEndEvent(this, var2, this.p2, null, null));
        this.arena.setUsing(false, null);
        try {
            if (this.p2 != null) {
                if (this.p2.isLegacy()) {
                    ((CitizensNPC) this.p2).destroy(true);
                } else {
                    this.p2.destroy();
                }
            }
        } catch (Exception var4) {
            Bukkit.getLogger().warning("Failed to destroy bot (forceEnd)");
            var4.printStackTrace();
        }
        if (var2 != null) {
            if (var1 != null) {
                var2.sendMessage(var1);
            }
            AbstractFight.setCurrentFight(var2, null);
            this.plugin.resetPlayer(var2, true, true, true);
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
    public void setArena(Arena var1) {
        this.arena = var1;
    }

    @Override
    public void setBestOf(BestOf var1) {
        this.bestOf = var1;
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
    public void setDifficulty(String var1) {
        this.difficulty = var1.toLowerCase(Locale.ENGLISH);
    }

    @Override
    public FightRecorder getRecorder() {
        return this.recorder;
    }

    @Override
    public List<String> getTeammates(Player var1) {
        return Collections.singletonList(var1.getName());
    }

    @Override
    public List<String> getOpponents(Player var1) {
        return Collections.singletonList(this.botName);
    }

    @Override
    public boolean playersAreTeammates(Player var1, Player var2) {
        return false;
    }

    @Override
    public Collection<PracticeBot> getBots() {
        return this.p2 != null ? Collections.singletonList(this.p2) : Collections.emptyList();
    }
}
