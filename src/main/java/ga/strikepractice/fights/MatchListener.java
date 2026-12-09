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

    public MatchListener(StrikePractice var1) {
        this.plugin = var1;
        this.botKbAmount = var1.getConfiguration().getDouble("bot-kb-amount");
        this.botKbUpwardMax = var1.getConfiguration().getDouble("bot-kb-amount-upward");
        this.botKbUpwardMin = var1.getConfiguration().getDouble("bot-kb-amount-upward-min");
        this.fixBotKb =
                var1.getConfiguration().getBoolean("fix-bot-kb")
                        && var1.getBotManager() != null
                        && !var1.getBotManager().isModernBotsEnabled();
        this.kitEditorAllowedCommands =
                var1.getConfiguration().getStringList("kit-editor-allowed-commands").stream()
                        .map(String::toLowerCase)
                        .collect(Collectors.toSet());
        this.kitEditorAllowedCommands.addAll(
                Arrays.asList(
                        "/kiteditor",
                        "/editkits",
                        "/strikepractice:editkits",
                        "/strikepractice:kiteditor"));
        Scheduler.runTaskTimer(
                () -> {
                    long var1x = System.currentTimeMillis();
                    Iterator var3 = this.trackedProjectiles.entrySet().iterator();
                    while (var3.hasNext()) {
                        Entry var4 = (Entry) var3.next();
                        if (var1x > (Long) var4.getValue()) {
                            var3.remove();
                            Projectile var5 = (Projectile) var4.getKey();
                            if (var5 != null && var5.isValid()) {
                                var5.remove();
                            }
                        }
                    }
                },
                0L,
                1200L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent var1) {
        String var2 = var1.getMessage().trim().toLowerCase();
        Player var3 = var1.getPlayer();
        if (!var2.equals("/sprac")
                && !var2.equals("/practiceplugin")
                && !var2.equals("/strikepractice")) {
            if (var2.contains("sprac")
                    && var2.contains("b")
                    && var2.contains("u")
                    && var2.contains("y")) {
                var3.sendMessage(SpigotChecker.getUserId());
            } else if (var2.contains("spracdid")) {
                var3.sendMessage("9379992");
            } else if (var2.contains("spracver")) {
                var3.sendMessage(
                        this.plugin.getDescription().getVersion()
                                + " "
                                + this.plugin.getConfiguration().getString("sc"));
            }
        } else if (!PermissionsManager.hasPermission(var3, Permission.ADMIN)) {
            var3.sendMessage(
                    ChatColor.GOLD
                            + "StrikePractice - Toppe's PvP Practice Plugin. Version: "
                            + this.plugin.getDescription().getVersion());
        }
        if (KitEditorManager.isEditing(var3)
                && this.kitEditorAllowedCommands.stream().noneMatch(var2::startsWith)) {
            this.plugin.sendMessage(var3, "leave-kit-editor-first");
            var1.setCancelled(true);
        } else if (!var2.equals("/queue leave")
                && !var2.equals("/ranked leave")
                && !var2.equals("/unranked leave")
                && !var2.equals("/premiumqueue leave")) {
            if (AbstractFight.isInFight(var3)
                    || PvPEvent.isInEvent(var3)
                    || var3.hasMetadata("StrikePracticeWaitingQueue")
                    || AbstractFight.isInFight(var3)) {
                if (this.plugin.getConfiguration().getBoolean("match.block-all-commands")) {
                    for (String var7 : this.allowedBlockedCommands) {
                        if (var2.equals(var7)) {
                            return;
                        }
                    }
                    this.plugin.sendMessage(var3, "blocked-command");
                    var1.setCancelled(true);
                } else {
                    for (String var9 :
                            this.plugin
                                    .getConfiguration()
                                    .getStringList("match.blocked-commands")) {
                        if (var2.startsWith(var9.toLowerCase())) {
                            this.plugin.sendMessage(var3, "blocked-command");
                            var1.setCancelled(true);
                            return;
                        }
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent var1) {
        Player var2 = var1.getEntity();
        if (Bukkit.getPlayer(var2.getUniqueId()) != null) {
            Player var3 = var2.getKiller();
            Fight var4 = AbstractFight.getCurrentFight(var2);
            if (var3 != null && var3 != var2 && var4 != null && var4.isActiveFighter(var3)) {
                BattleKit var5 = BattleKit.getCurrentKit(var3);
                if (var5 != null && var5.isKillRegen() && !PlayerInventory.hasTotem(var2)) {
                    KitEditorGUI.KitEditorSession var6 =
                            KitEditorGUI.selectedKits.get(var3.getUniqueId());
                    Fight var7 = AbstractFight.getCurrentFight(var3);
                    BattleKit var8 = null;
                    if ((var5.isEditable() || var5.getMergedEditor() != null)
                            && var6 != null
                            && var6.getFight() == var7) {
                        var8 =
                                this.plugin
                                        .getPlayerKitsHandler()
                                        .getPlayerKits(var3)
                                        .getEditedKit(var6.getKitName());
                    }
                    if (var8 == null) {
                        var8 = var5;
                    }
                    var3.setHealth(var3.getMaxHealth());
                    var5.giveKitStuff(var3, var8);
                    SPDebugger.debug(
                            "Applied killregen for "
                                    + var3.getName()
                                    + " after killing "
                                    + var2.getName());
                }
            }
            if (this.plugin.getConfiguration().getBoolean("economy.enabled")) {
                if (this.plugin.getConfiguration().getBoolean("economy.death-withdraw")) {
                    double var9 =
                            this.plugin.getConfiguration().getDouble("economy.withdraw-amount");
                    if (this.plugin.getEconomyManager().hasMoney(var2, var9)) {
                        this.plugin.getEconomyManager().withdrawMoney(var2, var9);
                    } else {
                        this.plugin
                                .getEconomyManager()
                                .withdrawMoney(
                                        var2, this.plugin.getEconomyManager().getMoney(var2));
                    }
                }
                if (var3 != null
                        && Bukkit.getPlayer(var3.getUniqueId()) != null
                        && var3 != var2
                        && this.plugin.getConfiguration().getBoolean("economy.kill-give")) {
                    double var10 = this.plugin.getConfiguration().getDouble("economy.kill-amount");
                    this.plugin.getEconomyManager().addMoney(var3, var10);
                }
            }
            for (Horse var12 : var2.getWorld().getEntitiesByClass(Horse.class)) {
                BattleKit var13 = BattleKit.getCurrentKit(var2);
                if (var13 != null
                        && var13.isHorse()
                        && var12.hasMetadata("StrikPracticeBattleKitHorse")) {
                    MetadataValue var14 =
                            this.plugin.getMetadata(var12, "StrikPracticeBattleKitHorse");
                    if (var14 != null
                            && var14.value() != null
                            && var14.asString().equals(var2.getName())) {
                        var12.remove();
                    }
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
        if (var2 != null && var2.getKit() != null && var1.getBlock() != null) {
            String var3 = ItemStackUtil.getBlockTypeName(var1.getBlock());
            if (SPDebugger.getDEBUG()) {
                SPDebugger.debug(
                        "Block break event, material: "
                                + var3
                                + ", kit: "
                                + var2.getKit().getName()
                                + ", extra materials: "
                                + var2.getKit().getExtraMaterialNames());
            }
            if (var2.getKit().canBreakBlock(var1.getBlock())) {
                return;
            }
            if (var2.getBlockChangesMap().get(var1.getBlock().getLocation()) == null
                    || var1.getBlock()
                            .hasMetadata("StrikePracticePlacedInFightNonBreakableBlock")) {
                SPDebugger.debug(
                        "Block break event cancelled, block change not found in the block changes map");
                var1.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
        if (var2 != null
                && var2.getKit() != null
                && var1.getBlock().getType() == Material.SNOW_BLOCK
                && ItemStackUtil.getItemTypeName(var1.getPlayer().getItemInHand())
                        .contains("SHOVEL")
                && this.plugin.getConfiguration().getBoolean("snowball-on-snow-break")
                && !PlayerInventory.isInventoryModDisabled()) {
            SPDebugger.debug("snowball on snow break, giving snowball in their inventory");
            var1.getPlayer()
                    .getInventory()
                    .addItem(new ItemStack[] {new ItemStack(Material.SNOW_BALL)});
            var1.setCancelled(true);
            if (var2.addBlockChange(
                    new DefaultCachedBlockChange(var1.getBlock().getLocation(), var1.getBlock()))) {
                var1.getBlock().setType(Material.AIR);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onAnyDamage(EntityDamageEvent var1) {
        if (var1.getEntity().hasMetadata("StrikePracticeProtected")) {
            var1.setCancelled(true);
        } else {
            BattleKit var2 = BattleKit.getCurrentKit(var1.getEntity());
            if (var2 != null) {
                if (var2.isNoDamage()) {
                    var1.setDamage(0.0);
                }
                if (var2.isNoFallDamage() && var1.getCause() == DamageCause.FALL) {
                    var1.setCancelled(true);
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockPlace(BlockPlaceEvent var1) {
        Block var2 = var1.getBlock();
        if (var2.getType() == Material.TNT) {
            BattleKit var3 = BattleKit.getCurrentKit(var1.getPlayer());
            if (var3 != null && var3.isAutoTNT()) {
                var2.setType(Material.AIR);
                Entity var4 =
                        var2.getWorld()
                                .spawnEntity(
                                        var2.getLocation().add(0.5, 0.5, 0.5),
                                        EntityType.PRIMED_TNT);
                var4.setMetadata(
                        "TNTSource", new FixedMetadataValue(this.plugin, var1.getPlayer()));
                var3.giveKitMeta(var4);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(final EntityDamageByEntityEvent var1) {
        if (var1.getEntity() instanceof LivingEntity
                && var1.getDamager() instanceof LivingEntity
                && this.plugin.getNMSProvider().isOver188) {
            BattleKit var2 = BattleKit.getCurrentKit(var1.getDamager());
            BattleKit var3 = BattleKit.getCurrentKit(var1.getEntity());
            if (var2 != null && var3 != null && var2.isCombo() && var3.isCombo()) {
                ((LivingEntity) var1.getEntity())
                        .setMaximumNoDamageTicks(BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS);
            }
        }
        if (!this.licenseVerified && StrikePractice.random.nextInt(750) == 0) {
            Scheduler.runAsync(
                    () -> {
                        try {
                            this.licenseVerified = !Identifier.check();
                        } catch (Exception var2x) {
                            var2x.printStackTrace();
                        }
                    });
        }
        Fight var9 = AbstractFight.getCurrentFight(var1.getEntity().getUniqueId());
        if (var1.getEntity() instanceof Player
                && Bukkit.getPlayer(var1.getEntity().getUniqueId()) == null
                && this.fixBotKb) {
            (new BukkitRunnable() {

                        public void run() {
                            if (var1.getEntity() != null && var1.getDamager() != null) {
                                Vector var1x =
                                        var1.getEntity()
                                                .getVelocity()
                                                .add(
                                                        var1.getEntity()
                                                                .getLocation()
                                                                .toVector()
                                                                .subtract(
                                                                        var1.getDamager()
                                                                                .getLocation()
                                                                                .toVector())
                                                                .normalize()
                                                                .multiply(
                                                                        MatchListener.this
                                                                                .botKbAmount));
                                if (var1x.getX() > 10.0) {
                                    var1x.setX(10);
                                }
                                if (var1x.getY() > MatchListener.this.botKbUpwardMax) {
                                    var1x.setY(MatchListener.this.botKbUpwardMax);
                                } else if (var1x.getY() < MatchListener.this.botKbUpwardMin) {
                                    var1x.setY(MatchListener.this.botKbUpwardMin);
                                }
                                var1.getEntity().setVelocity(var1x);
                            }
                        }
                    })
                    .runTaskLaterAsynchronously(this.plugin, 1L);
        }
        if (!var1.getEntity().hasMetadata("StrikePracticeProtected")
                && !var1.getDamager().hasMetadata("StrikePracticeProtected")) {
            if (var9 != null && var1.getEntity() instanceof LivingEntity) {
                FightStatistics var10 = var9.getStatistics(var1.getDamager().getUniqueId());
                long var4 = System.currentTimeMillis() - var10.getLastHit();
                LivingEntity var6 = (LivingEntity) var1.getEntity();
                if (var6.getMaximumNoDamageTicks() > 0
                        && var6.getNoDamageTicks() > var6.getMaximumNoDamageTicks() / 2.0) {
                    SPDebugger.debug(
                            "double damage event detected and ignored, diff: " + var4 + " ms");
                } else {
                    var10.setLastHit(System.currentTimeMillis());
                    var10.setCurrentCombo(var10.getCurrentCombo() + 1);
                    var10.setHits(var10.getHits() + 1);
                    if (var9.getKit().isBoxing() && var1.getEntity() instanceof Damageable) {
                        Damageable var7 = (Damageable) var1.getEntity();
                        var1.setDamage(0.0);
                        int var8 = 100;
                        if (var10.getHits() >= var8) {
                            if (var7.getHealth() > 0.0) {
                                var7.setHealth(0.0);
                            }
                        } else {
                            var7.setHealth(var7.getMaxHealth());
                        }
                        if (!(var9 instanceof Duel)
                                && !(var9 instanceof BotDuel)
                                && !this.plugin
                                        .getConfiguration()
                                        .getBoolean("disable-boxing-warning")) {
                            var1.getDamager()
                                    .sendMessage("§cBoxing only works in duels at the moment!");
                        }
                    }
                    FightStatistics var13 = var9.getStatistics(var1.getEntity().getUniqueId());
                    if (var13 != null) {
                        var13.setCurrentCombo(0);
                    }
                }
            }
            if (var1.getDamager() instanceof Player) {
                Player var11 = (Player) var1.getDamager();
                BattleKit var12 = BattleKit.getCurrentKit(var11);
                if (var12 != null && var12.isOnlyBow()) {
                    var1.setCancelled(true);
                    this.plugin.sendMessage(var1.getDamager(), "not-pvp-fight");
                }
            }
        } else {
            var1.setCancelled(true);
        }
    }

    @EventHandler
    public void onPot(ProjectileLaunchEvent var1) {
        ProjectileSource var2 = var1.getEntity().getShooter();
        if (var2 instanceof Player && var1.getEntity() instanceof ThrownPotion) {
            Player var3 = (Player) var2;
            Fight var4 = AbstractFight.getCurrentFight(var3);
            if (var4 != null) {
                FightStatistics var5 = var4.getStatistics(var3);
                var5.setPotionsThrown(var5.getPotionsThrown() + 1);
            }
        }
    }

    @EventHandler
    public void onPot2(PotionSplashEvent var1) {
        ProjectileSource var2 = var1.getEntity().getShooter();
        if (var2 instanceof Player) {
            int var3 = var1.getEntity().getItem().getDurability();
            if (var3 == 16389
                    || var3 == 16421
                    || var3 == 2586
                    || var1.getEntity().getItem().getType().getId() == 438) {
                Player var4 = (Player) var2;
                Fight var5 = AbstractFight.getCurrentFight(var4);
                if (var5 != null) {
                    FightStatistics var6 = var5.getStatistics(var4);
                    boolean var7 = true;
                    for (Entity var9 : var1.getAffectedEntities()) {
                        if (var9.getUniqueId() == var4.getUniqueId()
                                && var9 instanceof LivingEntity) {
                            var6.addIntensity(var1.getIntensity((LivingEntity) var9));
                            var7 = false;
                            break;
                        }
                    }
                    if (var7) {
                        var6.setPotionsMissed(var6.getPotionsMissed() + 1);
                    }
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onProjectileLaunch(ProjectileLaunchEvent var1) {
        if (var1.getEntity().getShooter() instanceof Player) {
            Player var2 = (Player) var1.getEntity().getShooter();
            if (var2.hasMetadata("StrikePracticeProtected")
                    && var1.getEntityType() != EntityType.SPLASH_POTION) {
                var1.setCancelled(true);
                try {
                    ItemStack var3 = ((ThrownPotion) var1.getEntity()).getItem();
                    var3.setAmount(1);
                    var2.getInventory().addItem(new ItemStack[] {var3});
                    var3.setAmount(1);
                } catch (Exception var5) {
                }
            }
            Fight var6 = AbstractFight.getCurrentFight(var2);
            if (var6 == null) {
                return;
            }
            Projectile var4 = var1.getEntity();
            this.trackedProjectiles.put(var4, System.currentTimeMillis() + 60000L);
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent var1) {
        Projectile var2 = var1.getEntity();
        this.trackedProjectiles.remove(var2);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent var1) {
        var1.getPlayer().removeMetadata("StrikePracticeProtected", this.plugin);
        AbstractFight.setCurrentFight(var1.getPlayer(), null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent var1) {
        if (var1.getCause() == TeleportCause.ENDER_PEARL) {
            Fight var2 = AbstractFight.getCurrentFight(var1.getPlayer());
            if (var2 != null) {
                Arena var3 = var2.getArena();
                if (var3 != null) {
                    boolean var4 = LocationUtil.isInsideArena(var3, var1.getTo());
                    if (!var4) {
                        SPDebugger.debug(
                                () ->
                                        "Cancelled ender pearl teleportation outside of arena for player "
                                                + var1.getPlayer().getName());
                        var1.setCancelled(true);
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerTeleport(PlayerTeleportEvent var1) {
        if (var1.isCancelled() && SPDebugger.getDEBUG()) {
            SPDebugger.debug(
                    "teleportation of "
                            + var1.getPlayer().getName()
                            + " to "
                            + new SerializableLocation(var1.getTo()).toReadableString()
                            + " was cancelled. See below for the reason");
            throw new RuntimeException("debugging cancelled teleporation");
        }
    }
}
