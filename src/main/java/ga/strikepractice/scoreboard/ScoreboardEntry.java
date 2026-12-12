package ga.strikepractice.scoreboard;

import ga.strikepractice.utils.VersionUtil;

import org.bukkit.ChatColor;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Team;

import java.util.AbstractMap.SimpleEntry;
import java.util.Arrays;
import java.util.Map.Entry;
import java.util.Random;

public class ScoreboardEntry {
    private static final int COLOR_COUNT = ChatColor.values().length;

    private static final String[] COLOR_ENTRIES =
            Arrays.stream(ChatColor.values()).map(Object::toString).toArray(String[]::new);

    private static final Random RANDOM = new Random();

    private final Board scoreboard;
    private Team team;
    private String name;
    private Score score;
    private final int line;

    public ScoreboardEntry(Board scoreboard, String name, int line) {
        this.scoreboard = scoreboard;
        this.line = line;
        this.name = name;
    }

    public void updateText(String name) {
        if (this.team != null && isModernScoreboard()) {
            if (!this.name.equals(name)) {
                this.team.setPrefix(name);
                this.name = name;
            }
        } else {
            if (this.team != null) {
                this.remove();
            }
            this.createEntry(name);
        }
    }

    public void createEntry(String name) {
        this.name = name;
        Entry entry = this.createTeam(name);
        String entryValue = (String) entry.getValue();
        this.team = (Team) entry.getKey();
        this.team.addEntry(entryValue);
        this.score = this.scoreboard.getObjective().getScore(entryValue);
        this.score.setScore(this.line);
        this.scoreboard.entries[this.line] = this;
    }

    private Entry<Team, String> createTeam(String name) {
        String teamName = "spracteam-" + this.scoreboard.newId();
        if (isModernScoreboard()) {
            Team team = this.scoreboard.getScoreboard().registerNewTeam(teamName);
            team.setPrefix(name);
            team.setSuffix("");
            return new SimpleEntry<>(team, COLOR_ENTRIES[this.line]);
        }
        if (name.length() <= 40) {
            StringBuilder builder = new StringBuilder(ChatColor.RESET.toString()).append(name);
            while (builder.length() <= 40) {
                builder.append(ChatColor.values()[RANDOM.nextInt(COLOR_COUNT)].toString());
            }
            name = builder.toString();
        } else {
            name = ChatColor.RESET + name;
        }
        String prefix = name.substring(0, 16);
        int colorIndex = prefix.lastIndexOf(167);
        String suffix;
        int endIndex;
        if (colorIndex >= 14) {
            prefix = prefix.substring(0, colorIndex);
            String colors = ChatColor.getLastColors(name.substring(0, 17));
            endIndex = colorIndex + 2 + 16 - colors.length();
            suffix = colors + name.substring(colorIndex + 2, endIndex);
        } else {
            String lastColors = ChatColor.getLastColors(prefix);
            endIndex = 32 - lastColors.length();
            suffix = lastColors + name.substring(16, endIndex);
        }
        this.team = this.scoreboard.getScoreboard().registerNewTeam(teamName);
        this.team.setPrefix(prefix);
        if (name.length() > 32) {
            colorIndex = suffix.lastIndexOf(167);
            String remainingText;
            if (colorIndex >= 14) {
                String colors = ChatColor.getLastColors(name.substring(0, endIndex + 1));
                remainingText = colors + name.substring(prefix.length() + colorIndex + 2);
                suffix = suffix.substring(0, colorIndex);
            } else {
                String lastColors = ChatColor.getLastColors(suffix);
                remainingText = lastColors + name.substring(endIndex);
            }
            this.team.setSuffix(remainingText.length() > 16 ? remainingText.substring(0, 16) : remainingText);
        }
        return new SimpleEntry<>(this.team, suffix);
    }

    public void remove() {
        if (this.score != null) {
            this.score.getScoreboard().resetScores(this.score.getEntry());
        }
        if (this.team != null) {
            this.team.unregister();
            this.team = null;
        }
        if (this.line >= 0 && this.line < this.scoreboard.entries.length) {
            this.scoreboard.entries[this.line] = null;
        }
    }

    public Board getScoreboard() {
        return this.scoreboard;
    }

    public String getName() {
        return this.name;
    }

    public static boolean isModernScoreboard() {
        return VersionUtil.isOrOver(1, 13, 0);
    }
}
