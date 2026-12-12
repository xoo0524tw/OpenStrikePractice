package ga.strikepractice.matchrecorder.recorder.fightrecorder;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.matchrecorder.RecordedMatch;

import java.util.List;

@APIClass
public abstract class Recorder {
    protected RecordedMatch recordedMatch;

    public RecordedMatch getRecordedMatch() {
        return this.recordedMatch;
    }

    public void setRecordedMatch(RecordedMatch recordedMatch) {
        this.recordedMatch = recordedMatch;
    }

    public abstract void startRecording();

    public abstract RecordedMatch stopRecording(List<FightInventory> fightInventories);
}
