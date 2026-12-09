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

    public FightInventoryListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onClick(InventoryClickEvent var1) {
        ItemStack var2 = var1.getCurrentItem();
        if (var1.getWhoClicked() instanceof Player
                && var2 != null
                && var1.getInventory() != null
                && var1.getInventory().getHolder() != null) {
            if (var1.getInventory().getHolder() instanceof FightInventoryHolder) {
                var1.setCancelled(true);
                if (var2.hasItemMeta() && var2.getItemMeta().hasDisplayName()) {
                    Player var3 = (Player) var1.getWhoClicked();
                    var3.closeInventory();
                    if (var1.getSlot()
                            == this.plugin
                                    .getConfiguration()
                                    .getInt("fight-inventory.next-inventory-slot")) {
                        FightInventory var4 =
                                ((FightInventoryHolder) var1.getInventory().getHolder())
                                        .getFightInventory();
                        if (var4 != null && var4.getNextInventory() != null) {
                            var3.openInventory(var4.getNextInventory().build(var3));
                        } else {
                            this.plugin.sendMessage(var3, "invalid-inventory");
                        }
                    } else if (var2.getType() == Material.PAPER) {
                        if (!AbstractFight.isInFight(var3)
                                && !StrikePractice.getAPI().isInEvent(var3)) {
                            for (List var5 :
                                    this.plugin
                                            .getRecordedMatchesManager()
                                            .getRecordedDuels()
                                            .values()) {
                                for (RecordedMatch var7 : (Iterable<RecordedMatch>) (var5)) {
                                    if (ReplayInventoryManager.createMatchItem(var7).equals(var2)) {
                                        ReplayFight var8 = var7.startPlayback(0);
                                        if (var8 != null) {
                                            Party var9 = Party.getParty(var3);
                                            if (var9 != null) {
                                                if (!var9.isInFight()) {
                                                    for (String var11 : var9.getMembersNames()) {
                                                        Player var12 = PlayerUtil.getPlayer(var11);
                                                        if (var12 != null) {
                                                            var8.addSpectator(var12);
                                                        }
                                                    }
                                                } else {
                                                    var3.closeInventory();
                                                }
                                            } else {
                                                var8.addSpectator(var3);
                                            }
                                        } else {
                                            this.plugin.sendMessage(var3, "playback-can-not-start");
                                        }
                                        return;
                                    }
                                }
                            }
                        } else {
                            var3.closeInventory();
                        }
                    }
                }
            }
        }
    }
}
