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

    public PartySettingsListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onClick(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player) {
            final Player var2 = (Player) var1.getWhoClicked();
            if (var1.getView()
                    .getTitle()
                    .equals(
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("party-settings-title")))) {
                if (var1.getClickedInventory() != null
                        && var1.getClickedInventory().equals(var2.getInventory())) {
                    return;
                }
                if (ItemStackUtil.isValid(var1.getCurrentItem())) {
                    var1.setCancelled(true);
                    ItemStack var3 = var1.getCurrentItem();
                    Party var4 = Party.getParty(var2);
                    if (var4 == null || !var4.getOwner().equals(var2.getName())) {
                        var2.closeInventory();
                        return;
                    }
                    if (var3.getType() != Material.ENCHANTED_BOOK
                            && var3.getType() != Material.BOOK) {
                        if (var3.getType() != Material.CHEST
                                && var3.getType() != Material.ENDER_CHEST) {
                            if (var3.getType() == Material.SKULL_ITEM) {
                                if (var1.getClick() == ClickType.LEFT
                                        || var1.getClick() == ClickType.SHIFT_LEFT) {
                                    int var5 = var4.getSettings().getMaxPlayerLimit() + 1;
                                    int var6 = this.getMaxPartySize(var2);
                                    if (var5 <= var6) {
                                        var4.getSettings().setMaxPlayerLimit(var5);
                                        var4.getSettings().updateMenu();
                                    } else {
                                        this.plugin.sendMessage(var2, "no-party-limit-bypass");
                                        var2.closeInventory();
                                    }
                                } else if ((var1.getClick() == ClickType.RIGHT
                                                || var1.getClick() == ClickType.SHIFT_RIGHT)
                                        && var4.getSettings().getMaxPlayerLimit() > 1) {
                                    var4.getSettings()
                                            .setMaxPlayerLimit(
                                                    var4.getSettings().getMaxPlayerLimit() - 1);
                                    var4.getSettings().updateMenu();
                                }
                            }
                        } else if (!PermissionsManager.hasPermission(var2, Permission.OPEN_PARTY)) {
                            this.plugin.sendMessage(var2, "no-permission");
                        } else {
                            var4.getSettings().setOpenParty(!var4.getSettings().isOpenParty());
                            var4.getSettings().updateMenu();
                        }
                    } else {
                        if (!PermissionsManager.hasPermission(var2, Permission.PUBLIC_PARTY)) {
                            this.plugin.sendMessage(var2, "public-party-no-permission");
                            var2.closeInventory();
                            return;
                        }
                        var4.getSettings().setPublicParty(!var4.getSettings().isPublicParty());
                        var4.getSettings().updateMenu();
                        if (!var4.getSettings().isPublicParty()) {
                            this.plugin.sendMessage(var2, "public-party-off");
                            if (var4.getBroadcastTask() != null) {
                                var4.getBroadcastTask().cancel();
                                var4.setBroadcastTask(null);
                            }
                            return;
                        }
                        this.plugin.sendMessage(var2, "public-party-on");
                        var4.setBroadcastTask(
                                (new BukkitRunnable() {

                                            final int broadcastInterval =
                                                    PartySettingsListener.this
                                                            .plugin
                                                            .getConfiguration()
                                                            .getInt("public-party-broadcast-time");

                                            int counter = this.broadcastInterval;

                                            public void run() {
                                                this.counter++;
                                                Party var1x = Party.getParty(var2);
                                                if (var1x == null
                                                        || !var1x.getSettings().isPublicParty()
                                                        || !var1x.getOwner().equals(var2.getName())
                                                        || !var2.isOnline()) {
                                                    this.cancel();
                                                } else if (this.counter > this.broadcastInterval) {
                                                    this.counter = 0;
                                                    for (Player var3x : Bukkit.getOnlinePlayers()) {
                                                        if (Bukkit.getPlayer(var3x.getUniqueId())
                                                                        != null
                                                                && PartySettingsListener.this
                                                                        .canChangePartyLimit(
                                                                                var3x, var1x)
                                                                && PartySettingsListener.this
                                                                        .canJoinPublicParty(
                                                                                var3x)) {
                                                            PartySettingsListener.this.plugin
                                                                    .sendMessage(
                                                                            var3x,
                                                                            "public-party-broadcast",
                                                                            MapUtil.mapOf(
                                                                                    "<player>",
                                                                                    var2
                                                                                            .getName()));
                                                        }
                                                    }
                                                }
                                            }
                                        })
                                        .runTaskTimerAsynchronously(this.plugin, 20L, 20L));
                    }
                }
            }
        }
    }

    private boolean canChangePartyLimit(Player var1, Party var2) {
        Party var3 = Party.getParty(var1);
        return var3 == null || var3 != var2;
    }

    private boolean canJoinPublicParty(Player var1) {
        return !PvPEvent.isInEvent(var1) && AbstractFight.getCurrentFight(var1) == null;
    }

    private int getMaxPartySize(Player var1) {
        return this.maxPartySizes.computeIfAbsent(
                var1.getUniqueId(),
                var1x -> {
                    if (!var1.hasPermission("*")
                            && !PermissionsManager.hasPermission(var1, Permission.PARTY_LIMIT)) {
                        for (int var2 = 100; var2 >= 1; var2--) {
                            if (var1.hasPermission("strikepractice.partylimit.maxvalue." + var2)) {
                                return var2;
                            }
                        }
                        return 1;
                    } else {
                        return Integer.MAX_VALUE;
                    }
                });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        this.maxPartySizes.remove(var1.getPlayer().getUniqueId());
    }
}
