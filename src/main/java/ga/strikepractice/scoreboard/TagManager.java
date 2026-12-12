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

    public TagManager(StrikePractice plugin) {
        this.plugin = plugin;
        this.COLORED_TAGS = plugin.getConfiguration().getBoolean("enable-colored-names")
                && ScoreboardManager.isEnabled();
    }

    public void setTag(Player player, String teamName) {
        if (!(this.COLORED_TAGS && player != null && teamName != null)) {
            return;
        }

        Collection<UUID> onlinePlayers = Bukkit.getOnlinePlayers().stream().map(OfflinePlayer::getUniqueId)
                .collect(Collectors.toList());
        this.setTagForUUIDs(player, teamName, onlinePlayers);
    }

    public void removeFromTeams(Player player) {
        if (this.COLORED_TAGS && player != null) {
            this.tagJobs.offer(() -> ScoreboardManager.removeFromTeams(player.getName()));
        }
    }

    public void setTagForUUIDs(Player player, String teamName, Collection<UUID> playerIds) {
        if (!(this.COLORED_TAGS && player != null && teamName != null && playerIds != null)) {
            return;
        }

        Scheduler.runLater(() -> this.tagJobs.offer(() ->
                ScoreboardManager.addToTeam(player.getName(), teamName, playerIds)), 5L);
    }

    public void setTagForNames(Player player, String teamName, Collection<String> playerNames) {
        if (!(this.COLORED_TAGS && player != null && teamName != null && playerNames != null)) {
            return;
        }

        List<UUID> playerIds = playerNames.stream().<Player>map(Bukkit::getPlayerExact)
                .filter(Objects::nonNull).map(OfflinePlayer::getUniqueId).collect(Collectors.toList());
        if (!playerIds.isEmpty()) {
            this.setTagForUUIDs(player, teamName, playerIds);
        }
    }

    public void processTagJobs() {
        if (!this.COLORED_TAGS) {
            return;
        }

        Runnable runnable;
        while ((runnable = this.tagJobs.poll()) != null) {
            try {
                runnable.run();
            } catch (Exception failure) {
                this.plugin.getLogger().warning("Error executing tag job: " + failure.getMessage());
                failure.printStackTrace();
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
