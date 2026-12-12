package ga.strikepractice.scoreboard;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.placeholders.PlaceholderMode;
import ga.strikepractice.tools.PlayerTools;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.VersionUtil;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

public class Board {
    private Scoreboard scoreboard;
    private Objective objective;
    private int nextId = 1;
    protected final ScoreboardEntry[] entries = new ScoreboardEntry[16];
    private PlaceholderMode placeholderMode;
    public boolean initialized;
    public boolean party;
    public boolean enderpearl;
    public boolean adminScoreboard;

    int lastSize;

    public Board(Player player, String title) {
        Scheduler.ensureMainThread(() -> this.init(player, title));
    }

    private void init(Player player, String title) {
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.objective = this.scoreboard.registerNewObjective(StrikePractice.getInstance().getName(), "dummy");
        this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        this.objective.setDisplayName(title);
        if (VersionUtil.IS_PAPER && VersionUtil.isOrOver(1, 20, 3)) {
            PlayerTools.removeScoreboardNumbers(this.objective);
        }
        this.initialized = true;
        if (player != null) {
            ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
        }
    }

    public boolean setLine(int line, String text) {
        if (line > 15) {
            return false;
        }
        ScoreboardEntry scoreboardEntry = this.entries[line];
        if (scoreboardEntry != null && scoreboardEntry.getName().equals(text)) {
            return false;
        }
        if (scoreboardEntry != null) {
            scoreboardEntry.updateText(text);
            return true;
        }
        ScoreboardEntry newEntry = new ScoreboardEntry(this, text, line);
        newEntry.createEntry(text);
        this.entries[line] = newEntry;
        return true;
    }

    public void removeAll() {
        for (int index = 0; index < this.entries.length; index++) {
            ScoreboardEntry scoreboardEntry = this.entries[index];
            if (scoreboardEntry != null) {
                scoreboardEntry.remove();
                this.entries[index] = null;
            }
        }
    }

    public Scoreboard getScoreboard() {
        return this.scoreboard;
    }

    public PlaceholderMode getPlaceholderMode() {
        return this.placeholderMode;
    }

    public void setPlaceholderMode(PlaceholderMode placeholderMode) {
        this.placeholderMode = placeholderMode;
    }

    public Objective getObjective() {
        return this.objective;
    }

    public ScoreboardEntry getEntry(int index) {
        return index > 15 ? null : this.entries[index];
    }

    public void setObjective(Objective objective) {
        this.objective = objective;
    }

    public void addPlayer(Player player) {
        if (this.scoreboard != null && player.getScoreboard() != this.scoreboard) {
            player.setScoreboard(this.scoreboard);
        }
    }

    public int newId() {
        return this.nextId++;
    }
}
