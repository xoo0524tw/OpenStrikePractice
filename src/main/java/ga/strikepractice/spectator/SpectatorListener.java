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

    public SpectatorListener(StrikePractice plugin) {
        this.plugin = plugin;
        if (VersionUtil.isOrOver(1, 20, 5)) {
            EventTools.ExperienceOrbPickupListener experienceOrbPickupListener =
                    new EventTools.ExperienceOrbPickupListener(eventInfo ->
                    this.plugin.getSpectatorHandler().isSpectator(eventInfo.player()));
            plugin.getServer().getPluginManager().registerEvents(experienceOrbPickupListener, plugin);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent event) {
        if (!(event.getTarget() instanceof Player)) {
            return;
        }

        Player target = (Player) event.getTarget();
        if (this.plugin.getSpectatorHandler().isSpectator(target)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteraction(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (!this.plugin.getSpectatorHandler().isSpectator(player)) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getRightClicked() instanceof Player && AbstractFight.getCurrentFight(player) == null
                && this.plugin.getConfiguration().getBoolean("spectator-inventory-view"))) {
            return;
        }

        Player rightClicked = (Player) event.getRightClicked();
        if (this.plugin.getSpectatorHandler().isSpectator(rightClicked)) {
            return;
        }

        Inventory inventory = Bukkit.createInventory(null, 45, ChatColor.GREEN + "Spectator View");
        inventory.setContents(rightClicked.getInventory().getContents());
        for (int index = 0;
        index < rightClicked.getInventory().getArmorContents().length;
        index++) {
            inventory.setItem(36 + index, rightClicked.getInventory().getArmorContents()[index]);
        }
        int difference = Math.abs((int) rightClicked.getHealth());
        ItemStack item = ItemStackUtil.createItem(Material.GOLDEN_APPLE, ChatColor.GOLD + "Health: " + difference);
        item.setAmount(difference);
        inventory.setItem(40, item);
        player.openInventory(inventory);
    }

    @EventHandler(ignoreCancelled = true)
    public void onVehicleEnter(VehicleEnterEvent event) {
        if (!(event.getEntered() instanceof Player)) {
            return;
        }

        Player entered = (Player) event.getEntered();
        if (this.plugin.getSpectatorHandler().isSpectator(entered)) {
            event.setCancelled(true);
            event.getEntered().leaveVehicle();
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent event) {
        if (!(event.getAttacker() instanceof Player)) {
            return;
        }

        Player attacker = (Player) event.getAttacker();
        if (this.plugin.getSpectatorHandler().isSpectator(attacker)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (this.plugin.getSpectatorHandler().isSpectator(event.getPlayer())) {
            this.plugin.getSpectatorHandler().removeSpectator(event.getPlayer(), true);
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (this.plugin.getSpectatorHandler().isSpectator(onlinePlayer)) {
                event.getPlayer().hidePlayer(onlinePlayer);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onQuit(PlayerQuitEvent event) {
        if (this.plugin.getSpectatorHandler().isSpectator(event.getPlayer())) {
            this.plugin.getSpectatorHandler().removeSpectator(event.getPlayer(), true);
        }
        this.plugin.getSpectatorHandler().stayAwayAlertCooldowns.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        if (this.plugin.getSpectatorHandler().isSpectator(event.getEntity())) {
            this.plugin.getSpectatorHandler().removeSpectator(event.getEntity(), true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player entity = (Player) event.getEntity();
        if (this.plugin.getSpectatorHandler().isSpectator(entity)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            Player attacker = (Player) event.getDamager();
            if (this.plugin.getSpectatorHandler().isSpectator(attacker)) {
                event.setCancelled(true);
            }
        }
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player entity = (Player) event.getEntity();
        if (this.plugin.getSpectatorHandler().isSpectator(entity)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent sender) {
        if (!this.plugin.getSpectatorHandler().isSpectator(sender.getPlayer())) {
            return;
        }

        if (!sender.getMessage().equalsIgnoreCase("/leave") && !sender.getMessage().equalsIgnoreCase("/spectate")) {
            if (this.plugin.getConfiguration().getBoolean("spectator-block-all-commands")) {
                sender.setCancelled(true);
                this.plugin.sendMessage(sender.getPlayer(), "leave-spectator-mode");
            } else {
                String lowerCase = sender.getMessage().toLowerCase();
                for (String command : this.plugin.getConfiguration().getStringList("spectator-blocked-commands")) {
                    if (lowerCase.startsWith(command.toLowerCase())) {
                        this.plugin.sendMessage(sender.getPlayer(), "leave-spectator-mode");
                        sender.setCancelled(true);
                        return;
                    }
                }
            }
        } else {
            if (!AbstractFight.isInFight(sender.getPlayer())) {
                this.plugin.getSpectatorHandler().removeSpectator(sender.getPlayer(), true);
            }
            sender.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(PlayerPickupItemEvent event) {
        if (this.plugin.getSpectatorHandler().isSpectator(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        this.plugin.getSpectatorHandler().stayAwayAlertCooldowns
                .put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClickInInventory(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();
        String spectatorTeleportTitle =
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("spectator-teleport-title"));
        if (!(event.getClickedInventory() != null && (event.getView().getTitle().equals(spectatorTeleportTitle)
                || event.getView().getTitle().equals(ChatColor.GREEN + "Spectator View") || event.getView()
                .getTitle().equals(CommonUtil.translateColors(this.plugin.getConfiguration()
                .getString("spectator-menu")))))) {
            return;
        }

        event.setCancelled(true);
        if (event.getView().getTitle().equals(spectatorTeleportTitle) && clickedItem != null
                && clickedItem.getItemMeta() != null && clickedItem.getItemMeta().getDisplayName() != null) {
            if (!this.plugin.getSpectatorHandler().isSpectator(whoClicked)) {
                return;
            }

            String playerName = ChatColor.stripColor(clickedItem.getItemMeta().getDisplayName());
            Player player = Bukkit.getPlayer(playerName);
            if (player == null || !AbstractFight.isInFight(player)) {
                whoClicked.closeInventory();
                return;
            }
            Teleporter.teleport(whoClicked, player.getLocation().add(0.0, 10.0, 0.0));
            Scheduler.runLater(() -> {
                if (AbstractFight.getCurrentFight(player) != null) {
                    Teleporter.teleport(whoClicked, player.getLocation());
                }
            },
            2L);
        } else if (event.getView().getTitle().equals(CommonUtil.translateColors(
                this.plugin.getConfiguration().getString("spectator-menu"))) && clickedItem != null
                && clickedItem.getItemMeta() != null && clickedItem.getItemMeta().hasDisplayName()) {
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                Fight fight = AbstractFight.getCurrentFight(onlinePlayer);
                if (fight != null && this.isSameDisplayItem(clickedItem,
                        SpectatorHandler.createFightItem(fight, onlinePlayer))) {
                    for (Player currentOnlinePlayer : Bukkit.getOnlinePlayers()) {
                        if (AbstractFight.isInFight(currentOnlinePlayer) || this.plugin.getSpectatorHandler()
                                .isSpectator(currentOnlinePlayer)
                                && this.plugin.getSpectatorHandler().hideOtherSpectators) {
                            currentOnlinePlayer.hidePlayer(whoClicked);
                        }
                    }
                    Teleporter.teleport(whoClicked, fight.getArena().getCenter());
                    this.plugin.getSpectatorHandler().addSpectator(whoClicked, onlinePlayer);
                    break;
                }
            }
            whoClicked.closeInventory();
        }
    }

    private boolean isSameDisplayItem(ItemStack item, ItemStack otherItem) {
        return item.hasItemMeta() && otherItem.hasItemMeta() && item.getItemMeta().hasDisplayName()
                && otherItem.getItemMeta().hasDisplayName() && item.getItemMeta()
                .getDisplayName().equals(otherItem.getItemMeta().getDisplayName());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPotionSplash(PotionSplashEvent event) {
        for (LivingEntity livingEntity : event.getAffectedEntities()) {
            if (livingEntity instanceof Player) {
                Player player = (Player) livingEntity;
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    event.setIntensity(livingEntity, 0.0);
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (this.plugin.getSpectatorHandler().isSpectator(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!this.plugin.getSpectatorHandler().isSpectator(event.getPlayer())) {
            return;
        }

        Player player = event.getPlayer();
        event.setCancelled(true);
        ItemStack item = event.getItem();
        if (!(item != null && item.hasItemMeta() && item.getItemMeta().getDisplayName() != null)) {
            return;
        }

        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (item.getItemMeta().getDisplayName().equals(CommonUtil.translateColors(this.plugin.getConfiguration()
                .getString("spectator-teleport-name")))) {
            List<Player> spectatablePlayers = this.getSpectatablePlayers(player);
            int size = Math.min(54, Math.max(9, ((spectatablePlayers.size() - 1) / 9 + 1) * 9));
            String spectatorTeleportTitle = CommonUtil.translateColors(
                    this.plugin.getConfiguration().getString("spectator-teleport-title"));
            Inventory inventory = Bukkit.createInventory(null, size, spectatorTeleportTitle);
            for (Player currentPlayer : (Iterable<Player>) (spectatablePlayers)) {
                ItemStack otherItem = ItemStackUtil.createPlayerSkull(currentPlayer.getName());
                SkullMeta skullMeta = (SkullMeta) otherItem.getItemMeta();
                skullMeta.setDisplayName(ChatColor.AQUA + currentPlayer.getName());
                otherItem.setItemMeta(skullMeta);
                if (!inventory.contains(otherItem)) {
                    inventory.addItem(new ItemStack[] {otherItem});
                }
            }
            player.openInventory(inventory);
        } else if (item.getItemMeta().getDisplayName().equals(CommonUtil.translateColors(this.plugin
                .getConfiguration().getString("spectator-leave-name")))) {
            if (AbstractFight.isInFight(player)) {
                return;
            }
            this.plugin.getSpectatorHandler().removeSpectator(event.getPlayer(), true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (this.plugin.getSpectatorHandler().isSpectator(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    private List<Player> getSpectatablePlayers(Player player) {
        Fight fight = this.plugin.getSpectatorHandler().getSpectatedFight(player);
        if (fight == null) {
            ArrayList<Player> players = new ArrayList<>(2);
            double spectatorTeleporterDistance =
                    this.plugin.getConfiguration().getDouble("spectator-teleporter-distance");
            for (Entity entity : player.getNearbyEntities(spectatorTeleporterDistance,
                    spectatorTeleporterDistance, spectatorTeleporterDistance)) {
                if (entity instanceof Player) {
                    Player targetPlayer = (Player) entity;
                    Fight currentFight = AbstractFight.getCurrentFight(targetPlayer);
                    if (currentFight != null && !players.contains(targetPlayer) && targetPlayer.isOnline()) {
                        players.add(targetPlayer);
                    }
                }
            }
            return players;
        }
        if (!(fight instanceof BotFight)) {
            return fight.getPlayersInFight();
        }

        ArrayList<Player> players = new ArrayList<>(1);
        for (CitizensNPC citizensNPC : CitizensNPC.npcMap.values()) {
            Player bukkitEntity = citizensNPC.getBukkitEntity();
            if (bukkitEntity != null && citizensNPC.combatTask != null && citizensNPC.combatTask.fight == fight) {
                players.add(bukkitEntity);
            }
        }
        return players;
    }
}
