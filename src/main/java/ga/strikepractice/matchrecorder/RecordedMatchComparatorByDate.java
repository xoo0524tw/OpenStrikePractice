package ga.strikepractice.matchrecorder;

import java.util.Comparator;

public class RecordedMatchComparatorByDate implements Comparator<RecordedMatch> {
    public int compare(RecordedMatch left, RecordedMatch right) {
        int comparison = compare(left.getStarted(), right.getStarted());
        return comparison != 0 ? comparison : compare(left.getEnded(), right.getEnded());
    }

    private static int compare(long left, long right) {
        return left < right ? 1 : (left > right ? -1 : 0);
    }
}
