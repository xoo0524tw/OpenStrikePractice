package ga.strikepractice.fights.party.partyfights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.events.PartyVsPartyEndEvent;
import ga.strikepractice.events.PartyVsPartyStartEvent;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.requests.PartyVsPartyRequest;
import ga.strikepractice.party.Party;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.stats.Stats;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SoundManager;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@APIClass
public class PartyVsParty extends AbstractFight implements PartyFight {

    private final StrikePractice plugin;

    public Party p1;

    public Party p2;

    private final HashSet<String> partyAlive1;

    private final HashSet<String> partyAlive2;

    private boolean cancelled;

    private boolean ended;

    private boolean queue;

    public PartyVsPartyRequest request;

    public PartyVsParty(StrikePractice var1, Party var2, Party var3, BattleKit var4) {
        this.plugin = var1;
        this.p1 = var2;
        this.p2 = var3;
        this.kit = var4;
        this.partyAlive1 = new HashSet<>(var2.getMembersNames().size());
        this.partyAlive2 = new HashSet<>(var3.getMembersNames().size());
    }

    @Override
    public boolean canStart() {
        if (this.arena == null) {
            this.arena =
                    this.plugin
                            .getArenasManager()
                            .getRandomArenaForKit(this.p1.getOwnerPlayer(), this.kit);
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
    public Party[] getParties() {
        return new Party[] {this.p1, this.p2};
    }

    @Override
    public void start() {
        super.start();
        PartyVsPartyStartEvent var1 = new PartyVsPartyStartEvent(this, this.p1, this.p2);
        Bukkit.getPluginManager().callEvent(var1);
        this.cancelled = var1.isCancelled();
        if (!this.cancelled) {
            this.setStartedAfterCountdown();
            this.arena.setUsing(true, this);
            this.p1.setFight(this);
            this.p2.setFight(this);
            this.p2.setOpponent(this.p1);
            this.p1.setOpponent(this.p2);
            String var2 = this.plugin.getPrefix();
            for (String var4 : this.p1.getMembersNames()) {
                Player var5 = PlayerUtil.getPlayer(var4);
                if (var5 != null) {
                    this.initPlayer(var5, true);
                }
            }
            for (String var7 : this.p2.getMembersNames()) {
                Player var8 = PlayerUtil.getPlayer(var7);
                if (var8 != null) {
                    this.initPlayer(var8, false);
                }
            }
            this.startCountdown();
            this.plugin.getFileManager().addFight(this.kit);
        }
    }

    private void startCountdown() {
        Countdown.startCountdown(
                this, this.getPlayersInFight(), this.kit == null || this.kit.isStickSpawn());
    }

    private void initPlayer(Player var1, boolean var2) {
        this.plugin.clear(var1, false, false);
        if (!Teleporter.teleport(var1, var2 ? this.arena.getLoc1() : this.arena.getLoc2())) {
            this.forceEndDelayed(
                    ChatColor.RED
                            + "An error occurred in your fight and the fight was forced to end!");
        } else {
            AbstractFight.setCurrentFight(var1, this);
            this.kit.giveKit(var1);
            if (var2) {
                this.partyAlive1.add(var1.getName());
            } else {
                this.partyAlive2.add(var1.getName());
            }
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                if (var2) {
                    this.plugin
                            .getTagManager()
                            .setTagForNames(var1, "team1", this.p1.getMembersNames());
                    this.plugin
                            .getTagManager()
                            .setTagForNames(var1, "team2", this.p2.getMembersNames());
                } else {
                    this.plugin
                            .getTagManager()
                            .setTagForNames(var1, "team2", this.p1.getMembersNames());
                    this.plugin
                            .getTagManager()
                            .setTagForNames(var1, "team1", this.p2.getMembersNames());
                }
            }
            this.plugin.sendMessage(var1, "fight-start-message.party-vs-party");
            this.kit.sendFightInfo(var1);
        }
    }

    @Override
    public void handleDeath(Player var1) {
        Party var2 = Party.getParty(var1);
        HashSet var3;
        HashSet var4;
        if (this.partyAlive1.contains(var1.getName())) {
            var3 = this.partyAlive1;
            var4 = this.partyAlive2;
        } else {
            if (!this.partyAlive2.contains(var1.getName())) {
                return;
            }
            var3 = this.partyAlive2;
            var4 = this.partyAlive1;
        }
        new FightInventory(var1, this.plugin);
        this.plugin.clear(var1, false, true);
        this.plugin.getSpectatorHandler().addSpectator(var1, this);
        var3.remove(var1.getName());
        int var5 = var3.size();
        for (String var7 : var2.getMembersNames()) {
            Player var8 = PlayerUtil.getPlayer(var7);
            this.plugin.sendMessage(
                    var8,
                    "your-member-died",
                    MapUtil.mapOf("<player>", var1.getName(), "<alive>", var5));
        }
        Party var11 = var2.getOpponent();
        for (String var17 : var11.getMembersNames()) {
            Player var9 = PlayerUtil.getPlayer(var17);
            this.plugin.sendMessage(
                    var9,
                    "opponent-member-died",
                    MapUtil.mapOf("<player>", var1.getName(), "<alive>", var5));
        }
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(var1);
        }
        if (var5 == 0) {
            this.ended = true;
            super.ended = System.currentTimeMillis();
            Bukkit.getPluginManager().callEvent(new PartyVsPartyEndEvent(this, var11, var2));
            for (String var18 : (Iterable<String>) (var4)) {
                Player var22 = PlayerUtil.getPlayer(var18);
                if (var22 != null) {
                    new FightInventory(var22, this.plugin);
                    if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                        this.plugin.getTagManager().removeFromTeams(var22);
                    }
                }
            }
            Bukkit.getScheduler()
                    .scheduleSyncDelayedTask(
                            this.plugin,
                            () -> {
                                AbstractFight.setCurrentFight(var1, null);
                                for (String var6 : var2.getMembersNames()) {
                                    Player var7x = PlayerUtil.getPlayer(var6);
                                    if (var7x != null) {
                                        if (this.plugin.getSpectatorHandler().isSpectator(var7x)) {
                                            this.plugin
                                                    .getSpectatorHandler()
                                                    .removeSpectator(var7x, true);
                                        }
                                        AbstractFight.setCurrentFight(var7x, null);
                                    }
                                }
                                for (String var10x : var11.getMembersNames()) {
                                    Player var12 = PlayerUtil.getPlayer(var10x);
                                    if (var12 != null) {
                                        if (this.plugin.getSpectatorHandler().isSpectator(var12)) {
                                            this.plugin
                                                    .getSpectatorHandler()
                                                    .removeSpectator(var12, true);
                                        }
                                        AbstractFight.setCurrentFight(var12, null);
                                    }
                                }
                                for (String var11x : (Iterable<String>) (var4)) {
                                    Player var13 = PlayerUtil.getPlayer(var11x);
                                    if (var13 != null) {
                                        this.plugin.clear(var13, true, true);
                                    }
                                }
                                if (var2 != null) {
                                    var2.setFight(null);
                                    var2.setOpponent(null);
                                }
                                if (var11 != null) {
                                    var11.setFight(null);
                                    var11.setOpponent(null);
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
            for (String var19 : var11.getMembersNames()) {
                Player var23 = PlayerUtil.getPlayer(var19);
                if (var23 != null) {
                    UUID var10 = var23.getUniqueId();
                    DefaultPlayerStats.getStats(var10)
                            .setPartyVsPartyWins(
                                    DefaultPlayerStats.getStats(var10).getPartyVsPartyWins() + 1);
                }
            }
            for (String var20 : var2.getMembersNames()) {
                Player var24 = PlayerUtil.getPlayer(var20);
                if (var24 != null) {
                    this.plugin.sendMessage(var24, "your-team-did-not-win");
                    this.plugin.sendTitle(
                            var24, "your-team-did-not-win-title", "your-team-did-not-win-subtitle");
                    SoundManager.playSound(var24, "fight-loss");
                }
            }
            for (String var21 : var11.getMembersNames()) {
                Player var25 = PlayerUtil.getPlayer(var21);
                if (var25 != null) {
                    this.plugin.sendMessage(var25, "your-team-won");
                    this.plugin.sendTitle(var25, "your-team-won-title", "your-team-won-subtitle");
                    SoundManager.playSound(var25, "fight-win");
                }
            }
            Scheduler.runAsync(
                    () -> {
                        FightInventory.message(
                                this, var11.getMembersNames(), var2.getMembersNames());
                        if (this.kit.isElo()) {
                            int var3x = 0;
                            for (Player var5x : var11.getPlayers()) {
                                var3x +=
                                        DefaultPlayerStats.getStats(var5x.getUniqueId())
                                                .getElo(this.kit);
                            }
                            var3x /= var11.getPlayers().size();
                            int var8x = 0;
                            for (Player var6 : var2.getPlayers()) {
                                var8x +=
                                        DefaultPlayerStats.getStats(var6.getUniqueId())
                                                .getElo(this.kit);
                            }
                            var8x /= var2.getPlayers().size();
                            this.doElo(var11, var3x, var2, var8x);
                        }
                    });
        }
    }

    @Override
    public boolean allowSpectating() {
        return this.plugin.getConfiguration().getBoolean("allow-spectating");
    }

    @Override
    public boolean hasEnded() {
        return this.ended;
    }

    public Party getParty1() {
        return this.p1;
    }

    public Party getParty2() {
        return this.p2;
    }

    public HashSet<String> getPartyAlive1() {
        return this.partyAlive1;
    }

    public boolean isQueue() {
        return this.queue;
    }

    public void setQueue(boolean var1) {
        this.queue = var1;
    }

    public HashSet<String> getPartyAlive2() {
        return this.partyAlive2;
    }

    public void forceEnd(Party var1) {
        Bukkit.getPluginManager()
                .callEvent(
                        new PartyVsPartyEndEvent(this, this.p2 == var1 ? this.p1 : this.p2, var1));
        for (String var3 : this.p2.getMembersNames()) {
            Player var4 = PlayerUtil.getPlayer(var3);
            if (var4 != null) {
                if (!var1.getOwner().equals(this.p2.getOwner())) {
                    this.plugin.sendMessage(var4, "your-team-won-disband");
                    this.plugin.sendTitle(var4, "your-team-won-title", "your-team-won-subtitle");
                }
                AbstractFight.setCurrentFight(var4, null);
                if (this.plugin.getSpectatorHandler().isSpectator(var4)) {
                    this.plugin.getSpectatorHandler().removeSpectator(var4, true);
                }
                this.plugin.clear(var4, true, true);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(var4);
                }
            }
        }
        this.p2.setFight(null);
        this.p2.setOpponent(null);
        for (String var6 : this.p1.getMembersNames()) {
            Player var7 = PlayerUtil.getPlayer(var6);
            if (var7 != null) {
                if (!var1.getOwner().equals(this.p1.getOwner())) {
                    this.plugin.sendMessage(var7, "your-team-won-disband");
                    this.plugin.sendTitle(var7, "your-team-won-title", "your-team-won-subtitle");
                }
                AbstractFight.setCurrentFight(var7, null);
                if (this.plugin.getSpectatorHandler().isSpectator(var7)) {
                    this.plugin.getSpectatorHandler().removeSpectator(var7, true);
                }
                this.plugin.clear(var7, true, true);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(var7);
                }
            }
        }
        this.p1.setFight(null);
        this.p1.setOpponent(null);
        if (this.arena != null) {
            this.arena.setUsing(false, null);
        }
    }

