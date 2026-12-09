package ga.strikepractice.fights.party.partyfights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.events.PartySplitEndEvent;
import ga.strikepractice.events.PartySplitStartEvent;
import ga.strikepractice.events.RoundEndEvent;
import ga.strikepractice.events.RoundStartEvent;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SoundManager;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@APIClass
public class PartySplit extends AbstractFight implements BestOfFight, PartyFight {

    private final StrikePractice plugin;

    private final Party party;

    public final HashSet<String> alive;

    public final HashSet<String> alive2;

    private HashSet<String> team;

    private HashSet<String> team2;

    private boolean ended;

    private BestOf bestOf;

    private boolean breaktime;

    private final UUID team1BestOfId;

    private final UUID team2BestOfId;

    private final Set<String> participants = new LinkedHashSet<>();

    public PartySplit(StrikePractice var1, Party var2, BattleKit var3) {
        this.plugin = var1;
        this.party = var2;
        this.kit = var3;
        int var4 = (int) Math.ceil(var2.getMembersNames().size() / 2.0);
        this.alive = new HashSet<>(var4);
        this.alive2 = new HashSet<>(var4);
        this.team1BestOfId = UUID.randomUUID();
        this.team2BestOfId = UUID.randomUUID();
        if (var3 != null && var3.getBestOf() > 1) {
            this.bestOf = this.createTeamBestOf(var3.getBestOf());
        }
    }

    @Override
    public boolean canStart() {
        if (this.arena == null) {
            this.arena =
                    this.plugin
                            .getArenasManager()
                            .getRandomArenaForKit(
                                    PlayerUtil.getPlayer(this.party.getOwner()), this.kit);
        }
        return this.arena != null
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
        PartySplitStartEvent var1 = new PartySplitStartEvent(this, this.party);
        Bukkit.getPluginManager().callEvent(var1);
        boolean var2 = var1.isCancelled();
        if (!var2) {
            this.setStartedAfterCountdown();
            this.arena.setUsing(true, this);
            this.party.setFight(this);
            if (this.participants.isEmpty()) {
                this.participants.addAll(this.party.getMembersNames());
            }
            if (this.kit != null && this.bestOf == null && this.kit.getBestOf() > 1) {
                this.bestOf = this.createTeamBestOf(this.kit.getBestOf());
            }
            if (this.team == null || this.team2 == null) {
                this.splitTeams();
            }
            this.startRound();
            this.plugin.getFileManager().addFight(this.kit);
        }
    }

