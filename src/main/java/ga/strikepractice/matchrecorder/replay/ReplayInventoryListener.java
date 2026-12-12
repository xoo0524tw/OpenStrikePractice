package ga.strikepractice.matchrecorder.replay;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.signgui.SignGUI;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;

public class ReplayInventoryListener implements Listener {
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player && event.getCurrentItem() != null
                && event.getClickedInventory() != null)) {
            return;
        }

        String playbackGuiTitle = CommonUtil.translateColors(StrikePractice.getInstance()
                .getConfiguration().getString("playback-gui-title"));
        if (!(event.getClickedInventory().getSize() == 45
                && event.getView().getTitle().startsWith(playbackGuiTitle))) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        event.setCancelled(true);
        if (event.getCurrentItem().getType() == Material.COMPASS && event.getSlot() == 4) {
            SignGUI.open(whoClicked, new String[] {"", "", "", "Type here"},
            parts -> ReplayInventoryManager.searchMatches(whoClicked, parts[0]));
            return;
        }
        if (event.getCurrentItem().getType() == Material.ARROW) {
            if (event.getSlot() == 26) {
                ReplayInventoryManager.openInventory(whoClicked, Integer.parseInt(event.getView()
                        .getTitle().replace(playbackGuiTitle + " | Page: ", "")) + 1);
            } else if (event.getSlot() == 18) {
                ReplayInventoryManager.openInventory(whoClicked, Integer.parseInt(event.getView()
                        .getTitle().replace(playbackGuiTitle + " | Page: ", "")) - 1);
            }
        }
        for (RecordedMatch recordedMatch : ReplayInventoryManager.playerMatchLists.getOrDefault(
                whoClicked.getUniqueId(), StrikePractice.getInstance().getRecordedMatchesManager()
                .getRecordedDuels().getOrDefault(whoClicked.getUniqueId(), new ArrayList<>()))) {
            if (ReplayInventoryManager.createMatchItem(recordedMatch).equals(event.getCurrentItem())) {
                ReplayFight replayFight = recordedMatch.startPlayback(0);
                if (replayFight != null) {
                    Party party = Party.getParty(whoClicked);
                    if (party != null) {
                        if (!party.isInFight()) {
                            for (String playerName : party.getMembersNames()) {
                                Player player = Bukkit.getPlayer(playerName);
                                if (player != null) {
                                    replayFight.addSpectator(player);
                                }
                            }
                        } else {
                            whoClicked.closeInventory();
                        }
                    } else {
                        replayFight.addSpectator(whoClicked);
                    }
                } else {
                    StrikePractice.getInstance().sendMessage(whoClicked, "playback-can-not-start");
                }
                return;
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        ReplayInventoryManager.playerMatchLists.remove(event.getPlayer());
    }
}
