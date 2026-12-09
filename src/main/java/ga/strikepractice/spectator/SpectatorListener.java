package ga.strikepractice.spectator;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.BotFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.tools.EventTools;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.Teleporter;
import ga.strikepractice.utils.VersionUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

public class SpectatorListener implements Listener {

    private final StrikePractice plugin;

    public SpectatorListener(StrikePractice var1) {
        this.plugin = var1;
        if (VersionUtil.isOrOver(1, 20, 5)) {
            EventTools.ExperienceOrbPickupListener var2 =
                    new EventTools.ExperienceOrbPickupListener(
                            var1x -> this.plugin.getSpectatorHandler().isSpectator(var1x.player()));
            var1.getServer().getPluginManager().registerEvents(var2, var1);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent var1) {
        if (var1.getTarget() instanceof Player) {
            Player var2 = (Player) var1.getTarget();
            if (this.plugin.getSpectatorHandler().isSpectator(var2)) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onInteraction(PlayerInteractEntityEvent var1) {
        Player var2 = var1.getPlayer();
        if (this.plugin.getSpectatorHandler().isSpectator(var2)) {
            var1.setCancelled(true);
            if (var1.getRightClicked() instanceof Player
                    && AbstractFight.getCurrentFight(var2) == null
                    && this.plugin.getConfiguration().getBoolean("spectator-inventory-view")) {
                Player var3 = (Player) var1.getRightClicked();
                if (!this.plugin.getSpectatorHandler().isSpectator(var3)) {
                    Inventory var4 =
                            Bukkit.createInventory(null, 45, ChatColor.GREEN + "Spectator View");
                    var4.setContents(var3.getInventory().getContents());
                    for (int var5 = 0;
                            var5 < var3.getInventory().getArmorContents().length;
                            var5++) {
                        var4.setItem(36 + var5, var3.getInventory().getArmorContents()[var5]);
                    }
                    int var7 = Math.abs((int) var3.getHealth());
                    ItemStack var6 =
                            ItemStackUtil.createItem(
                                    Material.GOLDEN_APPLE, ChatColor.GOLD + "Health: " + var7);
                    var6.setAmount(var7);
                    var4.setItem(40, var6);
                    var2.openInventory(var4);
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onVehicleEnter(VehicleEnterEvent var1) {
        if (var1.getEntered() instanceof Player) {
            Player var2 = (Player) var1.getEntered();
            if (this.plugin.getSpectatorHandler().isSpectator(var2)) {
                var1.setCancelled(true);
                var1.getEntered().leaveVehicle();
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent var1) {
        if (var1.getAttacker() instanceof Player) {
            Player var2 = (Player) var1.getAttacker();
            if (this.plugin.getSpectatorHandler().isSpectator(var2)) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1.getPlayer())) {
            this.plugin.getSpectatorHandler().removeSpectator(var1.getPlayer(), true);
        }
        for (Player var3 : Bukkit.getOnlinePlayers()) {
            if (this.plugin.getSpectatorHandler().isSpectator(var3)) {
                var1.getPlayer().hidePlayer(var3);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onQuit(PlayerQuitEvent var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1.getPlayer())) {
            this.plugin.getSpectatorHandler().removeSpectator(var1.getPlayer(), true);
        }
        this.plugin
                .getSpectatorHandler()
                .stayAwayAlertCooldowns
                .remove(var1.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1.getEntity())) {
            this.plugin.getSpectatorHandler().removeSpectator(var1.getEntity(), true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent var1) {
        if (var1.getEntity() instanceof Player) {
            Player var2 = (Player) var1.getEntity();
            if (this.plugin.getSpectatorHandler().isSpectator(var2)) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent var1) {
        if (var1.getDamager() instanceof Player) {
            Player var2 = (Player) var1.getDamager();
            if (this.plugin.getSpectatorHandler().isSpectator(var2)) {
                var1.setCancelled(true);
            }
        }
        if (var1.getEntity() instanceof Player) {
            Player var3 = (Player) var1.getEntity();
            if (this.plugin.getSpectatorHandler().isSpectator(var3)) {
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1.getPlayer())) {
            if (!var1.getMessage().equalsIgnoreCase("/leave")
                    && !var1.getMessage().equalsIgnoreCase("/spectate")) {
                if (this.plugin.getConfiguration().getBoolean("spectator-block-all-commands")) {
                    var1.setCancelled(true);
                    this.plugin.sendMessage(var1.getPlayer(), "leave-spectator-mode");
                } else {
                    String var2 = var1.getMessage().toLowerCase();
                    for (String var4 :
                            this.plugin
                                    .getConfiguration()
                                    .getStringList("spectator-blocked-commands")) {
                        if (var2.startsWith(var4.toLowerCase())) {
                            this.plugin.sendMessage(var1.getPlayer(), "leave-spectator-mode");
                            var1.setCancelled(true);
                            return;
                        }
                    }
                }
            } else {
                if (!AbstractFight.isInFight(var1.getPlayer())) {
                    this.plugin.getSpectatorHandler().removeSpectator(var1.getPlayer(), true);
                }
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onPickup(PlayerPickupItemEvent var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1.getPlayer())) {
            var1.setCancelled(true);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent var1) {
        this.plugin
                .getSpectatorHandler()
                .stayAwayAlertCooldowns
                .put(var1.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClickInInventory(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player) {
            Player var2 = (Player) var1.getWhoClicked();
            ItemStack var3 = var1.getCurrentItem();
            String var4 =
                    CommonUtil.translateColors(
                            this.plugin.getConfiguration().getString("spectator-teleport-title"));
            if (var1.getClickedInventory() != null
                    && (var1.getView().getTitle().equals(var4)
                            || var1.getView().getTitle().equals(ChatColor.GREEN + "Spectator View")
                            || var1.getView()
                                    .getTitle()
                                    .equals(
                                            CommonUtil.translateColors(
                                                    this.plugin
                                                            .getConfiguration()
                                                            .getString("spectator-menu"))))) {
                var1.setCancelled(true);
                if (var1.getView().getTitle().equals(var4)
                        && var3 != null
                        && var3.getItemMeta() != null
                        && var3.getItemMeta().getDisplayName() != null) {
                    if (this.plugin.getSpectatorHandler().isSpectator(var2)) {
                        String var10 = ChatColor.stripColor(var3.getItemMeta().getDisplayName());
                        Player var11 = Bukkit.getPlayer(var10);
                        if (var11 == null || !AbstractFight.isInFight(var11)) {
                            var2.closeInventory();
                            return;
                        }
                        Teleporter.teleport(var2, var11.getLocation().add(0.0, 10.0, 0.0));
                        Scheduler.runLater(
                                () -> {
                                    if (AbstractFight.getCurrentFight(var11) != null) {
                                        Teleporter.teleport(var2, var11.getLocation());
                                    }
                                },
                                2L);
                    }
                } else if (var1.getView()
                                .getTitle()
                                .equals(
                                        CommonUtil.translateColors(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("spectator-menu")))
                        && var3 != null
                        && var3.getItemMeta() != null
                        && var3.getItemMeta().hasDisplayName()) {
                    for (Player var6 : Bukkit.getOnlinePlayers()) {
                        Fight var7 = AbstractFight.getCurrentFight(var6);
                        if (var7 != null
                                && this.isSameDisplayItem(
                                        var3, SpectatorHandler.createFightItem(var7, var6))) {
                            for (Player var9 : Bukkit.getOnlinePlayers()) {
                                if (AbstractFight.isInFight(var9)
                                        || this.plugin.getSpectatorHandler().isSpectator(var9)
                                                && this.plugin.getSpectatorHandler()
                                                        .hideOtherSpectators) {
                                    var9.hidePlayer(var2);
                                }
                            }
                            Teleporter.teleport(var2, var7.getArena().getCenter());
                            this.plugin.getSpectatorHandler().addSpectator(var2, var6);
                            break;
                        }
                    }
                    var2.closeInventory();
                }
            }
        }
    }

    private boolean isSameDisplayItem(ItemStack var1, ItemStack var2) {
        return var1.hasItemMeta()
                && var2.hasItemMeta()
                && var1.getItemMeta().hasDisplayName()
                && var2.getItemMeta().hasDisplayName()
                && var1.getItemMeta().getDisplayName().equals(var2.getItemMeta().getDisplayName());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPotionSplash(PotionSplashEvent var1) {
        for (LivingEntity var3 : var1.getAffectedEntities()) {
            if (var3 instanceof Player) {
                Player var4 = (Player) var3;
                if (this.plugin.getSpectatorHandler().isSpectator(var4)) {
                    var1.setIntensity(var3, 0.0);
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1.getPlayer())) {
            var1.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1.getPlayer())) {
            Player var2 = var1.getPlayer();
            var1.setCancelled(true);
            ItemStack var3 = var1.getItem();
            if (var3 != null && var3.hasItemMeta() && var3.getItemMeta().getDisplayName() != null) {
                if (var1.getAction() != Action.RIGHT_CLICK_AIR
                        && var1.getAction() != Action.RIGHT_CLICK_BLOCK) {
                    return;
                }
                if (var3.getItemMeta()
                        .getDisplayName()
                        .equals(
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("spectator-teleport-name")))) {
                    List var4 = this.getSpectatablePlayers(var2);
                    int var5 = Math.min(54, Math.max(9, ((var4.size() - 1) / 9 + 1) * 9));
                    String var6 =
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("spectator-teleport-title"));
                    Inventory var7 = Bukkit.createInventory(null, var5, var6);
                    for (Player var9 : (Iterable<Player>) (var4)) {
                        ItemStack var10 = ItemStackUtil.createPlayerSkull(var9.getName());
                        SkullMeta var11 = (SkullMeta) var10.getItemMeta();
                        var11.setDisplayName(ChatColor.AQUA + var9.getName());
                        var10.setItemMeta(var11);
                        if (!var7.contains(var10)) {
                            var7.addItem(new ItemStack[] {var10});
                        }
                    }
                    var2.openInventory(var7);
                } else if (var3.getItemMeta()
                        .getDisplayName()
                        .equals(
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("spectator-leave-name")))) {
                    if (AbstractFight.isInFight(var2)) {
                        return;
                    }
                    this.plugin.getSpectatorHandler().removeSpectator(var1.getPlayer(), true);
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1.getPlayer())) {
            var1.setCancelled(true);
        }
    }

    private List<Player> getSpectatablePlayers(Player var1) {
        Fight var2 = this.plugin.getSpectatorHandler().getSpectatedFight(var1);
        if (var2 == null) {
            ArrayList var10 = new ArrayList(2);
            double var11 =
                    this.plugin.getConfiguration().getDouble("spectator-teleporter-distance");
            for (Entity var7 : var1.getNearbyEntities(var11, var11, var11)) {
                if (var7 instanceof Player) {
                    Player var8 = (Player) var7;
                    Fight var9 = AbstractFight.getCurrentFight(var8);
                    if (var9 != null && !var10.contains(var8) && var8.isOnline()) {
                        var10.add(var8);
                    }
                }
            }
            return var10;
        } else if (var2 instanceof BotFight) {
            ArrayList var3 = new ArrayList(1);
            for (CitizensNPC var5 : CitizensNPC.npcMap.values()) {
                Player var6 = var5.getBukkitEntity();
                if (var6 != null && var5.combatTask != null && var5.combatTask.fight == var2) {
                    var3.add(var6);
                }
            }
            return var3;
        } else {
            return var2.getPlayersInFight();
        }
    }
}