    @Override
    public List<String> getTeammates(Player var1) {
        Party var2 = Party.getParty(var1);
        return var2 == null ? Collections.emptyList() : new ArrayList<>(var2.getMembersNames());
    }

    @Override
    public List<String> getOpponents(Player var1) {
        Party var2 = Party.getParty(var1);
        return new ArrayList<>(
                var2 == this.getParty1()
                        ? this.getParty2().getMembersNames()
                        : this.getParty1().getMembersNames());
    }

    @Override
    public void forceEnd(String var1) {
        Bukkit.getPluginManager().callEvent(new PartyVsPartyEndEvent(this, null, null));
        for (String var3 : this.p1.getMembersNames()) {
            Player var4 = PlayerUtil.getPlayer(var3);
            if (var4 != null) {
                if (var1 != null) {
                    var4.sendMessage(var1);
                }
                AbstractFight.setCurrentFight(var4, null);
                if (this.plugin.getSpectatorHandler().isSpectator(var4)) {
                    this.plugin.getSpectatorHandler().removeSpectator(var4, true);
                }
                this.plugin.resetPlayer(var4, true, true, true);
                this.p1.setFight(null);
                this.p1.setOpponent(null);
            }
        }
        for (String var6 : this.p2.getMembersNames()) {
            Player var7 = PlayerUtil.getPlayer(var6);
            if (var7 != null) {
                if (var1 != null) {
                    var7.sendMessage(var1);
                }
                AbstractFight.setCurrentFight(var7, null);
                if (this.plugin.getSpectatorHandler().isSpectator(var7)) {
                    this.plugin.getSpectatorHandler().removeSpectator(var7, true);
                }
                this.plugin.resetPlayer(var7, true, true, true);
                this.p1.setFight(null);
                this.p1.setOpponent(null);
            }
        }
        if (this.arena != null) {
            this.arena.setUsing(false, null);
        }
        this.ended = true;
        super.ended = System.currentTimeMillis();
    }