    private void initPlayer(Player var1, Location var2, boolean var3) {
        try {
            if (var1.isDead()) {
                var1.spigot().respawn();
            }
            this.plugin.clear(var1, false, false);
            if (!Teleporter.teleport(var1, var2)) {
                this.forceEndDelayed(
                        ChatColor.RED
                                + "An error occurred in your fight and the fight was forced to end!");
                return;
            }
            AbstractFight.setCurrentFight(var1, this);
            this.kit.giveKit(var1);
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                if (var3) {
                    this.plugin.getTagManager().setTagForNames(var1, "team1", this.alive);
                    this.plugin.getTagManager().setTagForNames(var1, "team2", this.alive2);
                } else {
                    this.plugin.getTagManager().setTagForNames(var1, "team1", this.alive2);
                    this.plugin.getTagManager().setTagForNames(var1, "team2", this.alive);
                }
            }
            this.plugin.sendMessage(var1, "fight-start-message.party-split");
            this.kit.sendFightInfo(var1);
        } catch (Exception var5) {
            var5.printStackTrace();
            this.forceEndDelayed("Something went wrong...");
        }
    }

    private void startCountdown() {
        Countdown.startCountdown(
                this, this.getRoundPlayers(), this.kit == null || this.kit.isStickSpawn());
    }

    private void startRound() {
        this.breaktime = false;
        Bukkit.getPluginManager().callEvent(new RoundStartEvent(this));
        this.alive.clear();
        this.alive2.clear();
        if (this.team == null || this.team2 == null) {
            this.splitTeams();
        }
        this.alive.addAll(this.team);
        this.alive2.addAll(this.team2);
        boolean var1 = this.plugin.getTagManager().isColoredTagsEnabled();
        for (String var3 : this.alive) {
            Player var4 = PlayerUtil.getPlayer(var3);
            if (var4 != null) {
                if (this.plugin.getSpectatorHandler().isSpectator(var4)) {
                    this.plugin.getSpectatorHandler().removeSpectator(var4, false);
                }
                this.initPlayer(var4, this.arena.getLoc1(), true, var1);
            }
        }
        for (String var6 : this.alive2) {
            Player var7 = PlayerUtil.getPlayer(var6);
            if (var7 != null) {
                if (this.plugin.getSpectatorHandler().isSpectator(var7)) {
                    this.plugin.getSpectatorHandler().removeSpectator(var7, false);
                }
                this.initPlayer(var7, this.arena.getLoc2(), false, var1);
            }
        }
        this.startCountdown();
        if (this.bestOf != null && this.bestOf.getRounds() > 1) {
            this.resetFightStatisticsForNextRound();
            this.sendRoundMessage();
        }
    }

    @Override
    public void handleDeath(Player var1) {
        if (!this.ended && (!this.breaktime || this.bestOf == null)) {
            Party var2 = Party.getParty(var1);
            HashSet var3;
            HashSet var4;
            HashSet var5;
            HashSet var6;
            if (this.alive.contains(var1.getName())) {
                var3 = this.alive;
                var4 = this.alive2;
                var5 = this.team;
                var6 = this.team2;
            } else {
                if (!this.alive2.contains(var1.getName())) {
                    return;
                }
                var3 = this.alive2;
                var4 = this.alive;
                var5 = this.team2;
                var6 = this.team;
            }
            new FightInventory(var1, this.plugin);
            this.plugin.clear(var1, false, true);
            this.plugin.getSpectatorHandler().addSpectator(var1, this);
            var3.remove(var1.getName());
            int var7 = var3.size();
            for (String var9 : (Iterable<String>) (var5)) {
                Player var10 = PlayerUtil.getPlayer(var9);
                if (var10 != null) {
                    this.plugin.sendMessage(
                            var10,
                            "your-member-died",
                            MapUtil.mapOf("<player>", var1.getName(), "<alive>", var7));
                }
            }
            for (String var14 : (Iterable<String>) (var6)) {
                Player var18 = PlayerUtil.getPlayer(var14);
                if (var18 != null) {
                    this.plugin.sendMessage(
                            var18,
                            "opponent-member-died",
                            MapUtil.mapOf("<player>", var1.getName(), "<alive>", var7));
                }
            }
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                this.plugin.getTagManager().removeFromTeams(var1);
            }
            if (var7 == 0) {
                boolean var13 = var4 == this.alive;
                if (!this.handleRoundOutcome(var13, var1, var4, var3)) {
                    return;
                }
                Bukkit.getPluginManager().callEvent(new PartySplitEndEvent(this, var2, var4, var3));
                this.ended = true;
                super.ended = System.currentTimeMillis();
                for (String var19 : (Iterable<String>) (var4)) {
                    Player var11 = PlayerUtil.getPlayer(var19);
                    if (var11 != null) {
                        new FightInventory(var11, this.plugin);
                        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                            this.plugin.getTagManager().removeFromTeams(var11);
                        }
                    }
                }
                Bukkit.getScheduler()
                        .scheduleSyncDelayedTask(
                                this.plugin,
                                () -> {
                                    if (AbstractFight.getCurrentFight(var1) == this) {
                                        AbstractFight.setCurrentFight(var1, null);
                                    }
                                    for (String var5x : var2.getMembersNames()) {
                                        Player var6x = PlayerUtil.getPlayer(var5x);
                                        if (var6x != null) {
                                            if (this.plugin
                                                    .getSpectatorHandler()
                                                    .isSpectator(var6x)) {
                                                this.plugin
                                                        .getSpectatorHandler()
                                                        .removeSpectator(var6x, true);
                                            }
                                            if (AbstractFight.getCurrentFight(var6x) == this) {
                                                AbstractFight.setCurrentFight(var6x, null);
                                            }
                                        }
                                    }
                                    for (String var8 : (Iterable<String>) (var4)) {
                                        Player var9x = PlayerUtil.getPlayer(var8);
                                        if (var9x != null) {
                                            this.plugin.clear(var9x, true, true);
                                        }
                                    }
                                    if (var2.getFight() == this) {
                                        var2.setFight(null);
                                        var2.setOpponent(null);
                                    }
                                    if (this.arena != null) {
                                        this.arena.setUsing(false, null);
                                    }
                                },
                                20L
                                        * this.plugin
                                                .getConfiguration()
                                                .getInt("wait-before-teleport")
                                                .intValue());
                for (String var20 : (Iterable<String>) (var5)) {
                    Player var22 = Bukkit.getPlayer(var20);
                    if (var22 != null) {
                        this.plugin.sendMessage(var22, "your-team-did-not-win");
                        this.plugin.sendTitle(
                                var22,
                                "your-team-did-not-win-title",
                                "your-team-did-not-win-subtitle");
                        SoundManager.playSound(var22, "fight-loss");
                    }
                }
                for (String var21 : (Iterable<String>) (var6)) {
                    Player var23 = Bukkit.getPlayer(var21);
                    if (var23 != null) {
                        this.plugin.sendMessage(var23, "your-team-won");
                        this.plugin.sendTitle(
                                var23, "your-team-won-title", "your-team-won-subtitle");
                        SoundManager.playSound(var23, "fight-win");
                    }
                }
                Scheduler.runAsync(() -> FightInventory.message(this, var6, var5));
            }
        }
    }

    @Override
    public Party[] getParties() {
        return new Party[] {this.party};
    }

    @Override
    public boolean allowSpectating() {
        return this.plugin.getConfiguration().getBoolean("allow-spectating");
    }

    @Override
    public List<String> getOpponents(Player var1) {
        String var2 = var1.getName();
        return this.getTeam1() != null && this.getTeam2() != null
                ? new ArrayList<>(
                        this.getTeam1().contains(var2) ? this.getTeam2() : this.getTeam1())
                : new ArrayList<>(0);
    }

    @Override
    public List<String> getTeammates(Player var1) {
        String var2 = var1.getName();
        return this.getTeam1() != null && this.getTeam2() != null
                ? new ArrayList<>(
                        this.getTeam1().contains(var2) ? this.getTeam1() : this.getTeam2())
                : new ArrayList<>(0);
    }

    public HashSet<String> getAlive1() {
        return this.alive;
    }

    public HashSet<String> getAlive2() {
        return this.alive2;
    }

    public HashSet<String> getTeam1() {
        return this.team;
    }

    public HashSet<String> getTeam2() {
        return this.team2;
    }

    @Override
    public boolean hasEnded() {
        return this.ended;
    }

    @Override
    public BestOf getBestOf() {
        return this.bestOf;
    }

    @Override
    public void setBestOf(BestOf var1) {
        this.bestOf =
                var1 != null && var1.getRounds() > 1
                        ? this.createTeamBestOf(var1.getRounds())
                        : null;
    }

    @Override
    public boolean isBreakTime() {
        return this.breaktime;
    }

    @Override
    public void forceEnd(String var1) {
        Bukkit.getPluginManager()
                .callEvent(
                        new PartySplitEndEvent(this, this.party, new HashSet<>(), new HashSet<>()));
        for (String var3 : this.party.getMembersNames()) {
            Player var4 = Bukkit.getPlayer(var3);
            if (var4 != null) {
                if (var1 != null) {
                    var4.sendMessage(var1);
                }
                if (AbstractFight.getCurrentFight(var4) == this) {
                    AbstractFight.setCurrentFight(var4, null);
                }
                if (this.plugin.getSpectatorHandler().isSpectator(var4)) {
                    this.plugin.getSpectatorHandler().removeSpectator(var4, true);
                }
                this.plugin.resetPlayer(var4, true, true, true);
                if (this.party.getFight() == this) {
                    this.party.setFight(null);
                }
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(var4);
                }
            }
        }
        if (this.arena != null) {
            this.arena.setUsing(false, null);
        }
        this.ended = true;
        super.ended = System.currentTimeMillis();
    }

    private void splitTeams() {
        ArrayList var1 = new ArrayList<>(this.participants);
        Collections.shuffle(var1);
        HashSet var2 = new HashSet();
        HashSet var3 = new HashSet();
        for (String var5 : (Iterable<String>) (var1)) {
            if (var3.size() > var2.size()) {
                var2.add(var5);
            } else {
                var3.add(var5);
            }
        }
        this.team = var2;
        this.team2 = var3;
    }

    private BestOf createTeamBestOf(int var1) {
        return new BestOf(var1) {

            @Override
            public int getWins(Player var1) {
                UUID var2 = PartySplit.this.getTeamIdFor(var1.getName());
                return var2 == null ? 0 : super.getRoundsWon().getOrDefault(var2, 0);
            }
        };
    }

    private UUID getTeamIdFor(String var1) {
        if (this.team != null && this.team.contains(var1)) {
            return this.team1BestOfId;
        } else {
            return this.team2 != null && this.team2.contains(var1) ? this.team2BestOfId : null;
        }
    }

    private void sendRoundMessage() {
        if (this.bestOf != null && this.bestOf.getRounds() > 1) {
            int var1 = this.bestOf.getRoundsWon().getOrDefault(this.team1BestOfId, 0);
            int var2 = this.bestOf.getRoundsWon().getOrDefault(this.team2BestOfId, 0);
            for (String var4 : this.participants) {
                Player var5 = PlayerUtil.getPlayer(var4);
                if (var5 != null) {
                    boolean var6 = this.team != null && this.team.contains(var4);
                    this.plugin.sendMessage(
                            var5,
                            "best-of-round",
                            MapUtil.mapOf(
                                    "<player1>",
                                    "Your Team",
                                    "<player2>",
                                    "Opponent Team",
                                    "<total_rounds>",
                                    this.bestOf.getRounds(),
                                    "<round>",
                                    this.bestOf.getCurrentRound(),
                                    "<player1_wins>",
                                    var6 ? var1 : var2,
                                    "<player2_wins>",
                                    var6 ? var2 : var1));
                }
            }
        }
    }

    private void sendRoundEndTitles(boolean var1) {
        if (this.bestOf != null) {
            int var2 = Math.max(1, this.bestOf.getCurrentRound() - 1);
            int var3 = this.bestOf.getRounds();
            int var4 = this.bestOf.getRoundsWon().getOrDefault(this.team1BestOfId, 0);
            int var5 = this.bestOf.getRoundsWon().getOrDefault(this.team2BestOfId, 0);
            for (String var7 : this.participants) {
                Player var8 = PlayerUtil.getPlayer(var7);
                if (var8 != null) {
                    boolean var9 = this.team != null && this.team.contains(var7);
                    boolean var10 = var9 == var1;
                    String var11 = var10 ? "round-won-title" : "round-lost-title";
                    String var12 = var10 ? "round-won-subtitle" : "round-lost-subtitle";
                    int var13 = var9 ? var4 : var5;
                    int var14 = var9 ? var5 : var4;
                    this.plugin.sendTitle(
                            var8,
                            var11,
                            var12,
                            MapUtil.mapOf(
                                    "<round>",
                                    var2,
                                    "<total_rounds>",
                                    var3,
                                    "<own_wins>",
                                    var13,
                                    "<opponent_wins>",
                                    var14,
                                    "<opponent>",
                                    "Opponent Team"));
                    SoundManager.playSound(var8, var10 ? "round-win" : "round-loss");
                }
            }
        }
    }

    private boolean handleRoundOutcome(
            boolean var1, Player var2, HashSet<String> var3, HashSet<String> var4) {
        if (this.bestOf != null && this.bestOf.getRounds() > 1) {
            UUID var5 = var1 ? this.team2BestOfId : this.team1BestOfId;
            Collection var6 = this.toPlayers(var3);
            Collection var7 = this.toPlayers(var4);
            boolean var8 = this.bestOf.endsNow(var5);
            Bukkit.getPluginManager().callEvent(new RoundEndEvent(this, var8, var6, var7));
            boolean var9 = this.bestOf.handleWin(var1 ? this.team1BestOfId : this.team2BestOfId);
            if (var9) {
                return true;
            }
            this.sendRoundEndTitles(var1);
            this.breaktime = true;
            this.alive.clear();
            this.alive2.clear();
            this.arena.rollbackArena(this);
            int var10 = BestOf.getTicksBeforeNextRound();
            if (var10 > 3 && var2 != null) {
                this.plugin.getSpectatorHandler().addSpectator(var2, this);
            }
            Scheduler.runLater(
                    () -> {
                        if (!this.hasEnded()) {
                            this.startRound();
                        }
                    },
                    var10);
            return false;
        } else {
            return true;
        }
    }

    private Collection<Player> getRoundPlayers() {
        ArrayList var1 = new ArrayList(this.alive.size() + this.alive2.size());
        var1.addAll(this.toPlayers(this.alive));
        var1.addAll(this.toPlayers(this.alive2));
        return var1;
    }

    private Collection<Player> toPlayers(Collection<String> var1) {
        ArrayList var2 = new ArrayList();
        for (String var4 : var1) {
            Player var5 = PlayerUtil.getPlayer(var4);
            if (var5 != null) {
                var2.add(var5);
            }
        }
        return var2;
    }

    private void initPlayer(Player var1, Location var2, boolean var3, boolean var4) {
        this.initPlayer(var1, var2, var3);
        if (!var4 && this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(var1);
        }
    }

    public UUID getTeam1BestOfId() {
        return this.team1BestOfId;
    }

    public UUID getTeam2BestOfId() {
        return this.team2BestOfId;
    }
}
