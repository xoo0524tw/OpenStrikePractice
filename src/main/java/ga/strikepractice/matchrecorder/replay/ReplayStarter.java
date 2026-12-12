package ga.strikepractice.matchrecorder.replay;

import java.util.UUID;

public abstract class ReplayStarter {
    protected UUID uuid;

    public abstract ReplayFight startPlayback(int killCamSeconds);

    public abstract void stopPlayback(ReplayFight replayFight);

    public UUID getUUID() {
        if (this.uuid == null) {
            this.uuid = UUID.randomUUID();
        }
        return this.uuid;
    }
}
