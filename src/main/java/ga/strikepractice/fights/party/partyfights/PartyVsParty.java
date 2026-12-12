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

    public PartyVsParty(StrikePractice plugin, Party p1, Party p2, BattleKit kit) {
        this.plugin = plugin;
        this.p1 = p1;
        this.p2 = p2;
        this.kit = kit;
        this.partyAlive1 = new HashSet<>(p1.getMembersNames().size());
        this.partyAlive2 = new HashSet<>(p2.getMembersNames().size());
    }

    @Override
    public boolean canStart() {
        if (this.arena == null) {
            this.arena = this.plugin.getArenasManager().getRandomArenaForKit(this.p1.getOwnerPlayer(), this.kit);
        }
        return this.arena != null && !this.arena.needsRollback() && !this.arena.isUsing()
                && this.arena.getLoc1() != null && this.arena.getLoc2() != null
                && this.arena.getLoc1().getWorld() != null && this.arena.getLoc1()
                .getWorld().getName().equals(this.arena.getLoc2().getWorld().getName());
    }

    @Override
    public Party[] getParties() {
        return new Party[] {this.p1, this.p2};
    }

    @Override
    public void start() {
        super.start();
        PartyVsPartyStartEvent event = new PartyVsPartyStartEvent(this, this.p1, this.p2);
        Bukkit.getPluginManager().callEvent(event);
        this.cancelled = event.isCancelled();
        if (this.cancelled) {
            return;
        }

        this.setStartedAfterCountdown();
        this.arena.setUsing(true, this);
        this.p1.setFight(this);
        this.p2.setFight(this);
        this.p2.setOpponent(this.p1);
        this.p1.setOpponent(this.p2);
        String prefix = this.plugin.getPrefix();
        for (String playerName : this.p1.getMembersNames()) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                this.initPlayer(player, true);
            }
        }
        for (String playerName : this.p2.getMembersNames()) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                this.initPlayer(player, false);
            }
        }
        this.startCountdown();
        this.plugin.getFileManager().addFight(this.kit);
    }

    private void startCountdown() {
        Countdown.startCountdown(this, this.getPlayersInFight(), this.kit == null || this.kit.isStickSpawn());
    }

    private void initPlayer(Player player, boolean firstTeam) {
        this.plugin.clear(player, false, false);
        if (!Teleporter.teleport(player, firstTeam ? this.arena.getLoc1() : this.arena.getLoc2())) {
            this.forceEndDelayed(ChatColor.RED
                    + "An error occurred in your fight and the fight was forced to end!");
        } else {
            AbstractFight.setCurrentFight(player, this);
            this.kit.giveKit(player);
            if (firstTeam) {
                this.partyAlive1.add(player.getName());
            } else {
                this.partyAlive2.add(player.getName());
            }
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                if (firstTeam) {
                    this.plugin.getTagManager().setTagForNames(player, "team1", this.p1.getMembersNames());
                    this.plugin.getTagManager().setTagForNames(player, "team2", this.p2.getMembersNames());
                } else {
                    this.plugin.getTagManager().setTagForNames(player, "team2", this.p1.getMembersNames());
                    this.plugin.getTagManager().setTagForNames(player, "team1", this.p2.getMembersNames());
                }
            }
            this.plugin.sendMessage(player, "fight-start-message.party-vs-party");
            this.kit.sendFightInfo(player);
        }
    }

    @Override
    public void handleDeath(Player player) {
        Party party = Party.getParty(player);
        HashSet ownTeam;
        HashSet opposingTeam;
        if (this.partyAlive1.contains(player.getName())) {
            ownTeam = this.partyAlive1;
            opposingTeam = this.partyAlive2;
        } else {
            if (!this.partyAlive2.contains(player.getName())) {
                return;
            }
            ownTeam = this.partyAlive2;
            opposingTeam = this.partyAlive1;
        }
        new FightInventory(player, this.plugin);
        this.plugin.clear(player, false, true);
        this.plugin.getSpectatorHandler().addSpectator(player, this);
        ownTeam.remove(player.getName());
        int size = ownTeam.size();
        for (String playerName : party.getMembersNames()) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            this.plugin.sendMessage(targetPlayer, "your-member-died",
                    MapUtil.mapOf("<player>", player.getName(), "<alive>", size));
        }
        Party otherParty = party.getOpponent();
        for (String playerName : otherParty.getMembersNames()) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            this.plugin.sendMessage(targetPlayer, "opponent-member-died",
                    MapUtil.mapOf("<player>", player.getName(), "<alive>", size));
        }
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(player);
        }
        if (size != 0) {
            return;
        }

        this.ended = true;
        super.ended = System.currentTimeMillis();
        Bukkit.getPluginManager().callEvent(new PartyVsPartyEndEvent(this, otherParty, party));
        for (String playerName : (Iterable<String>) (opposingTeam)) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                new FightInventory(targetPlayer, this.plugin);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(targetPlayer);
                }
            }
        }
        Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
            AbstractFight.setCurrentFight(player, null);
            for (String playerName : party.getMembersNames()) {
                Player targetPlayer = PlayerUtil.getPlayer(playerName);
                if (targetPlayer != null) {
                    if (this.plugin.getSpectatorHandler().isSpectator(targetPlayer)) {
                        this.plugin.getSpectatorHandler().removeSpectator(targetPlayer, true);
                    }
                    AbstractFight.setCurrentFight(targetPlayer, null);
                }
            }
            for (String playerName : otherParty.getMembersNames()) {
                Player targetPlayer = PlayerUtil.getPlayer(playerName);
                if (targetPlayer != null) {
                    if (this.plugin.getSpectatorHandler().isSpectator(targetPlayer)) {
                        this.plugin.getSpectatorHandler().removeSpectator(targetPlayer, true);
                    }
                    AbstractFight.setCurrentFight(targetPlayer, null);
                }
            }
            for (String playerName : (Iterable<String>) (opposingTeam)) {
                Player targetPlayer = PlayerUtil.getPlayer(playerName);
                if (targetPlayer != null) {
                    this.plugin.clear(targetPlayer, true, true);
                }
            }
            if (party != null) {
                party.setFight(null);
                party.setOpponent(null);
            }
            if (otherParty != null) {
                otherParty.setFight(null);
                otherParty.setOpponent(null);
            }
            if (this.arena != null) {
                this.arena.setUsing(false, null);
            }
        },
        20L * this.plugin.getConfiguration().getInt("wait-before-teleport").intValue());
        for (String playerName : otherParty.getMembersNames()) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                UUID playerId = targetPlayer.getUniqueId();
                DefaultPlayerStats.getStats(playerId)
                        .setPartyVsPartyWins(DefaultPlayerStats.getStats(playerId).getPartyVsPartyWins() + 1);
            }
        }
        for (String playerName : party.getMembersNames()) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "your-team-did-not-win");
                this.plugin.sendTitle(targetPlayer, "your-team-did-not-win-title",
                        "your-team-did-not-win-subtitle");
                SoundManager.playSound(targetPlayer, "fight-loss");
            }
        }
        for (String playerName : otherParty.getMembersNames()) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "your-team-won");
                this.plugin.sendTitle(targetPlayer, "your-team-won-title", "your-team-won-subtitle");
                SoundManager.playSound(targetPlayer, "fight-win");
            }
        }
        Scheduler.runAsync(() -> {
            FightInventory.message(this, otherParty.getMembersNames(), party.getMembersNames());
            if (this.kit.isElo()) {
                int winnerTotalElo = 0;
                for (Player currentPlayer : otherParty.getPlayers()) {
                    winnerTotalElo += DefaultPlayerStats.getStats(currentPlayer.getUniqueId()).getElo(this.kit);
                }
                winnerTotalElo /= otherParty.getPlayers().size();
                int loserTotalElo = 0;
                for (Player currentPlayer : party.getPlayers()) {
                    loserTotalElo += DefaultPlayerStats.getStats(currentPlayer.getUniqueId()).getElo(this.kit);
                }
                loserTotalElo /= party.getPlayers().size();
                this.doElo(otherParty, winnerTotalElo, party, loserTotalElo);
            }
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

    public void setQueue(boolean queue) {
        this.queue = queue;
    }

    public HashSet<String> getPartyAlive2() {
        return this.partyAlive2;
    }

    public void forceEnd(Party party) {
        Bukkit.getPluginManager()
                .callEvent(new PartyVsPartyEndEvent(this, this.p2 == party ? this.p1 : this.p2, party));
        for (String playerName : this.p2.getMembersNames()) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                if (!party.getOwner().equals(this.p2.getOwner())) {
                    this.plugin.sendMessage(player, "your-team-won-disband");
                    this.plugin.sendTitle(player, "your-team-won-title", "your-team-won-subtitle");
                }
                AbstractFight.setCurrentFight(player, null);
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    this.plugin.getSpectatorHandler().removeSpectator(player, true);
                }
                this.plugin.clear(player, true, true);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(player);
                }
            }
        }
        this.p2.setFight(null);
        this.p2.setOpponent(null);
        for (String playerName : this.p1.getMembersNames()) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                if (!party.getOwner().equals(this.p1.getOwner())) {
                    this.plugin.sendMessage(player, "your-team-won-disband");
                    this.plugin.sendTitle(player, "your-team-won-title", "your-team-won-subtitle");
                }
                AbstractFight.setCurrentFight(player, null);
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    this.plugin.getSpectatorHandler().removeSpectator(player, true);
                }
                this.plugin.clear(player, true, true);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(player);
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
    public List<String> getTeammates(Player player) {
        Party party = Party.getParty(player);
        return party == null ? Collections.emptyList() : new ArrayList<>(party.getMembersNames());
    }

    @Override
    public List<String> getOpponents(Player player) {
        Party party = Party.getParty(player);
        return new ArrayList<>(party == this.getParty1() ? this.getParty2().getMembersNames()
                : this.getParty1().getMembersNames());
    }

    @Override
    public void forceEnd(String reason) {
        Bukkit.getPluginManager().callEvent(new PartyVsPartyEndEvent(this, null, null));
        for (String playerName : this.p1.getMembersNames()) {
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
                this.p1.setFight(null);
                this.p1.setOpponent(null);
            }
        }
        for (String playerName : this.p2.getMembersNames()) {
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

    private void doElo(Party firstParty, int firstElo, Party secondParty, int secondElo) {
        int oldWinnerElo = firstElo;
        int oldLoserElo = secondElo;
        int winnerElo = firstElo;
        int loserElo = secondElo;
        if (firstElo > secondElo) {
            int difference = firstElo - secondElo;
            if (difference > 100 && difference <= 200) {
                winnerElo = firstElo + 4;
                loserElo = secondElo - 4;
            }
            if (difference > 200) {
                winnerElo = firstElo + 3;
                loserElo = secondElo - 3;
            }
            if (difference > 50 && difference <= 100) {
                winnerElo = firstElo + 6;
                loserElo = secondElo - 6;
            }
            if (difference <= 50) {
                winnerElo = firstElo + 7;
                loserElo = secondElo - 7;
            }
        }
        if (firstElo == secondElo) {
            winnerElo = firstElo + 8;
            loserElo = secondElo - 8;
        }
        if (secondElo > firstElo) {
            int reverseDifference = secondElo - firstElo;
            if (reverseDifference > 100 && reverseDifference <= 150) {
                loserElo = secondElo - 15;
                winnerElo = firstElo + 15;
            }
            if (reverseDifference > 150 && reverseDifference <= 200) {
                loserElo = secondElo - 17;
                winnerElo = firstElo + 17;
            }
            if (reverseDifference > 200) {
                loserElo = secondElo - 21;
                winnerElo = firstElo + 21;
            }
            if (reverseDifference > 50 && reverseDifference <= 100) {
                loserElo = secondElo - 13;
                winnerElo = firstElo + 13;
            }
            if (reverseDifference <= 50) {
                loserElo = secondElo - 10;
                winnerElo = firstElo + 10;
            }
        }
        int winnerChange = winnerElo - oldWinnerElo;
        int loserChange = loserElo - oldLoserElo;
        String winnerName = firstParty.getOwner() + "'s party";
        String loserName = secondParty.getOwner() + "'s party";
        this.sendEloChangeMsg(secondParty, oldWinnerElo, oldLoserElo, winnerElo,
                loserElo, winnerChange, loserChange, winnerName, loserName, loserElo + "");
        this.sendEloChangeMsg(firstParty, oldWinnerElo, oldLoserElo, winnerElo,
                winnerElo, winnerChange, loserChange, winnerName, loserName, loserElo + "");
    }

    private void sendEloChangeMsg(Party party, int oldElo, int opponentOldElo, int newElo, int opponentNewElo,
            int eloChange, int opponentChange, String partyName, String opponentName, String opponentEloText) {
        boolean eloIsGlobalElo = this.plugin.getConfiguration().getBoolean("elo-is-global-elo");
        for (Player player : party.getPlayers()) {
            if (eloIsGlobalElo) {
                this.plugin.kits.forEach(kit -> {
                    if (kit.isElo()) {
                        DefaultPlayerStats.getStats(player.getUniqueId())
                                .getPlayerElos().put(Stats.eloColumn(kit), opponentNewElo);
                    }
                });
            } else {
                DefaultPlayerStats.getStats(player.getUniqueId()).getPlayerElos()
                        .put(Stats.eloColumn(this.kit), opponentNewElo);
            }
            this.plugin.sendMessage(player, "elo-fight", MapUtil.mapOf("<player1>", partyName,
                    "<player2>", opponentName, "<elo1>", newElo, "<elo2>", opponentEloText, "<old1>",
                    oldElo, "<old2>", opponentOldElo, "<diff1>", eloChange, "<diff2>", opponentChange));
        }
    }
}
