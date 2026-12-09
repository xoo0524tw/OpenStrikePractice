package ga.strikepractice.scoreboard;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

public class TagManager {

    private static final long TAG_DELAY_TICKS = 5L;

    public final boolean COLORED_TAGS;

    private final Queue<Runnable> tagJobs = new ConcurrentLinkedQueue<>();

    private final StrikePractice plugin;

    public TagManager(StrikePractice var1) {
        this.plugin = var1;
        this.COLORED_TAGS =
                var1.getConfiguration().getBoolean("enable-colored-names")
                        && ScoreboardManager.isEnabled();
    }

    public void setTag(Player var1, String var2) {
        if (this.COLORED_TAGS && var1 != null && var2 != null) {
            Collection var3 =
                    Bukkit.getOnlinePlayers().stream()
                            .map(OfflinePlayer::getUniqueId)
                            .collect(Collectors.toList());
            this.setTagForUUIDs(var1, var2, var3);
        }
    }

    public void removeFromTeams(Player var1) {
        if (this.COLORED_TAGS && var1 != null) {
            this.tagJobs.offer(() -> ScoreboardManager.removeFromTeams(var1.getName()));
        }
    }

    public void setTagForUUIDs(Player var1, String var2, Collection<UUID> var3) {
        if (this.COLORED_TAGS && var1 != null && var2 != null && var3 != null) {
            Scheduler.runLater(
                    () ->
                            this.tagJobs.offer(
                                    () -> ScoreboardManager.addToTeam(var1.getName(), var2, var3)),
                    5L);
        }
    }

    public void setTagForNames(Player var1, String var2, Collection<String> var3) {
        if (this.COLORED_TAGS && var1 != null && var2 != null && var3 != null) {
            List var4 =
                    var3.stream()
                            .<Player>map(Bukkit::getPlayerExact)
                            .filter(Objects::nonNull)
                            .map(OfflinePlayer::getUniqueId)
                            .collect(Collectors.toList());
            if (!var4.isEmpty()) {
                this.setTagForUUIDs(var1, var2, var4);
            }
        }
    }

    public void processTagJobs() {
        if (this.COLORED_TAGS) {
            Runnable var1;
            while ((var1 = this.tagJobs.poll()) != null) {
                try {
                    var1.run();
                } catch (Exception var3) {
                    this.plugin
                            .getLogger()
                            .warning("Error executing tag job: " + var3.getMessage());
                    var3.printStackTrace();
                }
            }
        }
    }

    public boolean hasPendingJobs() {
        return this.isColoredTagsEnabled() && !this.tagJobs.isEmpty();
    }

    public boolean isColoredTagsEnabled() {
        return this.COLORED_TAGS;
    }
}
