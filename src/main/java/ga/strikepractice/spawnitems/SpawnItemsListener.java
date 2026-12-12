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

    public SpawnItemsListener(StrikePractice plugin) {
        this.plugin = plugin;
        MIN_DELAY = plugin.getConfiguration().getLong("spawnitem-cooldown");
        if (VersionUtil.isOrOver(1, 9, 2)) {
            EventTools.HandSwapListener handSwapListener = new EventTools.HandSwapListener(eventInfo -> {
                Player player = eventInfo.player();
                if (!(player.getGameMode() != GameMode.CREATIVE && AbstractFight.getCurrentFight(player) == null
                        && !PvPEvent.isInEvent(player) && !KitEditorManager.isEditing(player))) {
                    return false;
                }

                ItemStack item = eventInfo.mainHandItem();
                ItemStack otherItem = eventInfo.offHandItem();
                for (SpawnItem spawnItem : plugin.spawnItems) {
                    if (spawnItem.getItem() != null && (spawnItem.getItem().equals(item)
                            || spawnItem.getItem().equals(otherItem))) {
                        return true;
                    }
                }
                return false;
            });
            plugin.getServer().getPluginManager().registerEvents(handSwapListener, plugin);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (!ItemStackUtil.isValid(item)) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (!(meta != null && meta.hasDisplayName())) {
            return;
        }

        Action action = event.getAction();
        if (!(action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK)) {
            return;
        }

        Player player = event.getPlayer();
        if (!(!AbstractFight.isInFight(player) && !PvPEvent.isInEvent(player))) {
            return;
        }

        UUID playerId = player.getUniqueId();
        Long lastUse = this.lastUseTimes.get(playerId);
        if ((lastUse == null ? 0L : lastUse) + MIN_DELAY > System.currentTimeMillis()) {
            this.plugin.sendMessage(player, "do-not-spam-things");
            event.setCancelled(true);
        } else {
            for (SpawnItem spawnItem : this.plugin.spawnItems) {
                ItemStack otherItem = spawnItem.getItem();
                if (otherItem != null) {
                    ItemMeta clickedMeta = otherItem.getItemMeta();
                    if (clickedMeta == null || !clickedMeta.hasDisplayName()) {
                        Bukkit.getLogger().warning("Spawn item " + spawnItem.getName()
                                + " (command: " + spawnItem.getCommand()
                                + ") does not have a proper name! It will be ignored. Please delete it with /spawnitem delete "
                                + spawnItem.getName() + " or fix it.");
                    } else if (spawnItem.getCommand() != null && otherItem.getItemMeta()
                            .getDisplayName().equals(item.getItemMeta().getDisplayName())) {
                        this.lastUseTimes.put(playerId, System.currentTimeMillis());
                        player.chat(spawnItem.getCommand());
                        event.setCancelled(true);
                        player.updateInventory();
                        return;
                    }
                }
            }
            if (this.plugin.getRematchItem() == null) {
                return;
            }

            UUID lastOpponent = this.plugin.getRematchItem().getLastOpponent(player);
            if (lastOpponent == null) {
                return;
            }

            Player targetPlayer = Bukkit.getPlayer(lastOpponent);
            if (targetPlayer == null) {
                return;
            }

            String rematchType = this.plugin.getRematchItem().getItemTemplate()
                    .getItemMeta().getDisplayName().replace("<opponent>", targetPlayer.getName());
            if (!item.getItemMeta().getDisplayName().equals(rematchType)) {
                return;
            }

            if (Party.getParty(player) == null) {
                player.chat("/duel " + targetPlayer.getName());
            } else {
                Party party = Party.getParty(targetPlayer);
                if (party == null) {
                    player.closeInventory();
                    return;
                }
                Party otherParty = Party.getParty(player);
                Player otherPlayer = Bukkit.getPlayer(party.getOwner());
                if (otherPlayer != null && party.getOwner().equals(otherPlayer.getName()) && !party.isInFight()) {
                    this.plugin.practiceUtils.openKitSelector(player,
                            new PartyVsPartyHolder(otherParty, party), BattleKitType.PARTY_VS_PARTY);
                } else {
                    this.plugin.sendMessage(player, "can-not-duel-that-party");
                    player.closeInventory();
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        ItemStack clickedItem = event.getCurrentItem();
        Player whoClicked = (Player) event.getWhoClicked();
        if (!(whoClicked.getGameMode() != GameMode.CREATIVE && AbstractFight.getCurrentFight(whoClicked) == null
                && !PvPEvent.isInEvent(whoClicked) && !KitEditorManager.isEditing(whoClicked))) {
            return;
        }

        if (event.getClick() == ClickType.NUMBER_KEY) {
            clickedItem = event.getWhoClicked().getInventory().getItem(event.getHotbarButton());
            for (SpawnItem spawnItem : this.plugin.spawnItems) {
                if (spawnItem != null && spawnItem.getItem() != null
                        && spawnItem.getSlot() == event.getHotbarButton()
                        && clickedItem != null && clickedItem.equals(spawnItem.getItem())) {
                    event.setCancelled(true);
                    return;
                }
            }
        } else {
            for (SpawnItem spawnItem : this.plugin.spawnItems) {
                if (spawnItem != null && spawnItem.getItem() != null && spawnItem.getItem().equals(clickedItem)
                        && spawnItem.getSlot() == event.getSlot()) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.lastUseTimes.remove(event.getPlayer().getUniqueId());
    }
}
