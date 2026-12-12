package ga.strikepractice.fightinventory;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.matchrecorder.replay.ReplayFight;
import ga.strikepractice.matchrecorder.replay.ReplayInventoryManager;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.PlayerUtil;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class FightInventoryListener implements Listener {
    private final StrikePractice plugin;

    public FightInventoryListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        ItemStack clickedItem = event.getCurrentItem();
        if (!(event.getWhoClicked() instanceof Player && clickedItem != null
                && event.getInventory() != null && event.getInventory().getHolder() != null)) {
            return;
        }

        if (!(event.getInventory().getHolder() instanceof FightInventoryHolder)) {
            return;
        }

        event.setCancelled(true);
        if (!(clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasDisplayName())) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        whoClicked.closeInventory();
        if (event.getSlot() == this.plugin.getConfiguration().getInt("fight-inventory.next-inventory-slot")) {
            FightInventory fightInventory =
                    ((FightInventoryHolder) event.getInventory().getHolder()).getFightInventory();
            if (fightInventory != null && fightInventory.getNextInventory() != null) {
                whoClicked.openInventory(fightInventory.getNextInventory().build(whoClicked));
            } else {
                this.plugin.sendMessage(whoClicked, "invalid-inventory");
            }
            return;
        }
        if (clickedItem.getType() != Material.PAPER) {
            return;
        }
        if (AbstractFight.isInFight(whoClicked) || StrikePractice.getAPI().isInEvent(whoClicked)) {
            whoClicked.closeInventory();
            return;
        }
        for (List<RecordedMatch> recordedMatches
                : this.plugin.getRecordedMatchesManager().getRecordedDuels().values()) {
            for (RecordedMatch recordedMatch : (Iterable<RecordedMatch>) (recordedMatches)) {
                if (ReplayInventoryManager.createMatchItem(recordedMatch).equals(clickedItem)) {
                    startReplay(whoClicked, recordedMatch);
                    return;
                }
            }
        }
    }

    private void startReplay(Player whoClicked, RecordedMatch recordedMatch) {
        ReplayFight replayFight = recordedMatch.startPlayback(0);
        if (replayFight == null) {
            this.plugin.sendMessage(whoClicked, "playback-can-not-start");
            return;
        }
        Party party = Party.getParty(whoClicked);
        if (party == null) {
            replayFight.addSpectator(whoClicked);
            return;
        }
        if (party.isInFight()) {
            whoClicked.closeInventory();
            return;
        }
        for (String playerName : party.getMembersNames()) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                replayFight.addSpectator(player);
            }
        }

    }

}
