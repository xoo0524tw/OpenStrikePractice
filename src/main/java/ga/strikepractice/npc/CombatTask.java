package ga.strikepractice.npc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.FightStatistics;
import ga.strikepractice.fights.other.FFAFight;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SoundManager;
import ga.strikepractice.utils.VersionUtil;

import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.Potion;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CombatTask extends BukkitRunnable {
    private final StrikePractice plugin;

    List<UUID> players;

    public Fight fight;

    CitizensNPC.Difficulty difficulty;

    private CitizensNPC bot;
    private double targetDistanceSq = 22500.0;
    private boolean kitGiven;
    private boolean navigatorConfigured;
    private boolean healing;
    private final double reach;
    private final double difficultyLevel;
    private Player target = null;
    private long lastPearlTime;
    private int pearlsLeft;
    public boolean destroyed;
    private final BattleKit kit;

    public CombatTask(CitizensNPC var1, List<UUID> var2, Fight var3, CitizensNPC.Difficulty var4) {
        this(var1, var2, var3, var4, var3.getKit());
    }

    public CombatTask(
            final CitizensNPC var1,
            final List<UUID> var2,
            Fight var3,
            CitizensNPC.Difficulty var4,
            BattleKit var5) {
        this.fight = var3;
        this.kit = var5;
        this.bot = var1;
        this.players = var2;
        this.difficulty = var4;
        int var6 = 2;
        this.plugin = StrikePractice.getInstance();
        if (!var1.isSpawned()) {
            var1.getNPC().spawn(var1.spawnLocation);
        }
        if (var4 == CitizensNPC.Difficulty.HACKER) {
            var6 = 1;
        }
        this.reach = var4.getReach();
        this.difficultyLevel = var4.ordinal();
        this.bot.getNPC().getNavigator().getDefaultParameters().range(128.0F);
        if (var5 != null && var5.isStickSpawn()) {
            (new BukkitRunnable() {

                        int count =
                                CombatTask.this.plugin.getConfiguration().getInt("countdown-time")
                                                * 2
                                        + 2;

                        public void run() {
                            this.count--;
                            if (this.count == 0) {
                                this.cancel();
                            }
                            try {
                                var1.getNPC()
                                        .teleport(var1.spawnLocation, TeleportCause.ENDER_PEARL);
                            } catch (Exception var2x) {
                            }
                        }
                    })
                    .runTaskTimer(this.plugin, 10L, 10L);
        }
        int var7 = this.plugin.getConfiguration().getInt("countdown-time") * 20;
        if (this.plugin.getConfiguration().getBoolean("main-thread-bot")) {
            this.runTaskTimer(StrikePractice.getInstance(), var7, var6);
        } else {
            this.runTaskTimerAsynchronously(StrikePractice.getInstance(), var7, var6);
        }
        (new BukkitRunnable() {
                    public void run() {
                        if (var2 != null
                                && !CombatTask.this.destroyed
                                && !var2.isEmpty()
                                && !var1.isDestroyed()
                                && var1.isSpawned()
                                && var1.getBukkitEntity() != null) {
                            if (CombatTask.this.target != null
                                    && !CombatTask.this.healing
                                    && CombatTask.this.target.getWorld()
                                            == var1.getBukkitEntity().getWorld()) {
                                if (CombatTask.this.targetDistanceSq
                                                <= CombatTask.this.reach
                                                        * CombatTask.this.reach
                                                        * 1.5
                                        && StrikePractice.random.nextDouble() > 0.7) {
                                    var1.getNPC()
                                            .getNavigator()
                                            .setTarget(CombatTask.this.target, true);
                                } else if (var1.getBukkitEntity().getFallDistance() < 0.1) {
                                    var1.getNPC()
                                            .getNavigator()
                                            .setTarget(CombatTask.this.target.getLocation());
                                }
                            }
                        } else {
                            this.cancel();
                        }
                    }
                })
                .runTaskTimer(this.plugin, var7, var6);
    }

    public void run() {
        if (!this.destroyed
                && this.players != null
                && !this.players.isEmpty()
                && this.bot != null
                && !this.bot.isDestroyed()) {
            Player var1 = this.bot.getBukkitEntity();
            if (this.bot.isSpawned() && var1 != null) {
                if (!this.kitGiven) {
                    this.bot.getNPC().setProtected(false);
                    this.giveKit(this.kit);
                }
                if (!this.navigatorConfigured) {
                    this.navigatorConfigured = true;
                    if (this.difficulty == CitizensNPC.Difficulty.HARD
                            || this.difficulty == CitizensNPC.Difficulty.HACKER) {
                        this.bot.getNPC().getNavigator().getLocalParameters().speedModifier(1.33F);
                    }
                    this.bot.getNPC().getNavigator().getLocalParameters().attackRange(this.reach);
                    this.bot
                            .getNPC()
                            .getNavigator()
                            .getLocalParameters()
                            .stuckAction((var0, var1x) -> false);
                }
                if (!var1.isDead() && var1.getLocation().getBlockY() < 0) {
                    Scheduler.runSync(
                            () -> {
                                if (this.bot != null && this.bot.getBukkitEntity() != null) {
                                    this.bot.getBukkitEntity().setHealth(0.0);
                                }
                            });
                    return;
                }
                if (this.target != null
                        && this.plugin.getSpectatorHandler().isSpectator(this.target)) {
                    this.target = null;
                    return;
                }
                this.targetDistanceSq =
                        this.target != null && this.target.getWorld() == var1.getWorld()
                                ? this.target.getLocation().distanceSquared(var1.getLocation())
                                : 22500.0;
                Location var2 = this.bot.getNPC().getNavigator().getTargetAsLocation();
                if (this.fight instanceof FFAFight
                        && this.players.size() < 2
                        && StrikePractice.random.nextInt(120) == 0) {
                    this.players = new ArrayList<>(((FFAFight) this.fight).getPlayers());
                }
                if (var2 == null || StrikePractice.random.nextInt(10) == 0) {
                    for (UUID var4 : this.players) {
                        Player var5 = Bukkit.getPlayer(var4);
                        if (var5 != null
                                && !this.plugin.getSpectatorHandler().isSpectator(var5)
                                && var5.getWorld().getName().equals(var1.getWorld().getName())) {
                            double var6 = var1.getLocation().distanceSquared(var5.getLocation());
                            if (var6 < this.targetDistanceSq) {
                                this.target = var5;
                                this.targetDistanceSq = var6;
                            }
                        }
                    }
                }
                if (this.target != null && !this.healing) {
                    double var10 = var1.getHealth();
                    double var12 = this.target.getHealth();
                    if (this.pearlsLeft > 0
                            && this.targetDistanceSq < 576.0
                            && this.targetDistanceSq > 30.25
                            && var10 > var12
                            && var12 < 15.0
                            && System.currentTimeMillis() - this.lastPearlTime > 10000L
                            && StrikePractice.random.nextInt(var12 >= 1.0 ? (int) var12 : 1) == 0) {
                        this.lastPearlTime = System.currentTimeMillis();
                        this.pearlsLeft--;
                        Vector var7 =
                                this.target
                                        .getLocation()
                                        .subtract(0.0, 2.0, 0.0)
                                        .toVector()
                                        .subtract(
                                                this.bot
                                                        .getBukkitEntity()
                                                        .getLocation()
                                                        .toVector());
                        double var8 = Math.atan2(-var7.getX(), var7.getZ());
                        Scheduler.runSync(
                                () -> {
                                    CitizensNPC.assumePose(
                                            this.bot.getBukkitEntity(),
                                            (float)
                                                    Math.toDegrees(
                                                            (var8 + (Math.PI * 2)) % (Math.PI * 2)),
                                            10.0F);
                                    Projectile var3 =
                                            this.bot
                                                    .getBukkitEntity()
                                                    .launchProjectile(EnderPearl.class);
                                    var3.setMetadata(
                                            "BOT_PEARL", new FixedMetadataValue(this.plugin, true));
                                });
                    }
                    this.bot.getNPC().getNavigator().setPaused(false);
                }
                if (var2 != null && !var1.isSprinting()) {
                    var1.setSprinting(true);
                }
                double var11 =
                        this.reach
                                + this.difficultyLevel
                                + StrikePractice.random.nextDouble() * 3.0;
                if (this.targetDistanceSq < var11 * var11
                        && !this.bot.getNPC().getNavigator().isPaused()
                        && !this.healing) {
                    this.bot.swingMainArm();
                }
                if (!var1.isDead()) {
                    this.tryHeal();
                }
            }
        } else {
            this.cancel();
        }
    }

    public synchronized void cancel() {
        super.cancel();
        this.bot = null;
        this.target = null;
    }

    public void giveKit(final BattleKit var1) {
        var1.getInventory().stream()
                .filter(var0 -> var0 != null && var0.getType() == Material.ENDER_PEARL)
                .forEach(var1x -> this.pearlsLeft = this.pearlsLeft + var1x.getAmount());
        if (!this.plugin.getConfiguration().getBoolean("enable-bot-pearling")) {
            this.pearlsLeft = 0;
        }
        (new BukkitRunnable() {
                    public void run() {
                        if (CombatTask.this.bot != null
                                && CombatTask.this.bot.getBukkitEntity() != null) {
                            if (!CombatTask.this
                                    .plugin
                                    .getConfiguration()
                                    .isBoolean("no-strike-velocity")) {
                                CombatTask.this
                                        .bot
                                        .getNPC()
                                        .addTrait(
                                                new Trait("strike_velocity") {

                                                    int counter = 0;

                                                    public boolean isRunImplemented() {
                                                        return true;
                                                    }

                                                    public void run() {
                                                        if (this.counter++ % 3 == 0
                                                                && this.npc.getEntity() != null
                                                                && !this.npc
                                                                        .getNavigator()
                                                                        .isNavigating()
                                                                && !this.npc
                                                                        .getEntity()
                                                                        .isOnGround()
                                                                && !CombatTask.this.isInLiquid(
                                                                        this.npc.getEntity())) {
                                                            CombatTask.this
                                                                    .plugin
                                                                    .getNMSProvider()
                                                                    .getAccess()
                                                                    .moveEntity(
                                                                            this.npc.getEntity(),
                                                                            0.0F,
                                                                            0.0F);
                                                        }
                                                    }
                                                });
                            }
                            (new BukkitRunnable() {
                                        public void run() {
                                            if ((CombatTask.this.hasGoldenApple()
                                                            || CombatTask.this.hasEnchantedGapple())
                                                    && !CombatTask.this.healing) {
                                                CombatTask.this.eatGoldenApple();
                                            }
                                        }
                                    })
                                    .runTaskLater(CombatTask.this.plugin, 20L);
                            this.cancel();
                            CombatTask.this
                                    .bot
                                    .getBukkitEntity()
                                    .addPotionEffects(var1.getPotions());
                            CombatTask.this
                                    .bot
                                    .getBukkitEntity()
                                    .getInventory()
                                    .setContents(var1.getInv());
                            CombatTask.this
                                    .bot
                                    .getBukkitEntity()
                                    .getInventory()
                                    .setHelmet(var1.getHelmet());
                            CombatTask.this
                                    .bot
                                    .getBukkitEntity()
                                    .getInventory()
                                    .setChestplate(var1.getChestplate());
                            CombatTask.this
                                    .bot
                                    .getBukkitEntity()
                                    .getInventory()
                                    .setLeggings(var1.getLeggings());
                            CombatTask.this
                                    .bot
                                    .getBukkitEntity()
                                    .getInventory()
                                    .setBoots(var1.getBoots());
                            if (var1.isCombo()) {
                                CombatTask.this
                                        .bot
                                        .getBukkitEntity()
                                        .setMaximumNoDamageTicks(
                                                BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS);
                            }
                            AbstractFight.setCurrentFight(
                                    CombatTask.this.bot.getBukkitEntity(), CombatTask.this.fight);
                            CombatTask.this.kitGiven = true;
                        }
                    }
                })
                .runTaskLater(StrikePractice.getInstance(), 30L);
    }

    private boolean isInLiquid(Entity var1) {
        if (var1 != null && var1.getLocation().getBlock() != null) {
            Material var2 = var1.getLocation().getBlock().getType();
            return var2 == Material.WATER
                    || var2 == Material.STATIONARY_WATER
                    || var2 == Material.LAVA
                    || var2 == Material.STATIONARY_LAVA;
        } else {
            return false;
        }
    }

    public void tryHeal() {
        if (!this.healing && this.bot != null) {
            Player var1 = this.bot.getBukkitEntity();
            double var2 = var1.getHealth();
            if (var2 <= 10.0
                    && (this.target == null || var1.getHealth() < this.target.getHealth())) {
                Scheduler.runSync(
                        () -> {
                            if (this.bot != null && this.bot.getBukkitEntity() != null) {
                                if ((!this.throwHealPotion()
                                                || !(var2 >= StrikePractice.random.nextInt(8)))
                                        && !this.eatSoup()) {
                                    if (!this.hasEnchantedGapple() || !this.eatGoldenApple()) {
                                        this.eatSoup();
                                    }
                                }
                            }
                        });
            }
        }
    }

    private boolean hasEnchantedGapple() {
        if (this.bot != null && this.bot.getBukkitEntity() != null) {
            for (ItemStack var4 : this.bot.getBukkitEntity().getInventory().getContents()) {
                if (var4 != null
                        && var4.getType() == Material.GOLDEN_APPLE
                        && var4.getDurability() > 0) {
                    return true;
                }
            }
            return false;
        } else {
            return false;
        }
    }

    private boolean hasGoldenApple() {
        if (this.bot != null && this.bot.getBukkitEntity() != null) {
            for (ItemStack var4 : this.bot.getBukkitEntity().getInventory().getContents()) {
                if (var4 != null && var4.getType() == Material.GOLDEN_APPLE) {
                    return true;
                }
            }
            return false;
        } else {
            return false;
        }
    }

    private boolean eatGoldenApple() {
        ItemStack var1 = null;
        for (ItemStack var5 : this.bot.getBukkitEntity().getInventory().getContents()) {
            if (var5 != null && var5.getType() == Material.GOLDEN_APPLE) {
                var1 = var5.clone();
            }
        }
        if (var1 != null) {
            final boolean var6 = var1.getDurability() > 0;
            this.healing = true;
            final ItemStack var7 = var1;
            (new BukkitRunnable() {
                        public void run() {
                            int var1x = -1;
                            final Player var2 = CombatTask.this.bot.getBukkitEntity();
                            if (var2 != null) {
                                for (int var3 = 0; var3 < 9; var3++) {
                                    if (var2.getInventory().getItem(var3) != null
                                            && var2.getInventory().getItem(var3).getType()
                                                    == var7.getType()) {
                                        var1x = var3;
                                        break;
                                    }
                                }
                                if (var1x == -1) {
                                    if (CombatTask.this.bot != null
                                            && CombatTask.this.bot.getNPC() != null
                                            && CombatTask.this.bot.isSpawned()
                                            && CombatTask.this.bot.getNPC().getNavigator()
                                                    != null) {
                                        CombatTask.this
                                                .bot
                                                .getNPC()
                                                .getNavigator()
                                                .setPaused(false);
                                        var2.getInventory().setHeldItemSlot(0);
                                        CombatTask.this.healing = false;
                                    }
                                } else {
                                    var2.getInventory().setHeldItemSlot(var1x);
                                    CombatTask.this.playUseItemAnimation(var2);
                                    try {
                                        PlayerAnimation.class.getField("EAT_FOOD");
                                        PlayerAnimation.EAT_FOOD.play(var2);
                                    } catch (Error | Exception var4) {
                                        SPDebugger.debug("Could not find EAT_FOOD");
                                    }
                                    (new BukkitRunnable() {
                                                public void run() {
                                                    if (CombatTask.this.bot != null
                                                            && var2 != null) {
                                                        CombatTask.this
                                                                .bot
                                                                .getNPC()
                                                                .getNavigator()
                                                                .setPaused(true);
                                                        if (!var6) {
                                                            var2.addPotionEffect(
                                                                    new PotionEffect(
                                                                            PotionEffectType
                                                                                    .REGENERATION,
                                                                            40,
                                                                            1));
                                                            var2.addPotionEffect(
                                                                    new PotionEffect(
                                                                            PotionEffectType
                                                                                    .ABSORPTION,
                                                                            2400,
                                                                            1));
                                                        } else {
                                                            var2.addPotionEffect(
                                                                    new PotionEffect(
                                                                            PotionEffectType
                                                                                    .REGENERATION,
                                                                            600,
                                                                            4));
                                                            var2.addPotionEffect(
                                                                    new PotionEffect(
                                                                            PotionEffectType
                                                                                    .ABSORPTION,
                                                                            2400,
                                                                            1));
                                                            var2.addPotionEffect(
                                                                    new PotionEffect(
                                                                            PotionEffectType
                                                                                    .DAMAGE_RESISTANCE,
                                                                            6000,
                                                                            0));
                                                            var2.addPotionEffect(
                                                                    new PotionEffect(
                                                                            PotionEffectType
                                                                                    .FIRE_RESISTANCE,
                                                                            6000,
                                                                            0));
                                                        }
                                                        ItemStackUtil.removeItems(
                                                                var2.getInventory(), var7, 1);
                                                        (new BukkitRunnable() {

                                                                    int counter = var6 ? 60 : 4;

                                                                    final double healAmount =
                                                                            var6 ? 8.0 : 2.0;

                                                                    public void run() {
                                                                        if (CombatTask.this.bot
                                                                                        != null
                                                                                && var2 != null) {
                                                                            this.counter--;
                                                                            if (this.counter < 0) {
                                                                                this.cancel();
                                                                                var2
                                                                                        .removePotionEffect(
                                                                                                PotionEffectType
                                                                                                        .REGENERATION);
                                                                            } else if (CombatTask
                                                                                                    .this
                                                                                                    .bot
                                                                                            != null
                                                                                    && var2
                                                                                            != null) {
                                                                                double var1 =
                                                                                        var2
                                                                                                .getHealth();
                                                                                double var3 =
                                                                                        var2
                                                                                                .getMaxHealth();
                                                                                if (var1 < var3) {
                                                                                    double var5 =
                                                                                            var3
                                                                                                    - var1;
                                                                                    double var7x =
                                                                                            Math
                                                                                                    .min(
                                                                                                            var5,
                                                                                                            this
                                                                                                                    .healAmount);
                                                                                    double var9 =
                                                                                            var1
                                                                                                    + var7x;
                                                                                    if (var9
                                                                                            > var3) {
                                                                                        var9 = var3;
                                                                                    }
                                                                                    var2.setHealth(
                                                                                            var9);
                                                                                }
                                                                            }
                                                                        } else {
                                                                            this.cancel();
                                                                        }
                                                                    }
                                                                })
                                                                .runTaskTimer(
                                                                        CombatTask.this.plugin,
                                                                        4L,
                                                                        10L);
                                                        (new BukkitRunnable() {
                                                                    public void run() {
                                                                        if (CombatTask.this.bot
                                                                                        != null
                                                                                && CombatTask.this
                                                                                                .bot
                                                                                                .getNPC()
                                                                                        != null
                                                                                && CombatTask.this
                                                                                        .bot
                                                                                        .isSpawned()
                                                                                && CombatTask.this
                                                                                                .bot
                                                                                                .getNPC()
                                                                                                .getNavigator()
                                                                                        != null) {
                                                                            CombatTask.this
                                                                                    .bot
                                                                                    .getNPC()
                                                                                    .getNavigator()
                                                                                    .setPaused(
                                                                                            false);
                                                                            var2.getInventory()
                                                                                    .setHeldItemSlot(
                                                                                            0);
                                                                            CombatTask.this
                                                                                            .healing =
                                                                                    false;
                                                                        }
                                                                    }
                                                                })
                                                                .runTaskLater(
                                                                        StrikePractice
                                                                                .getInstance(),
                                                                        4L);
                                                    }
                                                }
                                            })
                                            .runTaskLater(StrikePractice.getInstance(), 35L);
                                }
                            }
                        }
                    })
                    .runTaskLater(
                            StrikePractice.getInstance(), StrikePractice.random.nextInt(2) + 1);
            return true;
        } else {
            return false;
        }
    }

    private boolean eatSoup() {
        ItemStack var1 = null;
        for (ItemStack var5 : this.bot.getBukkitEntity().getInventory().getContents()) {
            if (var5 != null && var5.getType() == Material.MUSHROOM_SOUP) {
                var1 = var5.clone();
            }
        }
        if (var1 == null) {
            return false;
        }
        this.healing = true;
        this.bot.getNPC().getNavigator().setPaused(true);
        final ItemStack var6 = var1;
        ItemStack var7 = null;
        for (int var8 = 0; var8 < 9; var8++) {
            if (this.bot.getBukkitEntity().getInventory().getItem(var8) != null
                    && this.bot.getBukkitEntity().getInventory().getItem(var8).equals(var1)) {
                var7 = this.bot.getBukkitEntity().getInventory().getItem(var8);
                this.bot.getBukkitEntity().getInventory().setHeldItemSlot(var8);
                break;
            }
        }
        if (var7 == null) {
            this.bot.getBukkitEntity().getInventory().setHeldItemSlot(1);
            ItemStackUtil.removeItems(this.bot.getBukkitEntity().getInventory(), var6, 1);
            for (int var9 = 9; var9 < 36; var9++) {
                if (!ItemStackUtil.isValid(this.bot.getBukkitEntity().getItemInHand())) {
                    this.bot
                            .getBukkitEntity()
                            .getInventory()
                            .setItem(var9, this.bot.getBukkitEntity().getItemInHand());
                    break;
                }
            }
            this.bot.getBukkitEntity().setItemInHand(var1);
        }
        this.bot.getBukkitEntity().setItemInHand(var6);
        (new BukkitRunnable() {
                    public void run() {
                        if (CombatTask.this.bot != null
                                && CombatTask.this.bot.getBukkitEntity() != null
                                && !CombatTask.this.bot.getBukkitEntity().isDead()) {
                            final Player var1x = CombatTask.this.bot.getBukkitEntity();
                            ItemStackUtil.removeItems(var1x.getInventory(), var6, var6.getAmount());
                            if (!var1x.isDead()) {
                                var1x.setHealth(
                                        var1x.getHealth() < 13.0 ? var1x.getHealth() + 7.0 : 20.0);
                                CombatTask.this.playUseItemAnimation(var1x);
                                ItemStack var2 = var1x.getItemInHand();
                                if (var2 != null
                                        && (var2.getType() == Material.MUSHROOM_SOUP
                                                || !ItemStackUtil.isValid(var2))) {
                                    var1x.setItemInHand(new ItemStack(Material.BOWL));
                                }
                                (new BukkitRunnable() {
                                            public void run() {
                                                if (CombatTask.this.bot != null
                                                        && CombatTask.this.bot.getNPC() != null
                                                        && CombatTask.this.bot.isSpawned()
                                                        && CombatTask.this
                                                                        .bot
                                                                        .getNPC()
                                                                        .getNavigator()
                                                                != null) {
                                                    CombatTask.this
                                                            .bot
                                                            .getNPC()
                                                            .getNavigator()
                                                            .setPaused(false);
                                                    ItemStack var1xx = var1x.getItemInHand();
                                                    if (var1xx != null) {
                                                        Item var2 =
                                                                var1x.getWorld()
                                                                        .dropItem(
                                                                                var1x
                                                                                        .getEyeLocation(),
                                                                                var1xx);
                                                        if (var1xx.getType()
                                                                        == Material.MUSHROOM_SOUP
                                                                || var1xx.getType()
                                                                        == Material.BOWL) {
                                                            var1x.setItemInHand(
                                                                    new ItemStack(Material.AIR));
                                                        }
                                                        var1x.getInventory().setHeldItemSlot(0);
                                                        CombatTask.this.healing = false;
                                                        Bukkit.getScheduler()
                                                                .scheduleSyncDelayedTask(
                                                                        StrikePractice
                                                                                .getInstance(),
                                                                        () -> {
                                                                            if (var2 != null) {
                                                                                var2.remove();
                                                                            }
                                                                        },
                                                                        30L);
                                                    }
                                                }
                                            }
                                        })
                                        .runTaskLater(
                                                StrikePractice.getInstance(),
                                                StrikePractice.random.nextInt(1) + 1);
                            }
                        }
                    }
                })
                .runTaskLater(StrikePractice.getInstance(), StrikePractice.random.nextInt(1) + 1);
        return true;
    }

    private boolean throwHealPotion() {
        if (this.bot.getBukkitEntity() == null) {
            return true;
        }
        if (!this.bot.getBukkitEntity().isOnGround()
                && this.bot.getBukkitEntity().getLocation().getY()
                                - this.bot.getBukkitEntity().getLocation().getBlockY()
                        > 0.35
                && StrikePractice.random.nextInt(2) == 0) {
            return true;
        }
        final ItemStack var1 = this.findHealPotion();
        if (var1 == null) {
            return false;
        }
        this.healing = true;
        final int[] var2 = new int[] {0};
        this.bot.getBukkitEntity().getInventory().setHeldItemSlot(2);
        if (!ItemStackUtil.isValid(this.bot.getBukkitEntity().getItemInHand())) {
            var2[0]++;
            this.bot.getBukkitEntity().getInventory().setItemInHand(var1);
        }
        Location var3 =
                this.bot
                        .getBukkitEntity()
                        .getLocation()
                        .add(
                                this.bot
                                        .getBukkitEntity()
                                        .getLocation()
                                        .getDirection()
                                        .normalize()
                                        .multiply(-5))
                        .subtract(0.0, 2.0, 0.0);
        this.bot.getNPC().getNavigator().setTarget(var3);
        (new BukkitRunnable() {
                    final int retreatTicks = StrikePractice.random.nextInt(3) + 3;

                    int counter = this.retreatTicks;

                    public void run() {
                        if (CombatTask.this.bot != null
                                && CombatTask.this.bot.getNPC() != null
                                && CombatTask.this.bot.isSpawned()
                                && CombatTask.this.bot.getNPC().getNavigator() != null) {
                            this.counter--;
                            if (this.counter == 0) {
                                this.cancel();
                                CombatTask.this.bot.swingMainArm();
                                final ThrownPotion var1x = CombatTask.this.throwPotion(var1);
                                var2[0]++;
                                CombatTask.this
                                        .bot
                                        .getNPC()
                                        .getNavigator()
                                        .setTarget(var1x.getLocation());
                                (new BukkitRunnable() {
                                            public void run() {
                                                if (CombatTask.this.bot != null
                                                        && CombatTask.this.healing
                                                        && var1x != null
                                                        && CombatTask.this.bot.getNPC() != null
                                                        && CombatTask.this.bot.getNPC().isSpawned()
                                                        && !CombatTask.this
                                                                .bot
                                                                .getBukkitEntity()
                                                                .isDead()
                                                        && !var1x.isDead()) {
                                                    CombatTask.this
                                                            .bot
                                                            .getNPC()
                                                            .getNavigator()
                                                            .setTarget(var1x.getLocation());
                                                } else {
                                                    this.cancel();
                                                }
                                            }
                                        })
                                        .runTaskTimer(CombatTask.this.plugin, 0L, 1L);
                                Player var2x = CombatTask.this.bot.getBukkitEntity();
                                PlayerInventory var3x =
                                        CombatTask.this.bot.getBukkitEntity().getInventory();
                                for (int var4 = 0; var4 < var3x.getContents().length; var4++) {
                                    ItemStack var5 = var3x.getItem(var4);
                                    if (var5 != null
                                            && (var5.getDurability() == 16421
                                                    || var5.getDurability() == 16453
                                                    || var5.getType().getId() == 438
                                                            && CombatTask.this.plugin
                                                                    .getNMSProvider()
                                                                    .isOver188)) {
                                        if (var2[0] > 0) {
                                            var2[0]--;
                                            var3x.setItem(var4, new ItemStack(Material.AIR));
                                        } else if (var2x.getHealth() <= 6.0
                                                && CombatTask.this.isModernVersion()) {
                                            var3x.setItem(var4, new ItemStack(Material.AIR));
                                            CombatTask.this.throwPotion(var1);
                                            break;
                                        }
                                    }
                                }
                                (new BukkitRunnable() {
                                            public void run() {
                                                if (CombatTask.this.bot != null
                                                        && CombatTask.this.bot.getNPC() != null
                                                        && CombatTask.this.bot.isSpawned()
                                                        && CombatTask.this
                                                                        .bot
                                                                        .getNPC()
                                                                        .getNavigator()
                                                                != null) {
                                                    CombatTask.this
                                                            .bot
                                                            .getBukkitEntity()
                                                            .getInventory()
                                                            .setHeldItemSlot(0);
                                                    CombatTask.this.healing = false;
                                                    CombatTask.this.run();
                                                }
                                            }
                                        })
                                        .runTaskLater(StrikePractice.getInstance(), 2L);
                            }
                        } else {
                            this.cancel();
                        }
                    }
                })
                .runTaskTimer(StrikePractice.getInstance(), 1L, 1L);
        return true;
    }

    private boolean isModernVersion() {
        return VersionUtil.IS_13_PLUS;
    }

    private ItemStack findHealPotion() {
        for (ItemStack var4 : this.bot.getBukkitEntity().getInventory().getContents()) {
            if (var4 != null
                    && (var4.getDurability() == 16421
                            || var4.getDurability() == 16453
                            || var4.getType().getId() == 438
                                    && this.plugin.getNMSProvider().isOver188)) {
                return var4.clone();
            }
        }
        return null;
    }

    private ThrownPotion throwPotion(ItemStack var1) {
        Player var2 = this.bot.getBukkitEntity();
        if (this.plugin.getConfiguration().getBoolean("bot-fast-potions")) {
            ThrownPotion var5 =
                    (ThrownPotion)
                            var2.getWorld()
                                    .spawnEntity(var2.getEyeLocation(), EntityType.SPLASH_POTION);
            SoundManager.playSoundAt(var2.getLocation(), "SHOOT_ARROW", 0.4F, 0.1F);
            if (!this.plugin.getNMSProvider().isOver188) {
                var5.getEffects().addAll(Potion.fromItemStack(var1).getEffects());
            }
            var5.setItem(var1);
            if (!this.isModernVersion()
                    || this.plugin.getConfiguration().getBoolean("force-bot-pots")) {
                Vector var6 = var2.getLocation().getDirection();
                if (var6.getY() == 0.0) {
                    var6.setY(
                            -StrikePractice.random.nextInt(2)
                                    + 1
                                    + StrikePractice.random.nextDouble() / 10.0);
                }
                var5.setVelocity(var6);
            }
            FightStatistics var7 = this.fight.getStatistics(this.bot.getBukkitEntity());
            var7.setPotionsThrown(var7.getPotionsThrown() + 1);
            return var5;
        } else {
            Potion var3 = new Potion(PotionType.INSTANT_HEAL);
            var3.setSplash(true);
            var3.apply(var1);
            ThrownPotion var4 = (ThrownPotion) var2.launchProjectile(ThrownPotion.class);
            var4.setItem(var3.toItemStack(1));
            var4.setVelocity(
                    var4.getVelocity()
                            .setY(
                                    var4.getVelocity().getY()
                                            * (var4.getVelocity().getY() > 0.0 ? 0.6 : 1.4)));
            return var4;
        }
    }

    private void playUseItemAnimation(Player var1) {
        Class<PlayerAnimation> var2 = PlayerAnimation.class;
        try {
            var2.getField("START_USE_ITEM");
            var2.getMethod("play", Player.class).invoke(null, var1);
        } catch (Error | Exception var6) {
            try {
                var2.getMethod("START_USE_MAINHAND_ITEM").invoke(null);
                var2.getMethod("play", Player.class).invoke(null, var1);
            } catch (Error | Exception var5) {
                SPDebugger.debug("Could not find START_USE_ITEM or START_USE_MAINHAND_ITEM");
            }
        }
    }
}
