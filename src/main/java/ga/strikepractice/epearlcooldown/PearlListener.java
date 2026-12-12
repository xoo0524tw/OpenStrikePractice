package ga.strikepractice.epearlcooldown;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerInventory;

import org.bukkit.Material;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PearlListener implements Listener {
    private final StrikePractice plugin;
    private final boolean modifyExpLevel;
    private final boolean changeItemName;

    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public PearlListener(StrikePractice plugin) {
        this.plugin = plugin;
        this.modifyExpLevel = plugin.getConfiguration().getBoolean("enderpearl-cooldown.modify-exp-level")
                && !PlayerInventory.isInventoryModDisabled();
        this.changeItemName = plugin.getConfiguration().getBoolean("enderpearl-cooldown.change-item-name")
                && !PlayerInventory.isInventoryModDisabled();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.cooldowns.remove(event.getPlayer().getUniqueId());
        if (!this.changeItemName) {
            return;
        }

        for (ItemStack item : event.getPlayer().getInventory().getContents()) {
            if (item != null && item.getType() == Material.ENDER_PEARL && item.hasItemMeta()) {
                ItemMeta meta = item.getItemMeta();
                meta.setDisplayName(null);
                item.setItemMeta(meta);
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (this.modifyExpLevel) {
            event.getPlayer().setLevel(0);
            event.getPlayer().setExp(0.0F);
        }
    }

    @EventHandler
    public void onLaunch(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (player.hasMetadata("StrikePracticeProtected") && event.getItem() != null
                && event.getItem().getType().equals(Material.ENDER_PEARL)) {
            event.setCancelled(true);
        } else {
            if (!(event.getItem() != null && event.getItem().getType() == Material.ENDER_PEARL
                    && (event.getAction() == Action.RIGHT_CLICK_AIR
                    || event.getAction() == Action.RIGHT_CLICK_BLOCK))) {
                return;
            }

            Long lastUse = this.cooldowns.get(player.getUniqueId());
            if (lastUse == null) {
                return;
            }

            double cooldownMillis = PearlManager.getCooldown(player) * 1000.0;
            double now = System.currentTimeMillis();
            if (!(lastUse.longValue() + cooldownMillis > now)) {
                return;
            }

            event.setCancelled(true);
            double remainingMillis = (lastUse.longValue() + cooldownMillis - now) / 1000.0;
            this.plugin.sendMessage(player, "cooldown-message",
                    MapUtil.mapOf("<time>", PearlManager.getFormat().format(remainingMillis)));
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof EnderPearl && event.getEntity().getShooter() instanceof Player)) {
            return;
        }

        Player shooter = (Player) event.getEntity().getShooter();
        this.cooldowns.put(shooter.getUniqueId(), System.currentTimeMillis());
        if (this.changeItemName || this.modifyExpLevel) {
            new PearlListener.CooldownDisplayTask(shooter);
        }
        StrikePractice.getInstance().getClientManager().sendCooldown(shooter,
                "Enderpearl", Material.ENDER_PEARL, (long) (PearlManager.getCooldown(shooter) * 1000.0));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(PlayerPickupItemEvent event) {
        this.updateItem(event.getItem().getItemStack(), event.getPlayer());
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getNewSlot());
        if (item != null && item.getType() == Material.ENDER_PEARL) {
            this.updateItem(item, player);
        }
    }

    private void updateItem(ItemStack item, Player player) {
        if (!this.changeItemName) {
            return;
        }

        if (item.getType() != Material.ENDER_PEARL) {
            return;
        }

        Long lastUse = this.cooldowns.get(player.getUniqueId());
        if (lastUse != null) {
            double cooldownMillis = PearlManager.getCooldown(player) * 1000.0;
            double now = System.currentTimeMillis();
            if (lastUse.longValue() + cooldownMillis > now) {
                double remainingMillis = (lastUse.longValue() + cooldownMillis - now) / 1000.0;
                item.setItemMeta(this.applyCooldownName(item, PearlManager.getFormat().format(remainingMillis)));
                player.updateInventory();
                return;
            }
        }
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(null);
        item.setItemMeta(meta);
        player.updateInventory();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem != null && clickedItem.getType() == Material.ENDER_PEARL && this.changeItemName) {
            ItemMeta meta = clickedItem.getItemMeta();
            meta.setDisplayName(null);
            clickedItem.setItemMeta(meta);
        }
    }

    private ItemMeta applyCooldownName(ItemStack item, String name) {
        String displayName = CommonUtil.translateColors(PearlManager.getPearlName());
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(displayName.replace("<time>", name));
        return meta;
    }

    public boolean hasCooldown(Player player) {
        return this.cooldowns.containsKey(player.getUniqueId());
    }

    public Long getCooldown(Player player) {
        return this.cooldowns.get(player.getUniqueId());
    }

    public void removeCooldown(Player player) {
        this.cooldowns.remove(player.getUniqueId());
    }

    public String getCooldownFormatted(Player player) {
        Long lastUse = this.cooldowns.get(player.getUniqueId());
        if (lastUse != null) {
            double cooldownMillis = PearlManager.getCooldown(player) * 1000.0;
            double now = System.currentTimeMillis();
            if (lastUse.longValue() + cooldownMillis > now) {
                double remainingMillis = (lastUse.longValue() + cooldownMillis - now) / 1000.0;
                return PearlManager.getFormat().format(remainingMillis);
            }
        }
        return "--";
    }

    private long getCooldownRemainingMs(Player player) {
        Long lastUse = this.cooldowns.get(player.getUniqueId());
        if (lastUse != null) {
            double cooldownMillis = PearlManager.getCooldown(player) * 1000.0;
            long now = System.currentTimeMillis();
            if (lastUse.longValue() + cooldownMillis > now) {
                return (long) (lastUse.longValue() + cooldownMillis - now);
            }
        }
        return 0L;
    }

    private class CooldownDisplayTask extends BukkitRunnable {
        private Player player;
        private int counter;

        public CooldownDisplayTask(Player player) {
            this.player = player;
            this.counter = PearlManager.getInterval();
            this.runTaskTimerAsynchronously(PearlListener.this.plugin, 0L, 1L);
        }

        public void run() {
            if (this.player != null && this.player.isOnline()) {
                long cooldownRemainingMs = PearlListener.this.getCooldownRemainingMs(this.player);
                if (PearlListener.this.modifyExpLevel) {
                    this.player.setLevel((int) (cooldownRemainingMs / 1000L));
                    double cooldownMillis = PearlManager.getCooldown(this.player) * 1000.0;
                    if (cooldownMillis > 0.0) {
                        this.player.setExp((float) (cooldownRemainingMs / cooldownMillis));
                    } else {
                        this.player.setExp(0.0F);
                    }
                }
                this.counter--;
                if (this.counter != 0) {
                    return;
                }

                this.counter = PearlManager.getInterval();
                if (this.player.getItemInHand().getType() != Material.ENDER_PEARL) {
                    return;
                }

                Long lastUse = PearlListener.this.cooldowns.get(this.player.getUniqueId());
                if (lastUse != null) {
                    if (cooldownRemainingMs > 0L) {
                        if (!PearlListener.this.changeItemName) {
                            return;
                        }

                        double seconds = cooldownRemainingMs / 1000L;
                        String format = PearlManager.getFormat().format(seconds);
                        for (ItemStack item : this.player.getInventory().getContents()) {
                            if (item != null && item.getType() == Material.ENDER_PEARL) {
                                item.setItemMeta(PearlListener.this.applyCooldownName(item, format));
                            }
                        }
                    } else {
                        PearlListener.this.cooldowns.remove(this.player.getUniqueId());
                        this.resetPearlNames();
                    }
                } else {
                    this.cancel();
                }
            } else {
                this.cancel();
            }
        }

        private void resetPearlNames() {
            if (!PearlListener.this.changeItemName) {
                return;
            }

            for (ItemStack item : this.player.getInventory().getContents()) {
                if (item != null && item.getType() == Material.ENDER_PEARL) {
                    ItemMeta meta = item.getItemMeta();
                    meta.setDisplayName(null);
                    item.setItemMeta(meta);
                }
            }
            this.cancel();
        }

        public synchronized void cancel() {
            super.cancel();
            this.player = null;
        }
    }
}
