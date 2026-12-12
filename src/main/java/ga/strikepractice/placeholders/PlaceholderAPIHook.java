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

    public PlaceholderAPIHook(StrikePractice plugin) {
        this.plugin = plugin;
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
        ArrayList<String> lines = new ArrayList<>();
        lines.addAll(this.plugin.placeholders.playerPlaceholders.keySet());
        lines.addAll(this.plugin.placeholders.commonPlaceholders.keySet().stream()
                .map(placeholder -> placeholder.substring(1, placeholder.length() - 1))
                .collect(Collectors.toList()));
        if (this.plugin.getConfiguration().getBoolean("plain-placeholderapi-placeholders")) {
            lines.addAll(lines.stream().map(placeholder -> "plain_" + placeholder).collect(Collectors.toList()));
        }
        return lines;
    }

    public String onPlaceholderRequest(Player player, String identifier) {
        try {
            if (identifier == null) {
                return null;
            }
            if (identifier.startsWith("team_") && !identifier.contains("<")) {
                String playerName = identifier.substring(5);
                Player targetPlayer = PlayerUtil.getPlayer(playerName);
                if (targetPlayer != null) {
                    return this.getTeamPrefix(player, targetPlayer);
                }
                return "";
            }
            if (identifier.startsWith("plain_")) {
                String replacement = this.onPlaceholderRequest(player, identifier.substring(6));
                return replacement != null ? ChatColor.stripColor(replacement) : null;
            }
            String token = "<" + identifier + ">";
            if (player != null) {
                return this.plugin.getPlaceholders().replacePlaceholders(player, token, "", true);
            }
            Map<String, String> placeholders = this.plugin.getPlaceholders().getCommonPlaceholders("");
            String result = placeholders.get(token);
            if (result != null) {
                return result;
            }
        } catch (Exception failure) {
            if (SPDebugger.getDEBUG()) {
                failure.printStackTrace();
            }
        }
        return null;
    }

    public String onPlaceholderRequest(Player player, Player target, String identifier) {
        return "team".equals(identifier) ? this.getTeamPrefix(player, target) : null;
    }

    private String getTeamPrefix(Player player, Player target) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight == null) {
            Party party = Party.getParty(player);
            if (party != null) {
                fight = party.getFight();
            }
        }
        if (fight == null && KOTHCommand.koth != null) {
            fight = KOTHCommand.koth.fight;
        }
        if (fight != null) {
            if (fight.playersAreTeammates(player, target)) {
                return ScoreboardManager.team1Prefix;
            }
            if (fight.playersAreOpponents(player, target)) {
                return ScoreboardManager.team2Prefix;
            }
        }
        return "";
    }
}
