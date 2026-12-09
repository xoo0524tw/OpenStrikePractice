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
    public void onInventoryClick(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player
                && var1.getCurrentItem() != null
                && var1.getClickedInventory() != null) {
            String var2 =
                    CommonUtil.translateColors(
                            StrikePractice.getInstance()
                                    .getConfiguration()
                                    .getString("playback-gui-title"));
            if (var1.getClickedInventory().getSize() == 45
                    && var1.getView().getTitle().startsWith(var2)) {
                Player var3 = (Player) var1.getWhoClicked();
                var1.setCancelled(true);
                if (var1.getCurrentItem().getType() == Material.COMPASS && var1.getSlot() == 4) {
                    SignGUI.open(
                            var3,
                            new String[] {"", "", "", "Type here"},
                            var1x -> ReplayInventoryManager.searchMatches(var3, var1x[0]));
                    return;
                }
                if (var1.getCurrentItem().getType() == Material.ARROW) {
                    if (var1.getSlot() == 26) {
                        ReplayInventoryManager.openInventory(
                                var3,
                                Integer.parseInt(
                                                var1.getView()
                                                        .getTitle()
                                                        .replace(var2 + " | Page: ", ""))
                                        + 1);
                    } else if (var1.getSlot() == 18) {
                        ReplayInventoryManager.openInventory(
                                var3,
                                Integer.parseInt(
                                                var1.getView()
                                                        .getTitle()
                                                        .replace(var2 + " | Page: ", ""))
                                        - 1);
                    }
                }
                for (RecordedMatch var5 :
                        ReplayInventoryManager.playerMatchLists.getOrDefault(
                                var3.getUniqueId(),
                                StrikePractice.getInstance()
                                        .getRecordedMatchesManager()
                                        .getRecordedDuels()
                                        .getOrDefault(var3.getUniqueId(), new ArrayList<>()))) {
                    if (ReplayInventoryManager.createMatchItem(var5)
                            .equals(var1.getCurrentItem())) {
                        ReplayFight var6 = var5.startPlayback(0);
                        if (var6 != null) {
                            Party var7 = Party.getParty(var3);
                            if (var7 != null) {
                                if (!var7.isInFight()) {
                                    for (String var9 : var7.getMembersNames()) {
                                        Player var10 = Bukkit.getPlayer(var9);
                                        if (var10 != null) {
                                            var6.addSpectator(var10);
                                        }
                                    }
                                } else {
                                    var3.closeInventory();
                                }
                            } else {
                                var6.addSpectator(var3);
                            }
                        } else {
                            StrikePractice.getInstance()
                                    .sendMessage(var3, "playback-can-not-start");
                        }
                        return;
                    }
                }
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        ReplayInventoryManager.playerMatchLists.remove(var1.getPlayer());
    }
}
