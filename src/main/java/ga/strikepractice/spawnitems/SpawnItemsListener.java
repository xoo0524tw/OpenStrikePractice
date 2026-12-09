package ga.strikepractice.spawnitems;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.party.holders.PartyVsPartyHolder;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.tools.EventTools;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.VersionUtil;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpawnItemsListener implements Listener {

    private final Map<UUID, Long> lastUseTimes = new HashMap<>();

    private static long MIN_DELAY;

    private final StrikePractice plugin;

    public SpawnItemsListener(StrikePractice var1) {
        this.plugin = var1;
        MIN_DELAY = var1.getConfiguration().getLong("spawnitem-cooldown");
        if (VersionUtil.isOrOver(1, 9, 2)) {
            EventTools.HandSwapListener var2 =
                    new EventTools.HandSwapListener(
                            var1x -> {
                                Player var2x = var1x.player();
                                if (var2x.getGameMode() != GameMode.CREATIVE
                                        && AbstractFight.getCurrentFight(var2x) == null
                                        && !PvPEvent.isInEvent(var2x)
                                        && !KitEditorManager.isEditing(var2x)) {
                                    ItemStack var3 = var1x.mainHandItem();
                                    ItemStack var4 = var1x.offHandItem();
                                    for (SpawnItem var6 : var1.spawnItems) {
                                        if (var6.getItem() != null
                                                && (var6.getItem().equals(var3)
                                                        || var6.getItem().equals(var4))) {
                                            return true;
                                        }
                                    }
                                    return false;
                                } else {
                                    return false;
                                }
                            });
            var1.getServer().getPluginManager().registerEvents(var2, var1);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent var1) {
        ItemStack var2 = var1.getItem();
        if (ItemStackUtil.isValid(var2)) {
            ItemMeta var3 = var2.getItemMeta();
            if (var3 != null && var3.hasDisplayName()) {
                Action var4 = var1.getAction();
                if (var4 == Action.RIGHT_CLICK_AIR || var4 == Action.RIGHT_CLICK_BLOCK) {
                    Player var5 = var1.getPlayer();
                    if (!AbstractFight.isInFight(var5) && !PvPEvent.isInEvent(var5)) {
                        UUID var6 = var5.getUniqueId();
                        Long var7 = this.lastUseTimes.get(var6);
                        if ((var7 == null ? 0L : var7) + MIN_DELAY > System.currentTimeMillis()) {
                            this.plugin.sendMessage(var5, "do-not-spam-things");
                            var1.setCancelled(true);
                        } else {
                            for (SpawnItem var9 : this.plugin.spawnItems) {
                                ItemStack var10 = var9.getItem();
                                if (var10 != null) {
                                    ItemMeta var11 = var10.getItemMeta();
                                    if (var11 == null || !var11.hasDisplayName()) {
                                        Bukkit.getLogger()
                                                .warning(
                                                        "Spawn item "
                                                                + var9.getName()
                                                                + " (command: "
                                                                + var9.getCommand()
                                                                + ") does not have a proper name! It will be ignored. Please delete it with /spawnitem delete "
                                                                + var9.getName()
                                                                + " or fix it.");
                                    } else if (var9.getCommand() != null
                                            && var10.getItemMeta()
                                                    .getDisplayName()
                                                    .equals(var2.getItemMeta().getDisplayName())) {
                                        this.lastUseTimes.put(var6, System.currentTimeMillis());
                                        var5.chat(var9.getCommand());
                                        var1.setCancelled(true);
                                        var5.updateInventory();
                                        return;
                                    }
                                }
                            }
                            if (this.plugin.getRematchItem() != null) {
                                UUID var14 = this.plugin.getRematchItem().getLastOpponent(var5);
                                if (var14 != null) {
                                    Player var15 = Bukkit.getPlayer(var14);
                                    if (var15 != null) {
                                        String var16 =
                                                this.plugin
                                                        .getRematchItem()
                                                        .getItemTemplate()
                                                        .getItemMeta()
                                                        .getDisplayName()
                                                        .replace("<opponent>", var15.getName());
                                        if (var2.getItemMeta().getDisplayName().equals(var16)) {
                                            if (Party.getParty(var5) == null) {
                                                var5.chat("/duel " + var15.getName());
                                            } else {
                                                Party var17 = Party.getParty(var15);
                                                if (var17 == null) {
                                                    var5.closeInventory();
                                                    return;
                                                }
                                                Party var12 = Party.getParty(var5);
                                                Player var13 = Bukkit.getPlayer(var17.getOwner());
                                                if (var13 != null
                                                        && var17.getOwner().equals(var13.getName())
                                                        && !var17.isInFight()) {
                                                    this.plugin.practiceUtils.openKitSelector(
                                                            var5,
                                                            new PartyVsPartyHolder(var12, var17),
                                                            BattleKitType.PARTY_VS_PARTY);
                                                } else {
                                                    this.plugin.sendMessage(
                                                            var5, "can-not-duel-that-party");
                                                    var5.closeInventory();
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent var1) {
        ItemStack var2 = var1.getCurrentItem();
        Player var3 = (Player) var1.getWhoClicked();
        if (var3.getGameMode() != GameMode.CREATIVE
                && AbstractFight.getCurrentFight(var3) == null
                && !PvPEvent.isInEvent(var3)
                && !KitEditorManager.isEditing(var3)) {
            if (var1.getClick() == ClickType.NUMBER_KEY) {
                var2 = var1.getWhoClicked().getInventory().getItem(var1.getHotbarButton());
                for (SpawnItem var5 : this.plugin.spawnItems) {
                    if (var5 != null
                            && var5.getItem() != null
                            && var5.getSlot() == var1.getHotbarButton()
                            && var2 != null
                            && var2.equals(var5.getItem())) {
                        var1.setCancelled(true);
                        return;
                    }
                }
            } else {
                for (SpawnItem var8 : this.plugin.spawnItems) {
                    if (var8 != null
                            && var8.getItem() != null
                            && var8.getItem().equals(var2)
                            && var8.getSlot() == var1.getSlot()) {
                        var1.setCancelled(true);
                        return;
                    }
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        this.lastUseTimes.remove(var1.getPlayer().getUniqueId());
    }
}
