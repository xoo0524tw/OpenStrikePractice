package ga.strikepractice.matchrecorder;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

public class RecordedMatchesManager {
    private final Map<UUID, List<RecordedMatch>> recordedDuels = new HashMap<>();

    private boolean loading;
    private CacheInitContext initContext;

    public void preloadMatches() {
        this.loading = true;
        double removeRecordAfter = StrikePractice.getInstance().getConfiguration().getDouble("remove-record-after");
        long retentionMillis = (long) (8.64E7 * removeRecordAfter);
        long now = System.currentTimeMillis();
        Scheduler.runAsync(() -> {
            this.initContext = new CacheInitContext(StrikePractice.getInstance(),
                    retentionMillis, this.recordedDuels);
            ReplayCacheService.Companion.createService().loadCache(this.initContext);
            this.recordedDuels.values().stream().flatMap(Collection::stream).forEach(RecordedMatch::freeMemory);
            for (Entry<UUID, List<RecordedMatch>> entry : this.recordedDuels.entrySet()) {
                List<RecordedMatch> recordedMatches = entry.getValue();
                recordedMatches.sort(new RecordedMatchComparatorByDate());
                this.recordedDuels.put(entry.getKey(), recordedMatches);
            }
            this.loading = false;
            RecordedMatch.FULL_LOAD = true;
            Bukkit.getLogger().info("Deleted " + this.initContext.getRemovedMatches()
                    + " matches (older than " + removeRecordAfter + " days)");
            Bukkit.getLogger().info("Preloaded " + this.initContext.getLoadedMatches()
                    + " matches in " + (System.currentTimeMillis() - now) / 1000L + " seconds.");
        });
    }

    public Map<UUID, List<RecordedMatch>> getRecordedDuels() {
        return this.recordedDuels;
    }

    public void stopPreloading() {
        this.initContext.setStopTask(true);
    }

    public boolean isLoading() {
        return this.loading;
    }

    public static boolean isDatabaseStorage() {
        StrikePractice plugin = StrikePractice.getInstance();
        return plugin.isMySQL && !plugin.getConfiguration().getBoolean("force-replay-file-storage");
    }
}
