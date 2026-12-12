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

    public FightRecorder(Fight fight, List<UUID> playerUuids, List<PracticeBot> bots) {
        this.fight = fight;
        this.playerUuids = playerUuids;
        this.bots = bots;
        this.playerRecorders = new PlayerRecorder[playerUuids.size() + bots.size()];
    }

    public FightRecorder(Fight fight, List<UUID> playerUuids) {
        this.fight = fight;
        this.playerUuids = playerUuids;
        this.playerRecorders = new PlayerRecorder[playerUuids.size()];
    }

    @Override
    public void startRecording() {
        this.recording = true;
        HashMap<UUID, String> players = new HashMap<>();
        int index;
        for (index = 0; index < this.playerUuids.size(); index++) {
            Player player = Bukkit.getPlayer(this.playerUuids.get(index));
            if (player != null) {
                players.put(player.getUniqueId(), player.getName());
                this.playerRecorders[index] = new PlayerRecorder(player, this.fight.getArena().getCenter());
            } else {
                Bukkit.getLogger().warning("Failed to record " + this.playerUuids.get(index));
            }
        }
        if (this.bots != null) {
            for (int i = 0; i < this.bots.size(); i++) {
                PracticeBot practiceBot = this.bots.get(i);
                Player bukkitEntity = practiceBot.getBukkitEntity();
                if (bukkitEntity != null) {
                    players.put(bukkitEntity.getUniqueId(), bukkitEntity.getName());
                    this.playerRecorders[index] =
                            new PlayerRecorder(bukkitEntity, this.fight.getArena().getCenter());
                    this.playerRecorders[index].setBot(practiceBot);
                } else {
                    Bukkit.getLogger().warning("Failed to record " + this.bots.get(i));
                }
                index++;
            }
        }
        this.recordedMatch = new RecordedMatch(players, this.fight.getKit(), this.fight.getArena());
        this.recordedMatch.setArena(this.fight.getArena());
    }

    @Override
    public RecordedMatch stopRecording(List<FightInventory> fightInventories) {
        this.bots = null;
        if (!this.recording) {
            return null;
        }
        if (this.recordedMatch != null) {
            for (PlayerRecorder playerRecorder : this.playerRecorders) {
                if (playerRecorder != null) {
                    this.recordedMatch.getRecordedPlayers().add(playerRecorder.stopRecording());
                }
            }
            if ((!StrikePractice.getInstance().getConfiguration().getBoolean("save-all-fights")
                    || this.fight.getKit().isElo() && StrikePractice.getInstance().getConfiguration()
                    .getBoolean("save-elo-fights")) && (StrikePractice.getInstance().mySQL == null
                    || !StrikePractice.getInstance().mySQL.connected)) {
                this.recordedMatch.setFightInventories(fightInventories);
            }
            this.recordedMatch.saveToStorage(true);
        }
        return this.recordedMatch;
    }

    public boolean isRecording() {
        return this.recording;
    }
}
