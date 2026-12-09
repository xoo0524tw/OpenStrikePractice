package ga.strikepractice.matchrecorder.recorder;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.matchrecorder.recorder.fightrecorder.FightRecorder;

@APIClass
public interface Recordable {

    FightRecorder getRecorder();
}
