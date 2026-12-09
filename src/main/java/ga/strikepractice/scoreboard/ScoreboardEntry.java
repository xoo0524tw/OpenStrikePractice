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

    public ScoreboardEntry(Board var1, String var2, int var3) {
        this.scoreboard = var1;
        this.line = var3;
        this.name = var2;
    }

    public void updateText(String var1) {
        if (this.team != null && isModernScoreboard()) {
            if (!this.name.equals(var1)) {
                this.team.setPrefix(var1);
                this.name = var1;
            }
        } else {
            if (this.team != null) {
                this.remove();
            }
            this.createEntry(var1);
        }
    }

    public void createEntry(String var1) {
        this.name = var1;
        Entry var2 = this.createTeam(var1);
        String var3 = (String) var2.getValue();
        this.team = (Team) var2.getKey();
        this.team.addEntry(var3);
        this.score = this.scoreboard.getObjective().getScore(var3);
        this.score.setScore(this.line);
        this.scoreboard.entries[this.line] = this;
    }

    private Entry<Team, String> createTeam(String var1) {
        String var2 = "spracteam-" + this.scoreboard.newId();
        if (isModernScoreboard()) {
            Team var11 = this.scoreboard.getScoreboard().registerNewTeam(var2);
            var11.setPrefix(var1);
            var11.setSuffix("");
            return new SimpleEntry<>(var11, COLOR_ENTRIES[this.line]);
        }
        if (var1.length() <= 40) {
            StringBuilder var3 = new StringBuilder(ChatColor.RESET.toString()).append(var1);
            while (var3.length() <= 40) {
                var3.append(ChatColor.values()[RANDOM.nextInt(COLOR_COUNT)].toString());
            }
            var1 = var3.toString();
        } else {
            var1 = ChatColor.RESET + var1;
        }
        String var10 = var1.substring(0, 16);
        int var4 = var10.lastIndexOf(167);
        String var5;
        int var6;
        if (var4 >= 14) {
            var10 = var10.substring(0, var4);
            String var7 = ChatColor.getLastColors(var1.substring(0, 17));
            var6 = var4 + 2 + 16 - var7.length();
            var5 = var7 + var1.substring(var4 + 2, var6);
        } else {
            String var13 = ChatColor.getLastColors(var10);
            var6 = 32 - var13.length();
            var5 = var13 + var1.substring(16, var6);
        }
        this.team = this.scoreboard.getScoreboard().registerNewTeam(var2);
        this.team.setPrefix(var10);
        if (var1.length() > 32) {
            var4 = var5.lastIndexOf(167);
            String var14;
            if (var4 >= 14) {
                String var8 = ChatColor.getLastColors(var1.substring(0, var6 + 1));
                var14 = var8 + var1.substring(var10.length() + var4 + 2);
                var5 = var5.substring(0, var4);
            } else {
                String var15 = ChatColor.getLastColors(var5);
                var14 = var15 + var1.substring(var6);
            }
            this.team.setSuffix(var14.length() > 16 ? var14.substring(0, 16) : var14);
        }
        return new SimpleEntry<>(this.team, var5);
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
