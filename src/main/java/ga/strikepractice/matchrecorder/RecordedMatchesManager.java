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
        double var1 =
                StrikePractice.getInstance().getConfiguration().getDouble("remove-record-after");
        long var3 = (long) (8.64E7 * var1);
        long var5 = System.currentTimeMillis();
        Scheduler.runAsync(
                () -> {
                    this.initContext =
                            new CacheInitContext(
                                    StrikePractice.getInstance(), var3, this.recordedDuels);
                    ReplayCacheService.Companion.createService().loadCache(this.initContext);
                    this.recordedDuels.values().stream()
                            .flatMap(Collection::stream)
                            .forEach(RecordedMatch::freeMemory);
                    for (Entry var8 : this.recordedDuels.entrySet()) {
                        List var9 = (List) var8.getValue();
                        var9.sort(new RecordedMatchComparatorByDate());
                        this.recordedDuels.put((UUID) var8.getKey(), var9);
                    }
                    this.loading = false;
                    RecordedMatch.FULL_LOAD = true;
                    Bukkit.getLogger()
                            .info(
                                    "Deleted "
                                            + this.initContext.getRemovedMatches()
                                            + " matches (older than "
                                            + var1
                                            + " days)");
                    Bukkit.getLogger()
                            .info(
                                    "Preloaded "
                                            + this.initContext.getLoadedMatches()
                                            + " matches in "
                                            + (System.currentTimeMillis() - var5) / 1000L
                                            + " seconds.");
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
        StrikePractice var0 = StrikePractice.getInstance();
        return var0.isMySQL && !var0.getConfiguration().getBoolean("force-replay-file-storage");
    }
}
