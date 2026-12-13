package ga.strikepractice.party;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PartySettingsListener implements Listener {
    private final StrikePractice plugin;

    private final Map<UUID, Integer> maxPartySizes = new HashMap<>();

    public PartySettingsListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        final Player whoClicked = (Player) event.getWhoClicked();
        if (!event.getView().getTitle().equals(CommonUtil.translateColors(this.plugin.getConfiguration()
                .getString("party-settings-title")))) {
            return;
        }

        if (event.getClickedInventory() != null && event.getClickedInventory().equals(whoClicked.getInventory())) {
            return;
        }
        if (!ItemStackUtil.isValid(event.getCurrentItem())) {
            return;
        }

        event.setCancelled(true);
        ItemStack clickedItem = event.getCurrentItem();
        Party party = Party.getParty(whoClicked);
        if (party == null || !party.getOwner().equals(whoClicked.getName())) {
            whoClicked.closeInventory();
            return;
        }
        if (clickedItem.getType() != Material.ENCHANTED_BOOK && clickedItem.getType() != Material.BOOK) {
            if (clickedItem.getType() != Material.CHEST && clickedItem.getType() != Material.ENDER_CHEST) {
                if (clickedItem.getType() != Material.SKULL_ITEM) {
                    return;
                }

                if (event.getClick() == ClickType.LEFT || event.getClick() == ClickType.SHIFT_LEFT) {
                    int maxPlayers = party.getSettings().getMaxPlayerLimit() + 1;
                    int maxPartySize = this.getMaxPartySize(whoClicked);
                    if (maxPlayers <= maxPartySize) {
                        party.getSettings().setMaxPlayerLimit(maxPlayers);
                        party.getSettings().updateMenu();
                    } else {
                        this.plugin.sendMessage(whoClicked, "no-party-limit-bypass");
                        whoClicked.closeInventory();
                    }
                } else if ((event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT)
                        && party.getSettings().getMaxPlayerLimit() > 1) {
                    party.getSettings().setMaxPlayerLimit(party.getSettings().getMaxPlayerLimit() - 1);
                    party.getSettings().updateMenu();
                }
            } else if (!PermissionsManager.hasPermission(whoClicked, Permission.OPEN_PARTY)) {
                this.plugin.sendMessage(whoClicked, "no-permission");
            } else {
                party.getSettings().setOpenParty(!party.getSettings().isOpenParty());
                party.getSettings().updateMenu();
            }
        } else {
            if (!PermissionsManager.hasPermission(whoClicked, Permission.PUBLIC_PARTY)) {
                this.plugin.sendMessage(whoClicked, "public-party-no-permission");
                whoClicked.closeInventory();
                return;
            }
            party.getSettings().setPublicParty(!party.getSettings().isPublicParty());
            party.getSettings().updateMenu();
            if (!party.getSettings().isPublicParty()) {
                this.plugin.sendMessage(whoClicked, "public-party-off");
                if (party.getBroadcastTask() != null) {
                    party.getBroadcastTask().cancel();
                    party.setBroadcastTask(null);
                }
                return;
            }
            this.plugin.sendMessage(whoClicked, "public-party-on");
            party.setBroadcastTask((new BukkitRunnable() {
                final int broadcastInterval = PartySettingsListener.this.plugin.getConfiguration()
                        .getInt("public-party-broadcast-time");

                int counter = this.broadcastInterval;

                public void run() {
                    this.counter++;
                    Party party = Party.getParty(whoClicked);
                    if (party == null || !party.getSettings().isPublicParty()
                            || !party.getOwner().equals(whoClicked.getName()) || !whoClicked.isOnline()) {
                        this.cancel();
                    } else if (this.counter > this.broadcastInterval) {
                        this.counter = 0;
                        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                            if (Bukkit.getPlayer(onlinePlayer.getUniqueId()) != null
                                    && PartySettingsListener.this.canChangePartyLimit(onlinePlayer, party)
                                    && PartySettingsListener.this.canJoinPublicParty(onlinePlayer)) {
                                PartySettingsListener.this.plugin.sendMessage(onlinePlayer,
                                        "public-party-broadcast", MapUtil.mapOf("<player>", whoClicked.getName()));
                            }
                        }
                    }
                }
            }).runTaskTimerAsynchronously(this.plugin, 20L, 20L));
        }
    }

    private boolean canChangePartyLimit(Player player, Party party) {
        Party otherParty = Party.getParty(player);
        return otherParty == null || otherParty != party;
    }

    private boolean canJoinPublicParty(Player player) {
        return !PvPEvent.isInEvent(player) && AbstractFight.getCurrentFight(player) == null;
    }

    private int getMaxPartySize(Player player) {
        return this.maxPartySizes.computeIfAbsent(player.getUniqueId(), playerId -> {
            if (!(!player.hasPermission("*")
                    && !PermissionsManager.hasPermission(player, Permission.PARTY_LIMIT_BYPASS))) {
                return Integer.MAX_VALUE;
            }

            for (int index = 100; index >= 1; index--) {
                if (player.hasPermission("strikepractice.partylimit.maxvalue." + index)) {
                    return index;
                }
            }
            return 1;
        });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.maxPartySizes.remove(event.getPlayer().getUniqueId());
    }
}
