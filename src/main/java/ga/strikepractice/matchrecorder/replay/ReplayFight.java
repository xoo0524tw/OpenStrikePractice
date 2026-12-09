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

    public ReplayFight(
            List<RecordedPlayer> var1, ReplayStarter var2, BattleKit var3, Arena var4, int var5) {
        super.setKit(var3);
        this.arena = var4;
        this.killCamSeconds = var5;
        this.recordedPlayers = var1;
        this.replayStarter = var2;
    }

    @Override
    public void start() {
        this.arena.setUsing(true, this);
        String var1 =
                StrikePractice.getInstance().getConfiguration().getString("playback-bot-name");
        for (RecordedPlayer var3 : this.recordedPlayers) {
            String var4 = var1.replace("<player>", var3.getName());
            CitizensNPC var5 = new CitizensNPC(var4, var3.getName(), this.arena.getCenter());
            var5.getNPC().setProtected(true);
            PlayerPlaybackPlayer var6 =
                    new PlayerPlaybackPlayer(var3, var5, this, this.killCamSeconds);
            var6.start();
            this.playbackPlayers.add(var6);
        }
    }

    public void sendFIMessages(List<FightInventory> var1) {
        if (!var1.isEmpty()) {
            ArrayList var2 = new ArrayList();
            ArrayList var3 = new ArrayList();
            for (FightInventory var5 : var1) {
                if (var5.isDead()) {
                    var3.add(var5.getOwner());
                } else {
                    var2.add(var5.getOwner());
                }
            }
            for (UUID var8 : this.spectators) {
                Player var6 = Bukkit.getPlayer(var8);
                if (var6 != null) {
                    FightInventory.message(var6, var2, var3);
                }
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
        return this.arena != null
                && !this.arena.needsRollback()
                && !this.arena.isUsing()
                && this.arena.getLoc1() != null
                && this.arena.getLoc2() != null
                && !this.arena.getName().equalsIgnoreCase("brackets")
                && this.arena.getLoc1().getWorld() != null
                && this.arena
                        .getLoc1()
                        .getWorld()
                        .getName()
                        .equals(this.arena.getLoc2().getWorld().getName());
    }

    @Override
    public void handleDeath(Player var1) {}

    public void handleRecordEnd(PlayerPlaybackPlayer var1) {
        if (!this.ended) {
            boolean var2 = false;
            for (PlayerPlaybackPlayer var4 : this.playbackPlayers) {
                if (var4.isPlaying()) {
                    var2 = true;
                    break;
                }
            }
            if (!var2) {
                this.replayStarter.stopPlayback(this);
                this.arena.setUsing(false, null);
                this.ended = true;
            }
        }
    }

    @Override
    public void forceEnd(String var1) {
        this.ended = true;
        super.ended = System.currentTimeMillis();
        if (this.arena.isUsing()) {
            this.arena.setUsing(false, null);
        }
        for (PlayerPlaybackPlayer var3 : this.playbackPlayers) {
            if (var3.getNPC() != null && !var3.getNPC().isDestroyed()) {
                var3.getNPC().destroy();
            }
        }
    }

    public void addSpectator(Player var1) {
        this.spectators.add(var1.getUniqueId());
        Teleporter.teleport(var1, this.arena.getCenter());
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(var1);
    }

    public void removeSpectator(Player var1, boolean var2) {
        this.spectators.remove(var1.getUniqueId());
        if (this.spectators.size() == 0 && !this.hasEnded() && var2) {
            this.replayStarter.stopPlayback(this);
        }
    }

    public static void removeSpectator(Player var0) {
        for (HashSet var2 : RecordedMatch.fights.values()) {
            for (ReplayFight var4 : (Iterable<ReplayFight>) (var2)) {
                var4.removeSpectator(var0, true);
            }
        }
        if (StrikePractice.getInstance().getSpectatorHandler().isSpectator(var0)) {
            StrikePractice.getInstance().getSpectatorHandler().removeSpectator(var0, true);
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

    public void setRecordedPlayers(List<RecordedPlayer> var1) {
        this.recordedPlayers = var1;
    }

    @Override
    public List<String> getOpponents(Player var1) {
        return Collections.emptyList();
    }

    @Override
    public List<String> getTeammates(Player var1) {
        return Collections.emptyList();
    }

    public void setEnded(boolean var1) {
        this.ended = var1;
    }
}
