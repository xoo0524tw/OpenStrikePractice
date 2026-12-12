package ga.strikepractice.matchrecorder;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.matchrecorder.storage.FileStoredReplay;

import kotlin.jvm.functions.Function1;

import java.io.File;
import java.util.Arrays;

public final class FileReplayCacheService implements ReplayCacheService {
    @Override
    public void loadCache(final CacheInitContext context) {
        final long now = System.currentTimeMillis();
        final File matchesDirectory = new File(StrikePractice.getInstance().getDataFolder(), "matches");
        matchesDirectory.mkdirs();
        Arrays.stream(matchesDirectory.listFiles()).parallel().forEach(replayFile -> {
            if (!context.isStopTask()) {
                try {
                    FileStoredReplay fileStoredReplay = new FileStoredReplay(StrikePractice.getInstance(), replayFile);
                    Object match = fileStoredReplay.getConfig().get("match");
                    if (match != null && match instanceof RecordedMatch) {
                        if (now - ((RecordedMatch) match).getStarted() > context.getDaysToRemove()) {
                            replayFile.delete();
                            context.setRemovedMatches(context.getRemovedMatches() + 1);
                        } else {
                            context.setLoadedMatches(context.getLoadedMatches() + 1);
                            for (java.util.UUID playerId : ((RecordedMatch) match).getPlayers().keySet()) {
                                java.util.Map<java.util.UUID, java.util.List<RecordedMatch>> matchesByPlayer =
                                        context.getRecordedDuels();
                                java.util.List<RecordedMatch> recordedMatches =
                                        matchesByPlayer.getOrDefault(playerId, new java.util.ArrayList<>());
                                recordedMatches.add((RecordedMatch) match);
                                matchesByPlayer.put(playerId, recordedMatches);
                            }
                        }
                    } else {
                        replayFile.delete();
                        org.bukkit.Bukkit.getLogger().info("Deleted an invalid replay file in matches folder: "
                                + replayFile.getName());
                    }
                } catch (Exception ignored) {
                    replayFile.delete();
                    org.bukkit.Bukkit.getLogger().warning("The file was deleted because recorded match ("
                            + matchesDirectory.getName() + ") could not be loaded.");
                }
            }
        });
    }

    private static final void invokeFunction(Function1 callback, Object argument) {
        callback.invoke(argument);
    }
}
