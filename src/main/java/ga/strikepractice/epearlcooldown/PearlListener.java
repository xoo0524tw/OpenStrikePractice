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

    public PearlListener(StrikePractice var1) {
        this.plugin = var1;
        this.modifyExpLevel =
                var1.getConfiguration().getBoolean("enderpearl-cooldown.modify-exp-level")
                        && !PlayerInventory.isInventoryModDisabled();
        this.changeItemName =
                var1.getConfiguration().getBoolean("enderpearl-cooldown.change-item-name")
                        && !PlayerInventory.isInventoryModDisabled();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        this.cooldowns.remove(var1.getPlayer().getUniqueId());
        if (this.changeItemName) {
            for (ItemStack var5 : var1.getPlayer().getInventory().getContents()) {
                if (var5 != null && var5.getType() == Material.ENDER_PEARL && var5.hasItemMeta()) {
                    ItemMeta var6 = var5.getItemMeta();
                    var6.setDisplayName(null);
                    var5.setItemMeta(var6);
                }
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent var1) {
        if (this.modifyExpLevel) {
            var1.getPlayer().setLevel(0);
            var1.getPlayer().setExp(0.0F);
        }
    }

    @EventHandler
    public void onLaunch(PlayerInteractEvent var1) {
        Player var2 = var1.getPlayer();
        if (var2.hasMetadata("StrikePracticeProtected")
                && var1.getItem() != null
                && var1.getItem().getType().equals(Material.ENDER_PEARL)) {
            var1.setCancelled(true);
        } else {
            if (var1.getItem() != null
                    && var1.getItem().getType() == Material.ENDER_PEARL
                    && (var1.getAction() == Action.RIGHT_CLICK_AIR
                            || var1.getAction() == Action.RIGHT_CLICK_BLOCK)) {
                Long var3 = this.cooldowns.get(var2.getUniqueId());
                if (var3 != null) {
                    double var4 = PearlManager.getCooldown(var2) * 1000.0;
                    double var6 = System.currentTimeMillis();
                    if (var3.longValue() + var4 > var6) {
                        var1.setCancelled(true);
                        double var8 = (var3.longValue() + var4 - var6) / 1000.0;
                        this.plugin.sendMessage(
                                var2,
                                "cooldown-message",
                                MapUtil.mapOf("<time>", PearlManager.getFormat().format(var8)));
                    }
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onProjectileLaunch(ProjectileLaunchEvent var1) {
        if (var1.getEntity() instanceof EnderPearl
                && var1.getEntity().getShooter() instanceof Player) {
            Player var2 = (Player) var1.getEntity().getShooter();
            this.cooldowns.put(var2.getUniqueId(), System.currentTimeMillis());
            if (this.changeItemName || this.modifyExpLevel) {
                new PearlListener.CooldownDisplayTask(var2);
            }
            StrikePractice.getInstance()
                    .getClientManager()
                    .sendCooldown(
                            var2,
                            "Enderpearl",
                            Material.ENDER_PEARL,
                            (long) (PearlManager.getCooldown(var2) * 1000.0));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(PlayerPickupItemEvent var1) {
        this.updateItem(var1.getItem().getItemStack(), var1.getPlayer());
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent var1) {
        Player var2 = var1.getPlayer();
        ItemStack var3 = var2.getInventory().getItem(var1.getNewSlot());
        if (var3 != null && var3.getType() == Material.ENDER_PEARL) {
            this.updateItem(var3, var2);
        }
    }

    private void updateItem(ItemStack var1, Player var2) {
        if (this.changeItemName) {
            if (var1.getType() == Material.ENDER_PEARL) {
                Long var3 = this.cooldowns.get(var2.getUniqueId());
                if (var3 != null) {
                    double var4 = PearlManager.getCooldown(var2) * 1000.0;
                    double var6 = System.currentTimeMillis();
                    if (var3.longValue() + var4 > var6) {
                        double var8 = (var3.longValue() + var4 - var6) / 1000.0;
                        var1.setItemMeta(
                                this.applyCooldownName(
                                        var1, PearlManager.getFormat().format(var8)));
                        var2.updateInventory();
                        return;
                    }
                }
                ItemMeta var10 = var1.getItemMeta();
                var10.setDisplayName(null);
                var1.setItemMeta(var10);
                var2.updateInventory();
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent var1) {
        ItemStack var2 = var1.getCurrentItem();
        if (var2 != null && var2.getType() == Material.ENDER_PEARL && this.changeItemName) {
            ItemMeta var3 = var2.getItemMeta();
            var3.setDisplayName(null);
            var2.setItemMeta(var3);
        }
    }

    private ItemMeta applyCooldownName(ItemStack var1, String var2) {
        String var3 = CommonUtil.translateColors(PearlManager.getPearlName());
        ItemMeta var4 = var1.getItemMeta();
        var4.setDisplayName(var3.replace("<time>", var2));
        return var4;
    }

    public boolean hasCooldown(Player var1) {
        return this.cooldowns.containsKey(var1.getUniqueId());
    }

    public Long getCooldown(Player var1) {
        return this.cooldowns.get(var1.getUniqueId());
    }

    public void removeCooldown(Player var1) {
        this.cooldowns.remove(var1.getUniqueId());
    }

    public String getCooldownFormatted(Player var1) {
        Long var2 = this.cooldowns.get(var1.getUniqueId());
        if (var2 != null) {
            double var3 = PearlManager.getCooldown(var1) * 1000.0;
            double var5 = System.currentTimeMillis();
            if (var2.longValue() + var3 > var5) {
                double var7 = (var2.longValue() + var3 - var5) / 1000.0;
                return PearlManager.getFormat().format(var7);
            }
        }
        return "--";
    }

    private long getCooldownRemainingMs(Player var1) {
        Long var2 = this.cooldowns.get(var1.getUniqueId());
        if (var2 != null) {
            double var3 = PearlManager.getCooldown(var1) * 1000.0;
            long var5 = System.currentTimeMillis();
            if (var2.longValue() + var3 > var5) {
                return (long) (var2.longValue() + var3 - var5);
            }
        }
        return 0L;
    }

    private class CooldownDisplayTask extends BukkitRunnable {

        private Player player;

        private int counter;

        public CooldownDisplayTask(Player var2) {
            this.player = var2;
            this.counter = PearlManager.getInterval();
            this.runTaskTimerAsynchronously(PearlListener.this.plugin, 0L, 1L);
        }

        public void run() {
            if (this.player != null && this.player.isOnline()) {
                long var1 = PearlListener.this.getCooldownRemainingMs(this.player);
                if (PearlListener.this.modifyExpLevel) {
                    this.player.setLevel((int) (var1 / 1000L));
                    double var3 = PearlManager.getCooldown(this.player) * 1000.0;
                    if (var3 > 0.0) {
                        this.player.setExp((float) (var1 / var3));
                    } else {
                        this.player.setExp(0.0F);
                    }
                }
                this.counter--;
                if (this.counter == 0) {
                    this.counter = PearlManager.getInterval();
                    if (this.player.getItemInHand().getType() == Material.ENDER_PEARL) {
                        Long var11 = PearlListener.this.cooldowns.get(this.player.getUniqueId());
                        if (var11 != null) {
                            if (var1 > 0L) {
                                if (PearlListener.this.changeItemName) {
                                    double var4 = var1 / 1000L;
                                    String var6 = PearlManager.getFormat().format(var4);
                                    for (ItemStack var10 :
                                            this.player.getInventory().getContents()) {
                                        if (var10 != null
                                                && var10.getType() == Material.ENDER_PEARL) {
                                            var10.setItemMeta(
                                                    PearlListener.this.applyCooldownName(
                                                            var10, var6));
                                        }
                                    }
                                }
                            } else {
                                PearlListener.this.cooldowns.remove(this.player.getUniqueId());
                                this.resetPearlNames();
                            }
                        } else {
                            this.cancel();
                        }
                    }
                }
            } else {
                this.cancel();
            }
        }

        private void resetPearlNames() {
            if (PearlListener.this.changeItemName) {
                for (ItemStack var4 : this.player.getInventory().getContents()) {
                    if (var4 != null && var4.getType() == Material.ENDER_PEARL) {
                        ItemMeta var5 = var4.getItemMeta();
                        var5.setDisplayName(null);
                        var4.setItemMeta(var5);
                    }
                }
                this.cancel();
            }
        }

        public synchronized void cancel() {
            super.cancel();
            this.player = null;
        }
    }
}
