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

    public PartySplit(StrikePractice plugin, Party party, BattleKit kit) {
        this.plugin = plugin;
        this.party = party;
        this.kit = kit;
        int teamSize = (int) Math.ceil(party.getMembersNames().size() / 2.0);
        this.alive = new HashSet<>(teamSize);
        this.alive2 = new HashSet<>(teamSize);
        this.team1BestOfId = UUID.randomUUID();
        this.team2BestOfId = UUID.randomUUID();
        if (kit != null && kit.getBestOf() > 1) {
            this.bestOf = this.createTeamBestOf(kit.getBestOf());
        }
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
        PartySplitStartEvent event = new PartySplitStartEvent(this, this.party);
        Bukkit.getPluginManager().callEvent(event);
        boolean isCancelled = event.isCancelled();
        if (isCancelled) {
            return;
        }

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

    private void initPlayer(Player player, Location location, boolean firstTeam) {
        try {
            if (player.isDead()) {
                player.spigot().respawn();
            }
            this.plugin.clear(player, false, false);
            if (!Teleporter.teleport(player, location)) {
                this.forceEndDelayed(ChatColor.RED
                        + "An error occurred in your fight and the fight was forced to end!");
                return;
            }
            AbstractFight.setCurrentFight(player, this);
            this.kit.giveKit(player);
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                if (firstTeam) {
                    this.plugin.getTagManager().setTagForNames(player, "team1", this.alive);
                    this.plugin.getTagManager().setTagForNames(player, "team2", this.alive2);
                } else {
                    this.plugin.getTagManager().setTagForNames(player, "team1", this.alive2);
                    this.plugin.getTagManager().setTagForNames(player, "team2", this.alive);
                }
            }
            this.plugin.sendMessage(player, "fight-start-message.party-split");
            this.kit.sendFightInfo(player);
        } catch (Exception failure) {
            failure.printStackTrace();
            this.forceEndDelayed("Something went wrong...");
        }
    }

    private void startCountdown() {
        Countdown.startCountdown(this, this.getRoundPlayers(), this.kit == null || this.kit.isStickSpawn());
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
        boolean isColoredTagsEnabled = this.plugin.getTagManager().isColoredTagsEnabled();
        for (String playerName : this.alive) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    this.plugin.getSpectatorHandler().removeSpectator(player, false);
                }
                this.initPlayer(player, this.arena.getLoc1(), true, isColoredTagsEnabled);
            }
        }
        for (String playerName : this.alive2) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    this.plugin.getSpectatorHandler().removeSpectator(player, false);
                }
                this.initPlayer(player, this.arena.getLoc2(), false, isColoredTagsEnabled);
            }
        }
        this.startCountdown();
        if (this.bestOf != null && this.bestOf.getRounds() > 1) {
            this.resetFightStatisticsForNextRound();
            this.sendRoundMessage();
        }
    }

    @Override
    public void handleDeath(Player player) {
        if (!(!this.ended && (!this.breaktime || this.bestOf == null))) {
            return;
        }

        Party party = Party.getParty(player);
        HashSet<String> losers;
        HashSet<String> winners;
        HashSet<String> loserNames;
        HashSet<String> winnerNames;
        if (this.alive.contains(player.getName())) {
            losers = this.alive;
            winners = this.alive2;
            loserNames = this.team;
            winnerNames = this.team2;
        } else {
            if (!this.alive2.contains(player.getName())) {
                return;
            }
            losers = this.alive2;
            winners = this.alive;
            loserNames = this.team2;
            winnerNames = this.team;
        }
        new FightInventory(player, this.plugin);
        this.plugin.clear(player, false, true);
        this.plugin.getSpectatorHandler().addSpectator(player, this);
        losers.remove(player.getName());
        int size = losers.size();
        for (String playerName : (Iterable<String>) (loserNames)) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "your-member-died",
                        MapUtil.mapOf("<player>", player.getName(), "<alive>", size));
            }
        }
        for (String playerName : (Iterable<String>) (winnerNames)) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "opponent-member-died",
                        MapUtil.mapOf("<player>", player.getName(), "<alive>", size));
            }
        }
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(player);
        }
        if (size != 0) {
            return;
        }

        boolean firstTeam = winners == this.alive;
        if (!this.handleRoundOutcome(firstTeam, player, winners, losers)) {
            return;
        }
        Bukkit.getPluginManager().callEvent(new PartySplitEndEvent(this, party, winners, losers));
        this.ended = true;
        super.ended = System.currentTimeMillis();
        for (String playerName : (Iterable<String>) (winners)) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                new FightInventory(targetPlayer, this.plugin);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(targetPlayer);
                }
            }
        }
        Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
            if (AbstractFight.getCurrentFight(player) == this) {
                AbstractFight.setCurrentFight(player, null);
            }
            for (String playerName : party.getMembersNames()) {
                Player targetPlayer = PlayerUtil.getPlayer(playerName);
                if (targetPlayer != null) {
                    if (this.plugin.getSpectatorHandler().isSpectator(targetPlayer)) {
                        this.plugin.getSpectatorHandler().removeSpectator(targetPlayer, true);
                    }
                    if (AbstractFight.getCurrentFight(targetPlayer) == this) {
                        AbstractFight.setCurrentFight(targetPlayer, null);
                    }
                }
            }
            for (String playerName : (Iterable<String>) (winners)) {
                Player targetPlayer = PlayerUtil.getPlayer(playerName);
                if (targetPlayer != null) {
                    this.plugin.clear(targetPlayer, true, true);
                }
            }
            if (party.getFight() == this) {
                party.setFight(null);
                party.setOpponent(null);
            }
            if (this.arena != null) {
                this.arena.setUsing(false, null);
            }
        },
        20L * this.plugin.getConfiguration().getInt("wait-before-teleport").intValue());
        for (String playerName : (Iterable<String>) (loserNames)) {
            Player targetPlayer = Bukkit.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "your-team-did-not-win");
                this.plugin.sendTitle(targetPlayer, "your-team-did-not-win-title",
                        "your-team-did-not-win-subtitle");
                SoundManager.playSound(targetPlayer, "fight-loss");
            }
        }
        for (String playerName : (Iterable<String>) (winnerNames)) {
            Player targetPlayer = Bukkit.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "your-team-won");
                this.plugin.sendTitle(targetPlayer, "your-team-won-title", "your-team-won-subtitle");
                SoundManager.playSound(targetPlayer, "fight-win");
            }
        }
        Scheduler.runAsync(() -> FightInventory.message(this, winnerNames, loserNames));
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
    public List<String> getOpponents(Player player) {
        String name = player.getName();
        return this.getTeam1() != null && this.getTeam2() != null ? new ArrayList<>(
                this.getTeam1().contains(name) ? this.getTeam2() : this.getTeam1()) : new ArrayList<>(0);
    }

    @Override
    public List<String> getTeammates(Player player) {
        String name = player.getName();
        return this.getTeam1() != null && this.getTeam2() != null ? new ArrayList<>(
                this.getTeam1().contains(name) ? this.getTeam1() : this.getTeam2()) : new ArrayList<>(0);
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
    public void setBestOf(BestOf bestOf) {
        this.bestOf = bestOf != null && bestOf.getRounds() > 1 ? this.createTeamBestOf(bestOf.getRounds()) : null;
    }

    @Override
    public boolean isBreakTime() {
        return this.breaktime;
    }

    @Override
    public void forceEnd(String reason) {
        Bukkit.getPluginManager()
                .callEvent(new PartySplitEndEvent(this, this.party, new HashSet<>(), new HashSet<>()));
        for (String playerName : this.party.getMembersNames()) {
            Player player = Bukkit.getPlayer(playerName);
            if (player != null) {
                if (reason != null) {
                    player.sendMessage(reason);
                }
                if (AbstractFight.getCurrentFight(player) == this) {
                    AbstractFight.setCurrentFight(player, null);
                }
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    this.plugin.getSpectatorHandler().removeSpectator(player, true);
                }
                this.plugin.resetPlayer(player, true, true, true);
                if (this.party.getFight() == this) {
                    this.party.setFight(null);
                }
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

    private void splitTeams() {
        ArrayList<String> members = new ArrayList<>(this.participants);
        Collections.shuffle(members);
        HashSet<String> team = new HashSet<>();
        HashSet<String> secondTeam = new HashSet<>();
        for (String playerName : (Iterable<String>) (members)) {
            if (secondTeam.size() > team.size()) {
                team.add(playerName);
            } else {
                secondTeam.add(playerName);
            }
        }
        this.team = team;
        this.team2 = secondTeam;
    }

    private BestOf createTeamBestOf(int bestOf) {
        return new BestOf(bestOf) {
            @Override
            public int getWins(Player player) {
                UUID playerId = PartySplit.this.getTeamIdFor(player.getName());
                return playerId == null ? 0 : super.getRoundsWon().getOrDefault(playerId, 0);
            }
        };
    }

    private UUID getTeamIdFor(String playerName) {
        if (this.team != null && this.team.contains(playerName)) {
            return this.team1BestOfId;
        }
        return this.team2 != null && this.team2.contains(playerName) ? this.team2BestOfId : null;
    }

    private void sendRoundMessage() {
        if (!(this.bestOf != null && this.bestOf.getRounds() > 1)) {
            return;
        }

        int firstTeamWins = this.bestOf.getRoundsWon().getOrDefault(this.team1BestOfId, 0);
        int secondTeamWins = this.bestOf.getRoundsWon().getOrDefault(this.team2BestOfId, 0);
        for (String playerName : this.participants) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                boolean firstTeam = this.team != null && this.team.contains(playerName);
                this.plugin.sendMessage(player, "best-of-round", MapUtil.mapOf("<player1>",
                        "Your Team", "<player2>", "Opponent Team", "<total_rounds>",
                        this.bestOf.getRounds(), "<round>", this.bestOf.getCurrentRound(), "<player1_wins>",
                        firstTeam ? firstTeamWins : secondTeamWins, "<player2_wins>",
                        firstTeam ? secondTeamWins : firstTeamWins));
            }
        }
    }

    private void sendRoundEndTitles(boolean firstTeamLost) {
        if (this.bestOf == null) {
            return;
        }

        int round = Math.max(1, this.bestOf.getCurrentRound() - 1);
        int rounds = this.bestOf.getRounds();
        int firstTeamWins = this.bestOf.getRoundsWon().getOrDefault(this.team1BestOfId, 0);
        int secondTeamWins = this.bestOf.getRoundsWon().getOrDefault(this.team2BestOfId, 0);
        for (String playerName : this.participants) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                boolean firstTeam = this.team != null && this.team.contains(playerName);
                boolean won = firstTeam == firstTeamLost;
                String titleKey = won ? "round-won-title" : "round-lost-title";
                String subtitleKey = won ? "round-won-subtitle" : "round-lost-subtitle";
                int ownWins = firstTeam ? firstTeamWins : secondTeamWins;
                int opposingWins = firstTeam ? secondTeamWins : firstTeamWins;
                this.plugin.sendTitle(player, titleKey, subtitleKey, MapUtil.mapOf("<round>", round,
                        "<total_rounds>", rounds, "<own_wins>", ownWins, "<opponent_wins>", opposingWins,
                        "<opponent>", "Opponent Team"));
                SoundManager.playSound(player, won ? "round-win" : "round-loss");
            }
        }
    }

    private boolean handleRoundOutcome(boolean firstTeamLost, Player player,
            HashSet<String> winnerNames, HashSet<String> loserNames) {
        if (!(this.bestOf != null && this.bestOf.getRounds() > 1)) {
            return true;
        }

        UUID winningTeamId = firstTeamLost ? this.team2BestOfId : this.team1BestOfId;
        Collection<Player> winners = this.toPlayers(winnerNames);
        Collection<Player> losers = this.toPlayers(loserNames);
        boolean matchPoint = this.bestOf.endsNow(winningTeamId);
        Bukkit.getPluginManager().callEvent(new RoundEndEvent(this, matchPoint, winners, losers));
        boolean roundResult = this.bestOf.handleWin(firstTeamLost ? this.team1BestOfId : this.team2BestOfId);
        if (roundResult) {
            return true;
        }
        this.sendRoundEndTitles(firstTeamLost);
        this.breaktime = true;
        this.alive.clear();
        this.alive2.clear();
        this.arena.rollbackArena(this);
        int ticksBeforeNextRound = BestOf.getTicksBeforeNextRound();
        if (ticksBeforeNextRound > 3 && player != null) {
            this.plugin.getSpectatorHandler().addSpectator(player, this);
        }
        Scheduler.runLater(() -> {
            if (!this.hasEnded()) {
                this.startRound();
            }
        },
        ticksBeforeNextRound);
        return false;
    }

    private Collection<Player> getRoundPlayers() {
        ArrayList<Player> roundPlayers = new ArrayList<>(this.alive.size() + this.alive2.size());
        roundPlayers.addAll(this.toPlayers(this.alive));
        roundPlayers.addAll(this.toPlayers(this.alive2));
        return roundPlayers;
    }

    private Collection<Player> toPlayers(Collection<String> playerNames) {
        ArrayList<Player> players = new ArrayList<>();
        for (String playerName : playerNames) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                players.add(player);
            }
        }
        return players;
    }

    private void initPlayer(Player player, Location location, boolean firstTeam, boolean skipTeamTags) {
        this.initPlayer(player, location, firstTeam);
        if (!skipTeamTags && this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(player);
        }
    }

    public UUID getTeam1BestOfId() {
        return this.team1BestOfId;
    }

    public UUID getTeam2BestOfId() {
        return this.team2BestOfId;
    }
}
