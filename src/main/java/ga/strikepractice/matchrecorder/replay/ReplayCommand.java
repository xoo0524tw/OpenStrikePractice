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

    public ReplayCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (PvPEvent.isInEvent(var5) || AbstractFight.isInFight(var5)) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-match");
            } else if (Party.getParty(var5) != null) {
                this.plugin.sendMessage(var5, "can-not-do-while-in-party");
            } else if (!this.plugin.citizens) {
                var5.sendMessage(
                        ChatColor.RED + "Replay feature is disabled. Citizens plugin is missing!");
            } else if (var4.length == 0) {
                ReplayInventoryManager.playerMatchLists.remove(var5.getUniqueId());
                ReplayInventoryManager.openInventory(var5, 0);
            } else if (var4.length > 1 && var4[1].equalsIgnoreCase("killcam")) {
                for (List var7 :
                        StrikePractice.getInstance()
                                .getRecordedMatchesManager()
                                .getRecordedDuels()
                                .values()) {
                    for (RecordedMatch var9 : (Iterable<RecordedMatch>) (var7)) {
                        if (var9.getUUID().toString().equals(var4[0])
                                || var9.getUUID()
                                        .toString()
                                        .substring(var9.getUUID().toString().length() - 4)
                                        .equalsIgnoreCase(var4[0])) {
                            int var10 = 30;
                            try {
                                if (var4.length > 2) {
                                    var10 = Integer.parseInt(var4[2]);
                                }
                            } catch (Exception var12) {
                            }
                            ReplayFight var11 = var9.startPlayback(var10);
                            if (var11 != null) {
                                var11.addSpectator(var5);
                            } else {
                                this.plugin.sendMessage(var5, "playback-can-not-start");
                            }
                            return true;
                        }
                    }
                }
            } else {
                ReplayInventoryManager.searchMatches(
                        var5,
                        Arrays.toString(var4).replace("[", "").replace("]", "").replace(",", ""));
            }
        }
        return true;
    }

    public static void disable() {
        disabled = true;
    }
}
