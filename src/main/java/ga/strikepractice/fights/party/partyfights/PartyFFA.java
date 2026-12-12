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

    public PartyFFA(StrikePractice plugin, Party party, BattleKit kit) {
        this.plugin = plugin;
        this.party = party;
        this.kit = kit;
        this.players = new HashSet<>(party.getMembersNames());
    }

    @Override
    public boolean canStart() {
        if (this.arena == null) {
            this.arena = this.plugin.getArenasManager()
                    .getRandomArenaForKit(PlayerUtil.getPlayer(this.party.getOwner()), this.kit);
        }
        return this.arena != null && !this.arena.needsRollback() && !this.arena.isUsing()
                && this.arena.getLoc1() != null && this.arena.getLoc2() != null
                && this.arena.getLoc1().getWorld() != null && this.arena.getLoc1()
                .getWorld().getName().equals(this.arena.getLoc2().getWorld().getName());
    }

    @Override
    public void start() {
        super.start();
        PartyFFAStartEvent event = new PartyFFAStartEvent(this, this.party);
        Bukkit.getPluginManager().callEvent(event);
        this.cancelled = event.isCancelled();
        if (this.cancelled) {
            return;
        }

        this.setStartedAfterCountdown();
        int circleRadius = this.plugin.getConfiguration().getInt("circle-radius");
        List<Location> circleLocations = LocationUtil.getCircleLocations(
                this.arena.getCenter(), circleRadius, this.party.getMembersNames().size());
        this.arena.setUsing(true, this);
        this.party.setFight(this);
        for (String playerName : this.party.getMembersNames()) {
            if (playerName != null) {
                this.alive.add(playerName);
                Player player = PlayerUtil.getPlayer(playerName);
                if (player.isDead()) {
                    player.spigot().respawn();
                }
                this.plugin.clear(player, false, false);
                Location center = this.arena.getCenter().clone();
                Location location = circleLocations.get(0);
                Location targetLocation = location.setDirection(center.subtract(location).toVector());
                if (!Teleporter.teleport(player, targetLocation)) {
                    this.forceEndDelayed(ChatColor.RED
                            + "An error occurred in your fight and the fight was forced to end!");
                    return;
                }
                AbstractFight.setCurrentFight(player, this);
                this.kit.giveKit(player);
                circleLocations.remove(0);
                this.plugin.sendMessage(player, "fight-start-message.party-ffa");
                this.kit.sendFightInfo(player);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    ArrayList<String> opponents = new ArrayList<>(this.party.getMembersNames());
                    opponents.remove(player.getName());
                    this.plugin.getTagManager().setTagForNames(player, "team2", opponents);
                    this.plugin.getTagManager()
                            .setTagForNames(player, "team1", Collections.singletonList(player.getName()));
                }
            }
        }
        this.startCountdown();
        this.plugin.getFileManager().addFight(this.kit);
    }

    private void startCountdown() {
        Countdown.startCountdown(this, this.getPlayersInFight(), this.kit == null || this.kit.isStickSpawn());
    }

    @Override
    public Party[] getParties() {
        return new Party[] {this.party};
    }

    @Override
    public void handleDeath(Player player) {
        if (!this.alive.contains(player.getName())) {
            return;
        }

        this.alive.remove(player.getName());
        int size = this.alive.size();
        new FightInventory(player, this.plugin);
        for (String playerName : this.party.getMembersNames()) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "ffa-died",
                        MapUtil.mapOf("<player>", player.getName(), "<alive>", size + ""));
            }
        }
        this.plugin.clear(player, false, true);
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(player);
        }
        AbstractFight.setCurrentFight(player, null);
        if (size != 1) {
            return;
        }

        this.ended = true;
        super.ended = System.currentTimeMillis();
        Player targetPlayer = null;
        for (String playerName : this.alive) {
            targetPlayer = PlayerUtil.getPlayer(playerName);
        }
        if (targetPlayer != null) {
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                this.plugin.getTagManager().removeFromTeams(targetPlayer);
            }
            Player otherPlayer = targetPlayer;
            new FightInventory(targetPlayer, this.plugin);
            Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
                if (this.arena != null) {
                    this.arena.setUsing(false, null);
                }
                if (this.party != null) {
                    this.party.setFight(null);
                }
                boolean allowSpectating = this.allowSpectating();
                for (String playerName : this.party.getMembersNames()) {
                    Player participant = PlayerUtil.getPlayer(playerName);
                    if (participant != null) {
                        if (allowSpectating && this.plugin.getSpectatorHandler().isSpectator(participant)) {
                            this.plugin.getSpectatorHandler().removeSpectator(participant, true);
                        }
                        AbstractFight.setCurrentFight(participant, null);
                    }
                }
                this.plugin.clear(otherPlayer, true, true);
            },
            20L * this.plugin.getConfiguration().getInt("wait-before-teleport").intValue());
        }
        Bukkit.getPluginManager().callEvent(new PartyFFAEndEvent(this, this.party, targetPlayer));
        for (String playerName : this.party.getMembersNames()) {
            Player otherPlayer = PlayerUtil.getPlayer(playerName);
            this.plugin.sendMessage(otherPlayer, "ffa-winner", MapUtil.mapOf("<player>", targetPlayer.getName()));
        }
        if (!this.plugin.getConfiguration().getBoolean("clickable-messages")) {
            return;
        }

        String name = targetPlayer.getName();
        Scheduler.runAsync(() -> {
            ArrayList<String> losers = new ArrayList<>(this.party.getMembersNames());
            losers.remove(name);
            FightInventory.message(this, Collections.singleton(name), losers);
        });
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
    public List<String> getTeammates(Player player) {
        return Collections.singletonList(player.getName());
    }

    @Override
    public List<String> getOpponents(Player player) {
        String name = player.getName();
        return this.party.getMembersNames().stream().filter(candidateName -> !name.equals(candidateName))
                .collect(Collectors.toList());
    }

    @Override
    public void forceEnd(String reason) {
        Bukkit.getPluginManager().callEvent(new PartyFFAEndEvent(this, this.party, null));
        if (this.party == null) {
            return;
        }

        for (String playerName : this.party.getMembersNames()) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                if (reason != null) {
                    player.sendMessage(reason);
                }
                AbstractFight.setCurrentFight(player, null);
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    this.plugin.getSpectatorHandler().removeSpectator(player, true);
                }
                this.plugin.resetPlayer(player, true, true, true);
                this.party.setFight(null);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(player);
                }
            }
        }
        if (this.arena != null) {
            this.arena.setUsing(false, null);
        }
        this.ended = true;
        super.ended = System.currentTimeMillis();
    }

    @Override
    public boolean playersAreOpponents(Player firstPlayer, Player secondPlayer) {
        return firstPlayer != secondPlayer && this.players.contains(firstPlayer.getName())
                && this.players.contains(secondPlayer.getName());
    }

    @Override
    public boolean playersAreTeammates(Player firstPlayer, Player secondPlayer) {
        return firstPlayer == secondPlayer;
    }
}
