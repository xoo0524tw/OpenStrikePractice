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

    public Board(Player var1, String var2) {
        Scheduler.ensureMainThread(() -> this.init(var1, var2));
    }

    private void init(Player var1, String var2) {
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        this.objective =
                this.scoreboard.registerNewObjective(
                        StrikePractice.getInstance().getName(), "dummy");
        this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        this.objective.setDisplayName(var2);
        if (VersionUtil.IS_PAPER && VersionUtil.isOrOver(1, 20, 3)) {
            PlayerTools.removeScoreboardNumbers(this.objective);
        }
        this.initialized = true;
        if (var1 != null) {
            ScoreboardUpdater.addUpdateNextTick(var1.getUniqueId());
        }
    }

    public boolean setLine(int var1, String var2) {
        if (var1 > 15) {
            return false;
        } else {
            ScoreboardEntry var3 = this.entries[var1];
            if (var3 != null && var3.getName().equals(var2)) {
                return false;
            } else if (var3 != null) {
                var3.updateText(var2);
                return true;
            } else {
                ScoreboardEntry var4 = new ScoreboardEntry(this, var2, var1);
                var4.createEntry(var2);
                this.entries[var1] = var4;
                return true;
            }
        }
    }

    public void removeAll() {
        for (int var1 = 0; var1 < this.entries.length; var1++) {
            ScoreboardEntry var2 = this.entries[var1];
            if (var2 != null) {
                var2.remove();
                this.entries[var1] = null;
            }
        }
    }

    public Scoreboard getScoreboard() {
        return this.scoreboard;
    }

    public PlaceholderMode getPlaceholderMode() {
        return this.placeholderMode;
    }

    public void setPlaceholderMode(PlaceholderMode var1) {
        this.placeholderMode = var1;
    }

    public Objective getObjective() {
        return this.objective;
    }

    public ScoreboardEntry getEntry(int var1) {
        return var1 > 15 ? null : this.entries[var1];
    }

    public void setObjective(Objective var1) {
        this.objective = var1;
    }

    public void addPlayer(Player var1) {
        if (this.scoreboard != null && var1.getScoreboard() != this.scoreboard) {
            var1.setScoreboard(this.scoreboard);
        }
    }

    public int newId() {
        return this.nextId++;
    }
}
