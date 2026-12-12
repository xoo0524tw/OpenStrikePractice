package ga.strikepractice.matchrecorder.replay;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.party.Party;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;

public class ReplayCommand implements CommandExecutor {
    static boolean disabled;
    private final StrikePractice plugin;

    public ReplayCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (PvPEvent.isInEvent(player) || AbstractFight.isInFight(player)) {
                this.plugin.sendMessage(player, "can-not-do-while-in-match");
            } else if (Party.getParty(player) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-party");
            } else if (!this.plugin.citizens) {
                player.sendMessage(ChatColor.RED + "Replay feature is disabled. Citizens plugin is missing!");
            } else if (args.length == 0) {
                ReplayInventoryManager.playerMatchLists.remove(player.getUniqueId());
                ReplayInventoryManager.openInventory(player, 0);
            } else if (args.length > 1 && args[1].equalsIgnoreCase("killcam")) {
                for (List<RecordedMatch> playerMatches : StrikePractice.getInstance().getRecordedMatchesManager()
                        .getRecordedDuels().values()) {
                    for (RecordedMatch recordedMatch : (Iterable<RecordedMatch>) (playerMatches)) {
                        if (recordedMatch.getUUID().toString().equals(args[0]) || recordedMatch.getUUID()
                                .toString().substring(recordedMatch.getUUID().toString().length() - 4)
                                .equalsIgnoreCase(args[0])) {
                            int duration = 30;
                            try {
                                if (args.length > 2) {
                                    duration = Integer.parseInt(args[2]);
                                }
                            } catch (Exception ignored) {
                            }
                            ReplayFight replayFight = recordedMatch.startPlayback(duration);
                            if (replayFight != null) {
                                replayFight.addSpectator(player);
                            } else {
                                this.plugin.sendMessage(player, "playback-can-not-start");
                            }
                            return true;
                        }
                    }
                }
            } else {
                ReplayInventoryManager.searchMatches(player,
                        Arrays.toString(args).replace("[", "").replace("]", "").replace(",", ""));
            }
        }
        return true;
    }

    public static void disable() {
        disabled = true;
    }
}
