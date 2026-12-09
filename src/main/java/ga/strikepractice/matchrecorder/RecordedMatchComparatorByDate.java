package ga.strikepractice.matchrecorder;

import java.util.Comparator;

public class RecordedMatchComparatorByDate implements Comparator<RecordedMatch> {
    public int compare(RecordedMatch var1, RecordedMatch var2) {
        int var3 = compare(var1.getStarted(), var2.getStarted());
        return var3 != 0 ? var3 : compare(var1.getEnded(), var2.getEnded());
    }

    private static int compare(long var0, long var2) {
        return var0 < var2 ? 1 : (var0 > var2 ? -1 : 0);
    }
}
