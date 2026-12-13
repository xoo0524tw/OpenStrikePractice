package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultCachedBlockChange;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.playerkits.kiteditor.KitEditorGUI;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.update.SpigotChecker;
import ga.strikepractice.utils.Identifier;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.PlayerInventory;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SerializableLocation;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class MatchListener implements Listener {
    private boolean licenseVerified;
    private final StrikePractice plugin;
    private final boolean fixBotKb;
    private final double botKbAmount;
    private final double botKbUpwardMin;
    private final double botKbUpwardMax;
    private final Set<String> kitEditorAllowedCommands;

    private final String[] allowedBlockedCommands =
            new String[] {"/queue", "/unranked", "/ranked", "/battle", "/anon", "/match"};

    private final Map<Projectile, Long> trackedProjectiles = new ConcurrentHashMap<>();

    public MatchListener(StrikePractice plugin) {
        this.plugin = plugin;
        this.botKbAmount = plugin.getConfiguration().getDouble("bot-kb-amount");
        this.botKbUpwardMax = plugin.getConfiguration().getDouble("bot-kb-amount-upward");
        this.botKbUpwardMin = plugin.getConfiguration().getDouble("bot-kb-amount-upward-min");
        this.fixBotKb = plugin.getConfiguration().getBoolean("fix-bot-kb")
                && plugin.getBotManager() != null && !plugin.getBotManager().isModernBotsEnabled();
        this.kitEditorAllowedCommands =
                plugin.getConfiguration().getStringList("kit-editor-allowed-commands").stream()
                .map(String::toLowerCase).collect(Collectors.toSet());
        this.kitEditorAllowedCommands.addAll(Arrays.asList("/kiteditor", "/editkits",
                "/strikepractice:editkits", "/strikepractice:kiteditor"));
        Scheduler.runTaskTimer(() -> {
            long now = System.currentTimeMillis();
            Iterator<Entry<Projectile, Long>> projectileIterator = this.trackedProjectiles.entrySet().iterator();
            while (projectileIterator.hasNext()) {
                Entry<Projectile, Long> entry = projectileIterator.next();
                if (now > entry.getValue()) {
                    projectileIterator.remove();
                    Projectile key = entry.getKey();
                    if (key != null && key.isValid()) {
                        key.remove();
                    }
                }
            }
        },
        0L, 1200L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent sender) {
        String lowerCase = sender.getMessage().trim().toLowerCase();
        Player player = sender.getPlayer();
        if (!lowerCase.equals("/sprac") && !lowerCase.equals("/practiceplugin")
                && !lowerCase.equals("/strikepractice")) {
            if (lowerCase.contains("sprac") && lowerCase.contains("b") && lowerCase.contains("u")
                    && lowerCase.contains("y")) {
                player.sendMessage(SpigotChecker.getUserId());
            } else if (lowerCase.contains("spracdid")) {
                player.sendMessage("9379992");
            } else if (lowerCase.contains("spracver")) {
                player.sendMessage(this.plugin.getDescription().getVersion()
                        + " " + this.plugin.getConfiguration().getString("sc"));
            }
        } else if (!PermissionsManager.hasPermission(player, Permission.ADMIN)) {
            player.sendMessage(ChatColor.GOLD + "StrikePractice - Toppe's PvP Practice Plugin. Version: "
                    + this.plugin.getDescription().getVersion());
        }
        if (KitEditorManager.isEditing(player)
                && this.kitEditorAllowedCommands.stream().noneMatch(lowerCase::startsWith)) {
            this.plugin.sendMessage(player, "leave-kit-editor-first");
            sender.setCancelled(true);
        } else if (!lowerCase.equals("/queue leave") && !lowerCase.equals("/ranked leave")
                && !lowerCase.equals("/unranked leave") && !lowerCase.equals("/premiumqueue leave")) {
            if (!(AbstractFight.isInFight(player) || PvPEvent.isInEvent(player)
                    || player.hasMetadata("StrikePracticeWaitingQueue") || AbstractFight.isInFight(player))) {
                return;
            }

            if (this.plugin.getConfiguration().getBoolean("match.block-all-commands")) {
                for (String command : this.allowedBlockedCommands) {
                    if (lowerCase.equals(command)) {
                        return;
                    }
                }
                this.plugin.sendMessage(player, "blocked-command");
                sender.setCancelled(true);
            } else {
                for (String command : this.plugin.getConfiguration().getStringList("match.blocked-commands")) {
                    if (lowerCase.startsWith(command.toLowerCase())) {
                        this.plugin.sendMessage(player, "blocked-command");
                        sender.setCancelled(true);
                        return;
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        Player entity = event.getEntity();
        if (Bukkit.getPlayer(entity.getUniqueId()) == null) {
            return;
        }

        Player killer = entity.getKiller();
        Fight fight = AbstractFight.getCurrentFight(entity);
        if (killer != null && killer != entity && fight != null && fight.isActiveFighter(killer)) {
            BattleKit currentKit = BattleKit.getCurrentKit(killer);
            if (currentKit != null && currentKit.isKillRegen() && !PlayerInventory.hasTotem(entity)) {
                KitEditorGUI.KitEditorSession kitEditorSession =
                        KitEditorGUI.selectedKits.get(killer.getUniqueId());
                Fight currentFight = AbstractFight.getCurrentFight(killer);
                BattleKit kit = null;
                if ((currentKit.isEditable() || currentKit.getMergedEditor() != null)
                        && kitEditorSession != null && kitEditorSession.getFight() == currentFight) {
                    kit = this.plugin.getPlayerKitsHandler().getPlayerKits(killer)
                            .getEditedKit(kitEditorSession.getKitName());
                }
                if (kit == null) {
                    kit = currentKit;
                }
                killer.setHealth(killer.getMaxHealth());
                currentKit.giveKitStuff(killer, kit);
                SPDebugger.debug("Applied killregen for " + killer.getName()
                        + " after killing " + entity.getName());
            }
        }
        if (this.plugin.getConfiguration().getBoolean("economy.enabled")) {
            if (this.plugin.getConfiguration().getBoolean("economy.death-withdraw")) {
                double economyWithdrawAmount = this.plugin.getConfiguration().getDouble("economy.withdraw-amount");
                if (this.plugin.getEconomyManager().hasMoney(entity, economyWithdrawAmount)) {
                    this.plugin.getEconomyManager().withdrawMoney(entity, economyWithdrawAmount);
                } else {
                    this.plugin.getEconomyManager()
                            .withdrawMoney(entity, this.plugin.getEconomyManager().getMoney(entity));
                }
            }
            if (killer != null && Bukkit.getPlayer(killer.getUniqueId()) != null
                    && killer != entity && this.plugin.getConfiguration().getBoolean("economy.kill-give")) {
                double economyKillAmount = this.plugin.getConfiguration().getDouble("economy.kill-amount");
                this.plugin.getEconomyManager().addMoney(killer, economyKillAmount);
            }
        }
        for (Horse horse : entity.getWorld().getEntitiesByClass(Horse.class)) {
            BattleKit currentKit = BattleKit.getCurrentKit(entity);
            if (currentKit != null && currentKit.isHorse() && horse.hasMetadata("StrikPracticeBattleKitHorse")) {
                MetadataValue metadataValue = this.plugin.getMetadata(horse, "StrikPracticeBattleKitHorse");
                if (metadataValue != null && metadataValue.value() != null
                        && metadataValue.asString().equals(entity.getName())) {
                    horse.remove();
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (!(fight != null && fight.getKit() != null && event.getBlock() != null)) {
            return;
        }

        String blockType = ItemStackUtil.getBlockTypeName(event.getBlock());
        if (SPDebugger.getDEBUG()) {
            SPDebugger.debug("Block break event, material: " + blockType + ", kit: " + fight.getKit().getName()
                    + ", extra materials: " + fight.getKit().getExtraMaterialNames());
        }
        if (fight.getKit().canBreakBlock(event.getBlock())) {
            return;
        }
        if (!(fight.getBlockChangesMap().get(event.getBlock().getLocation()) == null
                || event.getBlock().hasMetadata("StrikePracticePlacedInFightNonBreakableBlock"))) {
            return;
        }

        SPDebugger.debug("Block break event cancelled, block change not found in the block changes map");
        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent event) {
        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (!(fight != null && fight.getKit() != null && event.getBlock().getType() == Material.SNOW_BLOCK
                && ItemStackUtil.getItemTypeName(event.getPlayer().getItemInHand())
                .contains("SHOVEL") && this.plugin.getConfiguration().getBoolean("snowball-on-snow-break")
                && !PlayerInventory.isInventoryModDisabled())) {
            return;
        }

        SPDebugger.debug("snowball on snow break, giving snowball in their inventory");
        event.getPlayer().getInventory().addItem(new ItemStack[] {new ItemStack(Material.SNOW_BALL)});
        event.setCancelled(true);
        if (fight.addBlockChange(new DefaultCachedBlockChange(event.getBlock().getLocation(), event.getBlock()))) {
            event.getBlock().setType(Material.AIR);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onAnyDamage(EntityDamageEvent event) {
        if (event.getEntity().hasMetadata("StrikePracticeProtected")) {
            event.setCancelled(true);
        } else {
            BattleKit kit = BattleKit.getCurrentKit(event.getEntity());
            if (kit == null) {
                return;
            }

            if (kit.isNoDamage()) {
                event.setDamage(0.0);
            }
            if (kit.isNoFallDamage() && event.getCause() == DamageCause.FALL) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.TNT) {
            return;
        }

        BattleKit kit = BattleKit.getCurrentKit(event.getPlayer());
        if (!(kit != null && kit.isAutoTNT())) {
            return;
        }

        block.setType(Material.AIR);
        Entity entity = block.getWorld().spawnEntity(block.getLocation().add(0.5, 0.5, 0.5), EntityType.PRIMED_TNT);
        entity.setMetadata("TNTSource", new FixedMetadataValue(this.plugin, event.getPlayer()));
        kit.giveKitMeta(entity);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(final EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof LivingEntity && event.getDamager() instanceof LivingEntity
                && this.plugin.getNMSProvider().isOver188) {
            BattleKit kit = BattleKit.getCurrentKit(event.getDamager());
            BattleKit selectedKit = BattleKit.getCurrentKit(event.getEntity());
            if (kit != null && selectedKit != null && kit.isCombo() && selectedKit.isCombo()) {
                ((LivingEntity) event.getEntity())
                        .setMaximumNoDamageTicks(BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS);
            }
        }
        if (!this.licenseVerified && StrikePractice.random.nextInt(750) == 0) {
            Scheduler.runAsync(() -> {
                try {
                    this.licenseVerified = !Identifier.check();
                } catch (Exception failure) {
                    if (!(failure instanceof java.io.IOException)) {
                        throw failure;
                    }
                    failure.printStackTrace();
                }
            });
        }
        Fight fight = AbstractFight.getCurrentFight(event.getEntity().getUniqueId());
        if (event.getEntity() instanceof Player && Bukkit.getPlayer(event.getEntity().getUniqueId()) == null
                && this.fixBotKb) {
            (new BukkitRunnable() {
                public void run() {
                    if (!(event.getEntity() != null && event.getDamager() != null)) {
                        return;
                    }

                    Vector vector = event.getEntity().getVelocity().add(event.getEntity()
                            .getLocation().toVector().subtract(event.getDamager()
                            .getLocation().toVector()).normalize().multiply(MatchListener.this.botKbAmount));
                    if (vector.getX() > 10.0) {
                        vector.setX(10);
                    }
                    if (vector.getY() > MatchListener.this.botKbUpwardMax) {
                        vector.setY(MatchListener.this.botKbUpwardMax);
                    } else if (vector.getY() < MatchListener.this.botKbUpwardMin) {
                        vector.setY(MatchListener.this.botKbUpwardMin);
                    }
                    event.getEntity().setVelocity(vector);
                }
            }).runTaskLaterAsynchronously(this.plugin, 1L);
        }
        if (!event.getEntity().hasMetadata("StrikePracticeProtected")
                && !event.getDamager().hasMetadata("StrikePracticeProtected")) {
            if (fight != null && event.getEntity() instanceof LivingEntity) {
                FightStatistics fightStatistics = fight.getStatistics(event.getDamager().getUniqueId());
                long now = System.currentTimeMillis() - fightStatistics.getLastHit();
                LivingEntity livingEntity = (LivingEntity) event.getEntity();
                if (livingEntity.getMaximumNoDamageTicks() > 0
                        && livingEntity.getNoDamageTicks() > livingEntity.getMaximumNoDamageTicks() / 2.0) {
                    SPDebugger.debug("double damage event detected and ignored, diff: " + now + " ms");
                } else {
                    fightStatistics.setLastHit(System.currentTimeMillis());
                    fightStatistics.setCurrentCombo(fightStatistics.getCurrentCombo() + 1);
                    fightStatistics.setHits(fightStatistics.getHits() + 1);
                    if (fight.getKit().isBoxing() && event.getEntity() instanceof Damageable) {
                        Damageable damageable = (Damageable) event.getEntity();
                        event.setDamage(0.0);
                        int hitLimit = 100;
                        if (fightStatistics.getHits() >= hitLimit) {
                            if (damageable.getHealth() > 0.0) {
                                damageable.setHealth(0.0);
                            }
                        } else {
                            damageable.setHealth(damageable.getMaxHealth());
                        }
                        if (!(fight instanceof Duel) && !(fight instanceof BotDuel)
                                && !this.plugin.getConfiguration().getBoolean("disable-boxing-warning")) {
                            event.getDamager().sendMessage("§cBoxing only works in duels at the moment!");
                        }
                    }
                    FightStatistics attackerStatistics = fight.getStatistics(event.getEntity().getUniqueId());
                    if (attackerStatistics != null) {
                        attackerStatistics.setCurrentCombo(0);
                    }
                }
            }
            if (!(event.getDamager() instanceof Player)) {
                return;
            }

            Player attacker = (Player) event.getDamager();
            BattleKit currentKit = BattleKit.getCurrentKit(attacker);
            if (currentKit != null && currentKit.isOnlyBow()) {
                event.setCancelled(true);
                this.plugin.sendMessage(event.getDamager(), "not-pvp-fight");
            }
        } else {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPot(ProjectileLaunchEvent event) {
        ProjectileSource projectileSource = event.getEntity().getShooter();
        if (!(projectileSource instanceof Player && event.getEntity() instanceof ThrownPotion)) {
            return;
        }

        Player player = (Player) projectileSource;
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight == null) {
            return;
        }

        FightStatistics fightStatistics = fight.getStatistics(player);
        fightStatistics.setPotionsThrown(fightStatistics.getPotionsThrown() + 1);
    }

    @EventHandler
    public void onPot2(PotionSplashEvent event) {
        ProjectileSource projectileSource = event.getEntity().getShooter();
        if (!(projectileSource instanceof Player)) {
            return;
        }

        int durability = event.getEntity().getItem().getDurability();
        if (!(durability == 16389 || durability == 16421 || durability == 2586
                || event.getEntity().getItem().getType().getId() == 438)) {
            return;
        }

        Player player = (Player) projectileSource;
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight == null) {
            return;
        }

        FightStatistics fightStatistics = fight.getStatistics(player);
        boolean valid = true;
        for (Entity entity : event.getAffectedEntities()) {
            if (entity.getUniqueId() == player.getUniqueId() && entity instanceof LivingEntity) {
                fightStatistics.addIntensity(event.getIntensity((LivingEntity) entity));
                valid = false;
                break;
            }
        }
        if (valid) {
            fightStatistics.setPotionsMissed(fightStatistics.getPotionsMissed() + 1);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player)) {
            return;
        }

        Player shooter = (Player) event.getEntity().getShooter();
        if (shooter.hasMetadata("StrikePracticeProtected") && event.getEntityType() != EntityType.SPLASH_POTION) {
            event.setCancelled(true);
            try {
                ItemStack item = ((ThrownPotion) event.getEntity()).getItem();
                item.setAmount(1);
                shooter.getInventory().addItem(new ItemStack[] {item});
                item.setAmount(1);
            } catch (Exception ignored) {
            }
        }
        Fight fight = AbstractFight.getCurrentFight(shooter);
        if (fight == null) {
            return;
        }
        Projectile projectile = event.getEntity();
        this.trackedProjectiles.put(projectile, System.currentTimeMillis() + 60000L);
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        Projectile projectile = event.getEntity();
        this.trackedProjectiles.remove(projectile);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().removeMetadata("StrikePracticeProtected", this.plugin);
        AbstractFight.setCurrentFight(event.getPlayer(), null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != TeleportCause.ENDER_PEARL) {
            return;
        }

        Fight fight = AbstractFight.getCurrentFight(event.getPlayer());
        if (fight == null) {
            return;
        }

        Arena arena = fight.getArena();
        if (arena == null) {
            return;
        }

        boolean isInsideArena = LocationUtil.isInsideArena(arena, event.getTo());
        if (isInsideArena) {
            return;
        }

        SPDebugger.debug(() -> "Cancelled ender pearl teleportation outside of arena for player "
                + event.getPlayer().getName());
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        if (event.isCancelled() && SPDebugger.getDEBUG()) {
            SPDebugger.debug("teleportation of " + event.getPlayer().getName()
                    + " to " + new SerializableLocation(event.getTo()).toReadableString()
                    + " was cancelled. See below for the reason");
            throw new RuntimeException("debugging cancelled teleporation");
        }
    }
}
