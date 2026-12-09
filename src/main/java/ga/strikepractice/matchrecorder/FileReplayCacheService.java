package ga.strikepractice.matchrecorder;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.matchrecorder.storage.FileStoredReplay;

import kotlin.jvm.functions.Function1;

import java.io.File;
import java.util.Arrays;

public final class FileReplayCacheService implements ReplayCacheService {

    @Override
    public void loadCache(final CacheInitContext context) {
        final long var2 = System.currentTimeMillis();
        final File var4 = new File(StrikePractice.getInstance().getDataFolder(), "matches");
        var4.mkdirs();
        Arrays.stream(var4.listFiles())
                .parallel()
                .forEach(
                        f -> {
                            if (!context.isStopTask()) {
                                try {
                                    FileStoredReplay var2x =
                                            new FileStoredReplay(StrikePractice.getInstance(), f);
                                    Object var3x = var2x.getConfig().get("match");
                                    if (var3x != null && var3x instanceof RecordedMatch) {
                                        if (var2 - ((RecordedMatch) var3x).getStarted()
                                                > context.getDaysToRemove()) {
                                            f.delete();
                                            context.setRemovedMatches(
                                                    context.getRemovedMatches() + 1);
                                        } else {
                                            context.setLoadedMatches(
                                                    context.getLoadedMatches() + 1);
                                            for (java.util.UUID var11 :
                                                    ((RecordedMatch) var3x).getPlayers().keySet()) {
                                                java.util.Map<
                                                                java.util.UUID,
                                                                java.util.List<RecordedMatch>>
                                                        m = context.getRecordedDuels();
                                                java.util.List<RecordedMatch> var6 =
                                                        m.getOrDefault(
                                                                var11, new java.util.ArrayList<>());
                                                var6.add((RecordedMatch) var3x);
                                                m.put(var11, var6);
                                            }
                                        }
                                    } else {
                                        f.delete();
                                        org.bukkit.Bukkit.getLogger()
                                                .info(
                                                        "Deleted an invalid replay file in matches folder: "
                                                                + f.getName());
                                    }
                                } catch (Exception var7) {
                                    f.delete();
                                    org.bukkit.Bukkit.getLogger()
                                            .warning(
                                                    "The file was deleted because recorded match ("
                                                            + var4.getName()
                                                            + ") could not be loaded.");
                                }
                            }
                        });
    }

    private static final void invokeFunction(Function1 $tmp0, Object var1) {
        $tmp0.invoke(var1);
    }
}
