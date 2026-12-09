package ga.strikepractice.placeholders;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.hostedevents.koth.KOTHCommand;
import ga.strikepractice.party.Party;
import ga.strikepractice.scoreboard.ScoreboardManager;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.SPDebugger;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Relational;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PlaceholderAPIHook extends PlaceholderExpansion implements Relational {

    private static final String IDENTIFIER = "strikepractice";

    private final StrikePractice plugin;

    public PlaceholderAPIHook(StrikePractice var1) {
        this.plugin = var1;
    }

    public String getAuthor() {
        return this.plugin.getDescription().getAuthors().toString();
    }

    public String getIdentifier() {
        return "strikepractice";
    }

    public String getRequiredPlugin() {
        return this.plugin.getDescription().getName();
    }

    public String getVersion() {
        return this.plugin.getDescription().getVersion();
    }

    public boolean persist() {
        return true;
    }

    public boolean canRegister() {
        return true;
    }

    public List<String> getPlaceholders() {
        ArrayList<String> var1 = new ArrayList<>();
        var1.addAll(this.plugin.placeholders.playerPlaceholders.keySet());
        var1.addAll(
                this.plugin.placeholders.commonPlaceholders.keySet().stream()
                        .map(var0 -> var0.substring(1, var0.length() - 1))
                        .collect(Collectors.toList()));
        if (this.plugin.getConfiguration().getBoolean("plain-placeholderapi-placeholders")) {
            var1.addAll(var1.stream().map(var0 -> "plain_" + var0).collect(Collectors.toList()));
        }
        return var1;
    }

    public String onPlaceholderRequest(Player var1, String var2) {
        try {
            if (var2 == null) {
                return null;
            }
            if (var2.startsWith("team_") && !var2.contains("<")) {
                String var8 = var2.substring(5);
                Player var9 = PlayerUtil.getPlayer(var8);
                if (var9 != null) {
                    return this.getTeamPrefix(var1, var9);
                }
                return "";
            }
            if (var2.startsWith("plain_")) {
                String var7 = this.onPlaceholderRequest(var1, var2.substring(6));
                return var7 != null ? ChatColor.stripColor(var7) : null;
            }
            String var3 = "<" + var2 + ">";
            if (var1 != null) {
                return this.plugin.getPlaceholders().replacePlaceholders(var1, var3, "", true);
            }
            Map var4 = this.plugin.getPlaceholders().getCommonPlaceholders("");
            String var5 = (String) var4.get(var3);
            if (var5 != null) {
                return var5;
            }
        } catch (Exception var6) {
            if (SPDebugger.getDEBUG()) {
                var6.printStackTrace();
            }
        }
        return null;
    }

    public String onPlaceholderRequest(Player var1, Player var2, String var3) {
        return "team".equals(var3) ? this.getTeamPrefix(var1, var2) : null;
    }

    private String getTeamPrefix(Player var1, Player var2) {
        Fight var3 = AbstractFight.getCurrentFight(var1);
        if (var3 == null) {
            Party var4 = Party.getParty(var1);
            if (var4 != null) {
                var3 = var4.getFight();
            }
        }
        if (var3 == null && KOTHCommand.koth != null) {
            var3 = KOTHCommand.koth.fight;
        }
        if (var3 != null) {
            if (var3.playersAreTeammates(var1, var2)) {
                return ScoreboardManager.team1Prefix;
            }
            if (var3.playersAreOpponents(var1, var2)) {
                return ScoreboardManager.team2Prefix;
            }
        }
        return "";
    }
}