    private void doElo(Party var1, int var2, Party var3, int var4) {
        int var5 = var2;
        int var6 = var4;
        int var7 = var2;
        int var8 = var4;
        if (var2 > var4) {
            int var9 = var2 - var4;
            if (var9 > 100 && var9 <= 200) {
                var7 = var2 + 4;
                var8 = var4 - 4;
            }
            if (var9 > 200) {
                var7 = var2 + 3;
                var8 = var4 - 3;
            }
            if (var9 > 50 && var9 <= 100) {
                var7 = var2 + 6;
                var8 = var4 - 6;
            }
            if (var9 <= 50) {
                var7 = var2 + 7;
                var8 = var4 - 7;
            }
        }
        if (var2 == var4) {
            var7 = var2 + 8;
            var8 = var4 - 8;
        }
        if (var4 > var2) {
            int var14 = var4 - var2;
            if (var14 > 100 && var14 <= 150) {
                var8 = var4 - 15;
                var7 = var2 + 15;
            }
            if (var14 > 150 && var14 <= 200) {
                var8 = var4 - 17;
                var7 = var2 + 17;
            }
            if (var14 > 200) {
                var8 = var4 - 21;
                var7 = var2 + 21;
            }
            if (var14 > 50 && var14 <= 100) {
                var8 = var4 - 13;
                var7 = var2 + 13;
            }
            if (var14 <= 50) {
                var8 = var4 - 10;
                var7 = var2 + 10;
            }
        }
        int var10 = var7 - var5;
        int var11 = var8 - var6;
        String var12 = var1.getOwner() + "'s party";
        String var13 = var3.getOwner() + "'s party";
        this.sendEloChangeMsg(var3, var5, var6, var7, var8, var10, var11, var12, var13, var8 + "");
        this.sendEloChangeMsg(var1, var5, var6, var7, var7, var10, var11, var12, var13, var8 + "");
    }

    private void sendEloChangeMsg(
            Party var1,
            int var2,
            int var3,
            int var4,
            int var5,
            int var6,
            int var7,
            String var8,
            String var9,
            String var10) {
        boolean var11 = this.plugin.getConfiguration().getBoolean("elo-is-global-elo");
        for (Player var13 : var1.getPlayers()) {
            if (var11) {
                this.plugin.kits.forEach(
                        var2x -> {
                            if (var2x.isElo()) {
                                DefaultPlayerStats.getStats(var13.getUniqueId())
                                        .getPlayerElos()
                                        .put(Stats.eloColumn(var2x), var5);
                            }
                        });
            } else {
                DefaultPlayerStats.getStats(var13.getUniqueId())
                        .getPlayerElos()
                        .put(Stats.eloColumn(this.kit), var5);
            }
            this.plugin.sendMessage(
                    var13,
                    "elo-fight",
                    MapUtil.mapOf(
                            "<player1>",
                            var8,
                            "<player2>",
                            var9,
                            "<elo1>",
                            var4,
                            "<elo2>",
                            var10,
                            "<old1>",
                            var2,
                            "<old2>",
                            var3,
                            "<diff1>",
                            var6,
                            "<diff2>",
                            var7));
        }
    }
}
