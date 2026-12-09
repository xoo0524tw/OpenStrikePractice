package ga.strikepractice.fights.party.partyfights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.events.PartyFFAEndEvent;
import ga.strikepractice.events.PartyFFAStartEvent;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@APIClass
public class PartyFFA extends AbstractFight implements PartyFight {

    private final StrikePractice plugin;

    private final Party party;

    private boolean cancelled;

    private final HashSet<String> alive = new HashSet<>();

    private final Collection<String> players;

    private boolean ended;

    public PartyFFA(StrikePractice var1, Party var2, BattleKit var3) {
        this.plugin = var1;
        this.party = var2;
        this.kit = var3;
        this.players = new HashSet<>(var2.getMembersNames());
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
        PartyFFAStartEvent var1 = new PartyFFAStartEvent(this, this.party);
        Bukkit.getPluginManager().callEvent(var1);
        this.cancelled = var1.isCancelled();
        if (!this.cancelled) {
            this.setStartedAfterCountdown();
            int var2 = this.plugin.getConfiguration().getInt("circle-radius");
            List var3 =
                    LocationUtil.getCircleLocations(
                            this.arena.getCenter(), var2, this.party.getMembersNames().size());
            this.arena.setUsing(true, this);
            this.party.setFight(this);
            for (String var5 : this.party.getMembersNames()) {
                if (var5 != null) {
                    this.alive.add(var5);
                    Player var6 = PlayerUtil.getPlayer(var5);
                    if (var6.isDead()) {
                        var6.spigot().respawn();
                    }
                    this.plugin.clear(var6, false, false);
                    Location var7 = this.arena.getCenter().clone();
                    Location var8 = (Location) var3.get(0);
                    Location var9 = var8.setDirection(var7.subtract(var8).toVector());
                    if (!Teleporter.teleport(var6, var9)) {
                        this.forceEndDelayed(
                                ChatColor.RED
                                        + "An error occurred in your fight and the fight was forced to end!");
                        return;
                    }
                    AbstractFight.setCurrentFight(var6, this);
                    this.kit.giveKit(var6);
                    var3.remove(0);
                    this.plugin.sendMessage(var6, "fight-start-message.party-ffa");
                    this.kit.sendFightInfo(var6);
                    if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                        ArrayList var10 = new ArrayList<>(this.party.getMembersNames());
                        var10.remove(var6.getName());
                        this.plugin.getTagManager().setTagForNames(var6, "team2", var10);
                        this.plugin
                                .getTagManager()
                                .setTagForNames(
                                        var6, "team1", Collections.singletonList(var6.getName()));
                    }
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

    @Override
    public Party[] getParties() {
        return new Party[] {this.party};
    }

    @Override
    public void handleDeath(Player var1) {
        if (this.alive.contains(var1.getName())) {
            this.alive.remove(var1.getName());
            int var2 = this.alive.size();
            new FightInventory(var1, this.plugin);
            for (String var4 : this.party.getMembersNames()) {
                Player var5 = PlayerUtil.getPlayer(var4);
                if (var5 != null) {
                    this.plugin.sendMessage(
                            var5,
                            "ffa-died",
                            MapUtil.mapOf("<player>", var1.getName(), "<alive>", var2 + ""));
                }
            }
            this.plugin.clear(var1, false, true);
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                this.plugin.getTagManager().removeFromTeams(var1);
            }
            AbstractFight.setCurrentFight(var1, null);
            if (var2 == 1) {
                this.ended = true;
                super.ended = System.currentTimeMillis();
                Player var7 = null;
                for (String var12 : this.alive) {
                    var7 = PlayerUtil.getPlayer(var12);
                }
                if (var7 != null) {
                    if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                        this.plugin.getTagManager().removeFromTeams(var7);
                    }
                    Player var9 = var7;
                    new FightInventory(var7, this.plugin);
                    Bukkit.getScheduler()
                            .scheduleSyncDelayedTask(
                                    this.plugin,
                                    () -> {
                                        if (this.arena != null) {
                                            this.arena.setUsing(false, null);
                                        }
                                        if (this.party != null) {
                                            this.party.setFight(null);
                                        }
                                        boolean var2x = this.allowSpectating();
                                        for (String var4x : this.party.getMembersNames()) {
                                            Player var5x = PlayerUtil.getPlayer(var4x);
                                            if (var5x != null) {
                                                if (var2x
                                                        && this.plugin
                                                                .getSpectatorHandler()
                                                                .isSpectator(var5x)) {
                                                    this.plugin
                                                            .getSpectatorHandler()
                                                            .removeSpectator(var5x, true);
                                                }
                                                AbstractFight.setCurrentFight(var5x, null);
                                            }
                                        }
                                        this.plugin.clear(var9, true, true);
                                    },
                                    20L
                                            * this.plugin
                                                    .getConfiguration()
                                                    .getInt("wait-before-teleport")
                                                    .intValue());
                }
                Bukkit.getPluginManager().callEvent(new PartyFFAEndEvent(this, this.party, var7));
                for (String var13 : this.party.getMembersNames()) {
                    Player var6 = PlayerUtil.getPlayer(var13);
                    this.plugin.sendMessage(
                            var6, "ffa-winner", MapUtil.mapOf("<player>", var7.getName()));
                }
                if (this.plugin.getConfiguration().getBoolean("clickable-messages")) {
                    String var11 = var7.getName();
                    Scheduler.runAsync(
                            () -> {
                                ArrayList var2x = new ArrayList<>(this.party.getMembersNames());
                                var2x.remove(var11);
                                FightInventory.message(this, Collections.singleton(var11), var2x);
                            });
                }
            }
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

    public Party getParty() {
        return this.party;
    }

    public HashSet<String> getAlive() {
        return this.alive;
    }

    @Override
    public List<String> getTeammates(Player var1) {
        return Collections.singletonList(var1.getName());
    }

    @Override
    public List<String> getOpponents(Player var1) {
        String var2 = var1.getName();
        return this.party.getMembersNames().stream()
                .filter(var1x -> !var2.equals(var1x))
                .collect(Collectors.toList());
    }

    @Override
    public void forceEnd(String var1) {
        Bukkit.getPluginManager().callEvent(new PartyFFAEndEvent(this, this.party, null));
        if (this.party != null) {
            for (String var3 : this.party.getMembersNames()) {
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
                    this.party.setFight(null);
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
    }

    @Override
    public boolean playersAreOpponents(Player var1, Player var2) {
        return var1 != var2
                && this.players.contains(var1.getName())
                && this.players.contains(var2.getName());
    }

    @Override
    public boolean playersAreTeammates(Player var1, Player var2) {
        return var1 == var2;
    }
}
