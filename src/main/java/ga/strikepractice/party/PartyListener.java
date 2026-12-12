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

    public PartyListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onChat(AsyncPlayerChatEvent event) {
        if (event.isCancelled()) {
            return;
        }

        Player player = event.getPlayer();
        Party party = Party.getParty(player);
        if (party == null) {
            return;
        }

        String format = null;
        if (!(player.hasMetadata("StrikePracticePartyChat") || event.getMessage().startsWith(format =
                this.plugin.getConfiguration().getString("party.player-chat-prefix")))) {
            return;
        }

        if (format != null) {
            event.setMessage(event.getMessage().substring(format.length()));
        }
        event.setCancelled(true);
        if (event.getMessage().isEmpty()) {
            return;
        }

        party.partyMessage(CommonUtil.translateColors(this.plugin.getConfiguration().getString("party.chat-format"))
                .replace("<player>", player.getName()).replace("<message>", event.getMessage()));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Party party = Party.getParty(player);
        if (party != null) {
            for (String playerName : party.getMembersNames()) {
                Player targetPlayer = Bukkit.getPlayer(playerName);
                if (targetPlayer != null) {
                    this.plugin.sendMessage(targetPlayer, "left-party",
                            MapUtil.mapOf("<player>", player.getName()));
                }
            }
            if (party.isInFight() && !this.plugin.getSpectatorHandler().isSpectator(player)) {
                player.setHealth(0.0);
            }
            party.getMembersNames().remove(player.getName());
            if (party.getOwner().equals(player.getName())) {
                if (party.getMembersNames().size() == 1) {
                    party.disbandParty();
                    for (String playerName : party.getMembersNames()) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "party-was-deleted");
                        }
                    }
                } else {
                    party.getMembersNames().remove(player.getName());
                    Iterator iterator = party.getMembersNames().iterator();
                    if (iterator.hasNext()) {
                        String memberName = (String) iterator.next();
                        party.setOwner(memberName);
                        for (String playerName : party.getMembersNames()) {
                            Player targetPlayer = Bukkit.getPlayer(playerName);
                            if (targetPlayer != null) {
                                this.plugin.sendMessage(targetPlayer, "party-promoted",
                                        MapUtil.mapOf("<player>", memberName));
                            }
                        }
                    }
                }
            }
        }
        player.removeMetadata("StrikePracticeParty", this.plugin);
    }
}
