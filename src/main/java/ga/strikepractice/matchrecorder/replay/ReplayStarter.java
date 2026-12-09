package ga.strikepractice.matchrecorder.replay;

import java.util.UUID;

public abstract class ReplayStarter {
    protected UUID uuid;

    public abstract ReplayFight startPlayback(int var1);

    public abstract void stopPlayback(ReplayFight var1);

    public UUID getUUID() {
        if (this.uuid == null) {
            this.uuid = UUID.randomUUID();
        }
        return this.uuid;
    }
}
