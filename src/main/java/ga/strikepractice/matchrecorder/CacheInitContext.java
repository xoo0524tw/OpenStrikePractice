package ga.strikepractice.matchrecorder;

import ga.strikepractice.StrikePractice;

import kotlin.jvm.internal.Intrinsics;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CacheInitContext {
    private final StrikePractice plugin;
    private final long daysToRemove;
    private final Map<UUID, List<RecordedMatch>> recordedDuels;
    private int loadedMatches;
    private int removedMatches;
    private boolean stopTask;

    public CacheInitContext(
            StrikePractice var1,
            long var2,
            Map<UUID, List<RecordedMatch>> recordedDuels,
            int var5,
            int var6,
            boolean var7) {
        this.plugin = var1;
        this.daysToRemove = var2;
        this.recordedDuels = recordedDuels;
        this.loadedMatches = var5;
        this.removedMatches = var6;
        this.stopTask = var7;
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

    public final void setLoadedMatches(int var1) {
        this.loadedMatches = var1;
    }

    public final int getRemovedMatches() {
        return this.removedMatches;
    }

    public final void setRemovedMatches(int var1) {
        this.removedMatches = var1;
    }

    public final boolean isStopTask() {
        return this.stopTask;
    }

    public final void setStopTask(boolean var1) {
        this.stopTask = var1;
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

    public final CacheInitContext copy(
            StrikePractice var1,
            long var2,
            Map<UUID, List<RecordedMatch>> recordedDuels,
            int var5,
            int var6,
            boolean var7) {
        return new CacheInitContext(var1, var2, recordedDuels, var5, var6, var7);
    }

    @Override
    public String toString() {
        return "CacheInitContext(plugin="
                + this.plugin
                + ", daysToRemove="
                + this.daysToRemove
                + ", recordedDuels="
                + this.recordedDuels
                + ", loadedMatches="
                + this.loadedMatches
                + ", removedMatches="
                + this.removedMatches
                + ", stopTask="
                + this.stopTask
                + 41;
    }

    @Override
    public int hashCode() {
        int var1 = this.plugin.hashCode();
        var1 = var1 * 31 + Long.hashCode(this.daysToRemove);
        var1 = var1 * 31 + this.recordedDuels.hashCode();
        var1 = var1 * 31 + Integer.hashCode(this.loadedMatches);
        var1 = var1 * 31 + Integer.hashCode(this.removedMatches);
        int var10000 = var1 * 31;
        int var10001 = this.stopTask ? 1 : 0;
        return var10000 + var10001;
    }

    @Override
    public boolean equals(Object var1) {
        if (this == var1) {
            return true;
        } else if (!(var1 instanceof CacheInitContext)) {
            return false;
        } else {
            CacheInitContext var2 = (CacheInitContext) var1;
            if (!Intrinsics.areEqual(this.plugin, var2.plugin)) {
                return false;
            } else if (this.daysToRemove != var2.daysToRemove) {
                return false;
            } else if (!Intrinsics.areEqual(this.recordedDuels, var2.recordedDuels)) {
                return false;
            } else if (this.loadedMatches != var2.loadedMatches) {
                return false;
            } else {
                return this.removedMatches != var2.removedMatches
                        ? false
                        : this.stopTask == var2.stopTask;
            }
        }
    }

    public CacheInitContext(
            StrikePractice var1,
            long var2,
            Map<UUID, List<RecordedMatch>> recordedDuels,
            int var5,
            int var6) {
        this(var1, var2, recordedDuels, var5, var6, false);
    }

    public CacheInitContext(
            StrikePractice var1,
            long var2,
            Map<UUID, List<RecordedMatch>> recordedDuels,
            int var5) {
        this(var1, var2, recordedDuels, var5, 0, false);
    }

    public CacheInitContext(
            StrikePractice var1, long var2, Map<UUID, List<RecordedMatch>> recordedDuels) {
        this(var1, var2, recordedDuels, 0, 0, false);
    }
}
