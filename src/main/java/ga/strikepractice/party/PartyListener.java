package ga.strikepractice.party;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Iterator;

public class PartyListener implements Listener {
    private final StrikePractice plugin;

    public PartyListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onChat(AsyncPlayerChatEvent var1) {
        if (!var1.isCancelled()) {
            Player var2 = var1.getPlayer();
            Party var3 = Party.getParty(var2);
            if (var3 != null) {
                String var4 = null;
                if (var2.hasMetadata("StrikePracticePartyChat")
                        || var1.getMessage()
                                .startsWith(
                                        var4 =
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("party.player-chat-prefix"))) {
                    if (var4 != null) {
                        var1.setMessage(var1.getMessage().substring(var4.length()));
                    }
                    var1.setCancelled(true);
                    if (!var1.getMessage().isEmpty()) {
                        var3.partyMessage(
                                CommonUtil.translateColors(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("party.chat-format"))
                                        .replace("<player>", var2.getName())
                                        .replace("<message>", var1.getMessage()));
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent var1) {
        Player var2 = var1.getPlayer();
        Party var3 = Party.getParty(var2);
        if (var3 != null) {
            for (String var5 : var3.getMembersNames()) {
                Player var6 = Bukkit.getPlayer(var5);
                if (var6 != null) {
                    this.plugin.sendMessage(
                            var6, "left-party", MapUtil.mapOf("<player>", var2.getName()));
                }
            }
            if (var3.isInFight() && !this.plugin.getSpectatorHandler().isSpectator(var2)) {
                var2.setHealth(0.0);
            }
            var3.getMembersNames().remove(var2.getName());
            if (var3.getOwner().equals(var2.getName())) {
                if (var3.getMembersNames().size() == 1) {
                    var3.disbandParty();
                    for (String var11 : var3.getMembersNames()) {
                        Player var13 = Bukkit.getPlayer(var11);
                        if (var13 != null) {
                            this.plugin.sendMessage(var13, "party-was-deleted");
                        }
                    }
                } else {
                    var3.getMembersNames().remove(var2.getName());
                    Iterator var10 = var3.getMembersNames().iterator();
                    if (var10.hasNext()) {
                        String var12 = (String) var10.next();
                        var3.setOwner(var12);
                        for (String var7 : var3.getMembersNames()) {
                            Player var8 = Bukkit.getPlayer(var7);
                            if (var8 != null) {
                                this.plugin.sendMessage(
                                        var8, "party-promoted", MapUtil.mapOf("<player>", var12));
                            }
                        }
                    }
                }
            }
        }
        var2.removeMetadata("StrikePracticeParty", this.plugin);
    }
}
