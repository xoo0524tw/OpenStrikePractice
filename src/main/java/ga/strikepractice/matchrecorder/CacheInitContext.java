package ga.strikepractice.matchrecorder;

import ga.strikepractice.StrikePractice;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class CacheInitContext {
    private final StrikePractice plugin;
    private final long daysToRemove;
    private final Map<UUID, List<RecordedMatch>> recordedDuels;
    private int loadedMatches;
    private int removedMatches;
    private boolean stopTask;

    public CacheInitContext(StrikePractice plugin, long daysToRemove, Map<UUID, List<RecordedMatch>> recordedDuels,
            int loadedMatches, int removedMatches, boolean stopTask) {
        checkNotNullParameter(plugin, "plugin");
        checkNotNullParameter(recordedDuels, "recordedDuels");
        this.plugin = plugin;
        this.daysToRemove = daysToRemove;
        this.recordedDuels = recordedDuels;
        this.loadedMatches = loadedMatches;
        this.removedMatches = removedMatches;
        this.stopTask = stopTask;
    }

    public final StrikePractice getPlugin() {
        return this.plugin;
    }

    public final long getDaysToRemove() {
        return this.daysToRemove;
    }

    public final Map<UUID, List<RecordedMatch>> getRecordedDuels() {
        return this.recordedDuels;
    }

    public final int getLoadedMatches() {
        return this.loadedMatches;
    }

    public final void setLoadedMatches(int loadedMatches) {
        this.loadedMatches = loadedMatches;
    }

    public final int getRemovedMatches() {
        return this.removedMatches;
    }

    public final void setRemovedMatches(int removedMatches) {
        this.removedMatches = removedMatches;
    }

    public final boolean isStopTask() {
        return this.stopTask;
    }

    public final void setStopTask(boolean stopTask) {
        this.stopTask = stopTask;
    }

    public final StrikePractice component1() {
        return this.plugin;
    }

    public final long component2() {
        return this.daysToRemove;
    }

    public final Map<UUID, List<RecordedMatch>> component3() {
        return this.recordedDuels;
    }

    public final int component4() {
        return this.loadedMatches;
    }

    public final int component5() {
        return this.removedMatches;
    }

    public final boolean component6() {
        return this.stopTask;
    }

    public final CacheInitContext copy(StrikePractice plugin, long daysToRemove,
            Map<UUID, List<RecordedMatch>> recordedDuels, int loadedMatches, int removedMatches, boolean stopTask) {
        checkNotNullParameter(plugin, "plugin");
        checkNotNullParameter(recordedDuels, "recordedDuels");
        return new CacheInitContext(plugin, daysToRemove, recordedDuels, loadedMatches, removedMatches, stopTask);
    }

    @Override
    public String toString() {
        return "CacheInitContext(plugin=" + this.plugin + ", daysToRemove=" + this.daysToRemove
                + ", recordedDuels=" + this.recordedDuels + ", loadedMatches=" + this.loadedMatches
                + ", removedMatches=" + this.removedMatches + ", stopTask=" + this.stopTask + ')';
    }

    @Override
    public int hashCode() {
        int hash = this.plugin.hashCode();
        hash = hash * 31 + Long.hashCode(this.daysToRemove);
        hash = hash * 31 + this.recordedDuels.hashCode();
        hash = hash * 31 + Integer.hashCode(this.loadedMatches);
        hash = hash * 31 + Integer.hashCode(this.removedMatches);
        int weightedHash = hash * 31;
        int stopTaskHash = this.stopTask ? 1 : 0;
        return weightedHash + stopTaskHash;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CacheInitContext)) {
            return false;
        }
        CacheInitContext cacheInitContext = (CacheInitContext) other;
        if (!Objects.equals(this.plugin, cacheInitContext.plugin)) {
            return false;
        }
        if (this.daysToRemove != cacheInitContext.daysToRemove) {
            return false;
        }
        if (!Objects.equals(this.recordedDuels, cacheInitContext.recordedDuels)) {
            return false;
        }
        if (this.loadedMatches != cacheInitContext.loadedMatches) {
            return false;
        }
        return this.removedMatches != cacheInitContext.removedMatches ? false
                : this.stopTask == cacheInitContext.stopTask;
    }

    public CacheInitContext(StrikePractice plugin, long daysToRemove,
            Map<UUID, List<RecordedMatch>> recordedDuels, int loadedMatches, int removedMatches) {
        this(plugin, daysToRemove, recordedDuels, loadedMatches, removedMatches, false);
    }

    public CacheInitContext(StrikePractice plugin, long daysToRemove,
            Map<UUID, List<RecordedMatch>> recordedDuels, int loadedMatches) {
        this(plugin, daysToRemove, recordedDuels, loadedMatches, 0, false);
    }

    public CacheInitContext(StrikePractice plugin, long daysToRemove,
            Map<UUID, List<RecordedMatch>> recordedDuels) {
        this(plugin, daysToRemove, recordedDuels, 0, 0, false);
    }
}
