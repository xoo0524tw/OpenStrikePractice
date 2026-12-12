package ga.strikepractice.matchrecorder.replay;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.matchrecorder.RecordedPlayer;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@APIClass
public class ReplayFight extends AbstractFight {
    private boolean ended;
    public Set<UUID> spectators = new HashSet<>();
    private final HashSet<PlayerPlaybackPlayer> playbackPlayers = new HashSet<>();
    private List<RecordedPlayer> recordedPlayers;
    public ReplayStarter replayStarter;
    private final int killCamSeconds;

    public ReplayFight(List<RecordedPlayer> recordedPlayers, ReplayStarter replayStarter,
            BattleKit kit, Arena arena, int killCamSeconds) {
        super.setKit(kit);
        this.arena = arena;
        this.killCamSeconds = killCamSeconds;
        this.recordedPlayers = recordedPlayers;
        this.replayStarter = replayStarter;
    }

    @Override
    public void start() {
        this.arena.setUsing(true, this);
        String playbackBotName = StrikePractice.getInstance().getConfiguration().getString("playback-bot-name");
        for (RecordedPlayer recordedPlayer : this.recordedPlayers) {
            String message = playbackBotName.replace("<player>", recordedPlayer.getName());
            CitizensNPC citizensNPC = new CitizensNPC(message, recordedPlayer.getName(), this.arena.getCenter());
            citizensNPC.getNPC().setProtected(true);
            PlayerPlaybackPlayer playerPlaybackPlayer =
                    new PlayerPlaybackPlayer(recordedPlayer, citizensNPC, this, this.killCamSeconds);
            playerPlaybackPlayer.start();
            this.playbackPlayers.add(playerPlaybackPlayer);
        }
    }

    public void sendFIMessages(List<FightInventory> fightInventories) {
        if (fightInventories.isEmpty()) {
            return;
        }

        ArrayList<String> winners = new ArrayList<>();
        ArrayList<String> losers = new ArrayList<>();
        for (FightInventory fightInventory : fightInventories) {
            boolean lost = replayStarter instanceof RecordedMatch
                    ? ((RecordedMatch) replayStarter).lostFight(fightInventory)
                    : fightInventory.isDead();
            if (lost) {
                losers.add(fightInventory.getOwner());
            } else {
                winners.add(fightInventory.getOwner());
            }
        }
        for (UUID playerId : this.spectators) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                FightInventory.message(player, winners, losers);
            }
        }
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
    public boolean canStart() {
        return this.arena != null && !this.arena.needsRollback() && !this.arena.isUsing()
                && this.arena.getLoc1() != null && this.arena.getLoc2() != null
                && !this.arena.getName().equalsIgnoreCase("brackets") && this.arena.getLoc1().getWorld() != null
                && this.arena.getLoc1().getWorld().getName().equals(this.arena.getLoc2().getWorld().getName());
    }

    @Override
    public void handleDeath(Player player) {}

    public void handleRecordEnd(PlayerPlaybackPlayer playerPlaybackPlayer) {
        if (this.ended) {
            return;
        }

        boolean saved = false;
        for (PlayerPlaybackPlayer currentPlayerPlaybackPlayer : this.playbackPlayers) {
            if (currentPlayerPlaybackPlayer.isPlaying()) {
                saved = true;
                break;
            }
        }
        if (!saved) {
            this.replayStarter.stopPlayback(this);
            this.arena.setUsing(false, null);
            this.ended = true;
        }
    }

    @Override
    public void forceEnd(String reason) {
        this.ended = true;
        super.ended = System.currentTimeMillis();
        if (this.arena.isUsing()) {
            this.arena.setUsing(false, null);
        }
        for (PlayerPlaybackPlayer playerPlaybackPlayer : this.playbackPlayers) {
            if (playerPlaybackPlayer.getNPC() != null && !playerPlaybackPlayer.getNPC().isDestroyed()) {
                playerPlaybackPlayer.getNPC().destroy();
            }
        }
    }

    public void addSpectator(Player player) {
        this.spectators.add(player.getUniqueId());
        Teleporter.teleport(player, this.arena.getCenter());
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(player);
    }

    public void removeSpectator(Player player, boolean endIfEmpty) {
        this.spectators.remove(player.getUniqueId());
        if (this.spectators.size() == 0 && !this.hasEnded() && endIfEmpty) {
            this.replayStarter.stopPlayback(this);
        }
    }

    public static void removeSpectator(Player player) {
        for (HashSet<ReplayFight> members : RecordedMatch.fights.values()) {
            for (ReplayFight replayFight : members) {
                replayFight.removeSpectator(player, true);
            }
        }
        if (StrikePractice.getInstance().getSpectatorHandler().isSpectator(player)) {
            StrikePractice.getInstance().getSpectatorHandler().removeSpectator(player, true);
        }
    }

    public ReplayStarter getPlaybackStarter() {
        return this.replayStarter;
    }

    public HashSet<PlayerPlaybackPlayer> getPlaybackPlayers() {
        return this.playbackPlayers;
    }

    public List<RecordedPlayer> getRecordedPlayers() {
        return this.recordedPlayers;
    }

    public void setRecordedPlayers(List<RecordedPlayer> recordedPlayers) {
        this.recordedPlayers = recordedPlayers;
    }

    @Override
    public List<String> getOpponents(Player player) {
        return Collections.emptyList();
    }

    @Override
    public List<String> getTeammates(Player player) {
        return Collections.emptyList();
    }

    public void setEnded(boolean ended) {
        this.ended = ended;
    }
}
