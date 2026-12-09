package ga.strikepractice.matchrecorder.recorder.fightrecorder;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.PracticeBot;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.matchrecorder.recorder.PlayerRecorder;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class FightRecorder extends Recorder {

    private final List<UUID> playerUuids;

    private List<PracticeBot> bots;

    private final Fight fight;

    private final PlayerRecorder[] playerRecorders;

    private boolean recording;

    public FightRecorder(Fight var1, List<UUID> var2, List<PracticeBot> var3) {
        this.fight = var1;
        this.playerUuids = var2;
        this.bots = var3;
        this.playerRecorders = new PlayerRecorder[var2.size() + var3.size()];
    }

    public FightRecorder(Fight var1, List<UUID> var2) {
        this.fight = var1;
        this.playerUuids = var2;
        this.playerRecorders = new PlayerRecorder[var2.size()];
    }

    @Override
    public void startRecording() {
        this.recording = true;
        HashMap var1 = new HashMap();
        int var2;
        for (var2 = 0; var2 < this.playerUuids.size(); var2++) {
            Player var3 = Bukkit.getPlayer(this.playerUuids.get(var2));
            if (var3 != null) {
                var1.put(var3.getUniqueId(), var3.getName());
                this.playerRecorders[var2] =
                        new PlayerRecorder(var3, this.fight.getArena().getCenter());
            } else {
                Bukkit.getLogger().warning("Failed to record " + this.playerUuids.get(var2));
            }
        }
        if (this.bots != null) {
            for (int var6 = 0; var6 < this.bots.size(); var6++) {
                PracticeBot var4 = this.bots.get(var6);
                Player var5 = var4.getBukkitEntity();
                if (var5 != null) {
                    var1.put(var5.getUniqueId(), var5.getName());
                    this.playerRecorders[var2] =
                            new PlayerRecorder(var5, this.fight.getArena().getCenter());
                    this.playerRecorders[var2].setBot(var4);
                } else {
                    Bukkit.getLogger().warning("Failed to record " + this.bots.get(var6));
                }
                var2++;
            }
        }
        this.recordedMatch = new RecordedMatch(var1, this.fight.getKit(), this.fight.getArena());
        this.recordedMatch.setArena(this.fight.getArena());
    }

    @Override
    public RecordedMatch stopRecording(List<FightInventory> var1) {
        this.bots = null;
        if (!this.recording) {
            return null;
        }
        if (this.recordedMatch != null) {
            for (PlayerRecorder var5 : this.playerRecorders) {
                if (var5 != null) {
                    this.recordedMatch.getRecordedPlayers().add(var5.stopRecording());
                }
            }
            if ((!StrikePractice.getInstance().getConfiguration().getBoolean("save-all-fights")
                            || this.fight.getKit().isElo()
                                    && StrikePractice.getInstance()
                                            .getConfiguration()
                                            .getBoolean("save-elo-fights"))
                    && (StrikePractice.getInstance().mySQL == null
                            || !StrikePractice.getInstance().mySQL.connected)) {
                this.recordedMatch.setFightInventories(var1);
            }
            this.recordedMatch.saveToStorage(true);
        }
        return this.recordedMatch;
    }

    public boolean isRecording() {
        return this.recording;
    }
}
