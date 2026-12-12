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

    public CombatTask(CitizensNPC citizensNPC, List<UUID> playerIds, Fight fight,
            CitizensNPC.Difficulty difficulty) {
        this(citizensNPC, playerIds, fight, difficulty, fight.getKit());
    }

    public CombatTask(final CitizensNPC bot, final List<UUID> players, Fight fight,
            CitizensNPC.Difficulty difficulty, BattleKit kit) {
        this.fight = fight;
        this.kit = kit;
        this.bot = bot;
        this.players = players;
        this.difficulty = difficulty;
        int interval = 2;
        this.plugin = StrikePractice.getInstance();
        if (!bot.isSpawned()) {
            bot.getNPC().spawn(bot.spawnLocation);
        }
        if (difficulty == CitizensNPC.Difficulty.HACKER) {
            interval = 1;
        }
        this.reach = difficulty.getReach();
        this.difficultyLevel = difficulty.ordinal();
        this.bot.getNPC().getNavigator().getDefaultParameters().range(128.0F);
        if (kit != null && kit.isStickSpawn()) {
            (new BukkitRunnable() {
                int count = CombatTask.this.plugin.getConfiguration().getInt("countdown-time") * 2 + 2;

                public void run() {
                    this.count--;
                    if (this.count == 0) {
                        this.cancel();
                    }
                    try {
                        bot.getNPC().teleport(bot.spawnLocation, TeleportCause.ENDER_PEARL);
                    } catch (Exception ignored) {
                    }
                }
            }).runTaskTimer(this.plugin, 10L, 10L);
        }
        int countdownTime = this.plugin.getConfiguration().getInt("countdown-time") * 20;
        if (this.plugin.getConfiguration().getBoolean("main-thread-bot")) {
            this.runTaskTimer(StrikePractice.getInstance(), countdownTime, interval);
        } else {
            this.runTaskTimerAsynchronously(StrikePractice.getInstance(), countdownTime, interval);
        }
        (new BukkitRunnable() {
            public void run() {
                if (players != null && !CombatTask.this.destroyed && !players.isEmpty()
                        && !bot.isDestroyed() && bot.isSpawned() && bot.getBukkitEntity() != null) {
                    if (!(CombatTask.this.target != null && !CombatTask.this.healing
                            && CombatTask.this.target.getWorld() == bot.getBukkitEntity().getWorld())) {
                        return;
                    }

                    if (CombatTask.this.targetDistanceSq <= CombatTask.this.reach * CombatTask.this.reach * 1.5
                            && StrikePractice.random.nextDouble() > 0.7) {
                        bot.getNPC().getNavigator().setTarget(CombatTask.this.target, true);
                    } else if (bot.getBukkitEntity().getFallDistance() < 0.1) {
                        bot.getNPC().getNavigator().setTarget(CombatTask.this.target.getLocation());
                    }
                } else {
                    this.cancel();
                }
            }
        }).runTaskTimer(this.plugin, countdownTime, interval);
    }

    public void run() {
        if (!this.destroyed && this.players != null && !this.players.isEmpty()
                && this.bot != null && !this.bot.isDestroyed()) {
            Player bukkitEntity = this.bot.getBukkitEntity();
            if (!(this.bot.isSpawned() && bukkitEntity != null)) {
                return;
            }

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
                this.bot.getNPC().getNavigator().getLocalParameters().stuckAction((npc, navigator) -> false);
            }
            if (!bukkitEntity.isDead() && bukkitEntity.getLocation().getBlockY() < 0) {
                Scheduler.runSync(() -> {
                    if (this.bot != null && this.bot.getBukkitEntity() != null) {
                        this.bot.getBukkitEntity().setHealth(0.0);
                    }
                });
                return;
            }
            if (this.target != null && this.plugin.getSpectatorHandler().isSpectator(this.target)) {
                this.target = null;
                return;
            }
            this.targetDistanceSq = this.target != null && this.target.getWorld() == bukkitEntity.getWorld()
                    ? this.target.getLocation().distanceSquared(bukkitEntity.getLocation()) : 22500.0;
            Location targetAsLocation = this.bot.getNPC().getNavigator().getTargetAsLocation();
            if (this.fight instanceof FFAFight && this.players.size() < 2
                    && StrikePractice.random.nextInt(120) == 0) {
                this.players = new ArrayList<>(((FFAFight) this.fight).getPlayers());
            }
            if (targetAsLocation == null || StrikePractice.random.nextInt(10) == 0) {
                for (UUID playerId : this.players) {
                    Player target = Bukkit.getPlayer(playerId);
                    if (target != null && !this.plugin.getSpectatorHandler().isSpectator(target)
                            && target.getWorld().getName().equals(bukkitEntity.getWorld().getName())) {
                        double targetDistanceSq = bukkitEntity.getLocation().distanceSquared(target.getLocation());
                        if (targetDistanceSq < this.targetDistanceSq) {
                            this.target = target;
                            this.targetDistanceSq = targetDistanceSq;
                        }
                    }
                }
            }
            if (this.target != null && !this.healing) {
                double health = bukkitEntity.getHealth();
                double targetHealth = this.target.getHealth();
                if (this.pearlsLeft > 0 && this.targetDistanceSq < 576.0
                        && this.targetDistanceSq > 30.25 && health > targetHealth
                        && targetHealth < 15.0 && System.currentTimeMillis() - this.lastPearlTime > 10000L
                        && StrikePractice.random.nextInt(targetHealth >= 1.0 ? (int) targetHealth : 1) == 0) {
                    this.lastPearlTime = System.currentTimeMillis();
                    this.pearlsLeft--;
                    Vector vector = this.target.getLocation().subtract(0.0, 2.0, 0.0)
                            .toVector().subtract(this.bot.getBukkitEntity().getLocation().toVector());
                    double yaw = Math.atan2(-vector.getX(), vector.getZ());
                    Scheduler.runSync(() -> {
                        CitizensNPC.assumePose(this.bot.getBukkitEntity(),
                                (float) Math.toDegrees((yaw + (Math.PI * 2)) % (Math.PI * 2)), 10.0F);
                        Projectile projectile = this.bot.getBukkitEntity().launchProjectile(EnderPearl.class);
                        projectile.setMetadata("BOT_PEARL", new FixedMetadataValue(this.plugin, true));
                    });
                }
                this.bot.getNPC().getNavigator().setPaused(false);
            }
            if (targetAsLocation != null && !bukkitEntity.isSprinting()) {
                bukkitEntity.setSprinting(true);
            }
            double attackReach = this.reach + this.difficultyLevel + StrikePractice.random.nextDouble() * 3.0;
            if (this.targetDistanceSq < attackReach * attackReach
                    && !this.bot.getNPC().getNavigator().isPaused() && !this.healing) {
                this.bot.swingMainArm();
            }
            if (!bukkitEntity.isDead()) {
                this.tryHeal();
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

    public void giveKit(final BattleKit kit) {
        kit.getInventory().stream().filter(item -> item != null && item.getType() == Material.ENDER_PEARL)
                .forEach(candidateItem -> this.pearlsLeft = this.pearlsLeft + candidateItem.getAmount());
        if (!this.plugin.getConfiguration().getBoolean("enable-bot-pearling")) {
            this.pearlsLeft = 0;
        }
        (new BukkitRunnable() {
            public void run() {
                if (!(CombatTask.this.bot != null && CombatTask.this.bot.getBukkitEntity() != null)) {
                    return;
                }

                if (!CombatTask.this.plugin.getConfiguration().isBoolean("no-strike-velocity")) {
                    CombatTask.this.bot.getNPC().addTrait(new Trait("strike_velocity") {
                        int counter = 0;

                        public boolean isRunImplemented() {
                            return true;
                        }

                        public void run() {
                            if (!(this.counter++ % 3 == 0 && this.npc.getEntity() != null && !this.npc
                                    .getNavigator().isNavigating() && !this.npc.getEntity().isOnGround()
                                    && !CombatTask.this.isInLiquid(this.npc.getEntity()))) {
                                return;
                            }

                            CombatTask.this.plugin.getNMSProvider().getAccess().moveEntity(this.npc.getEntity(),
                                    0.0F, 0.0F);
                        }
                    });
                }
                (new BukkitRunnable() {
                    public void run() {
                        if ((CombatTask.this.hasGoldenApple() || CombatTask.this.hasEnchantedGapple())
                                && !CombatTask.this.healing) {
                            CombatTask.this.eatGoldenApple();
                        }
                    }
                }).runTaskLater(CombatTask.this.plugin, 20L);
                this.cancel();
                CombatTask.this.bot.getBukkitEntity().addPotionEffects(kit.getPotions());
                CombatTask.this.bot.getBukkitEntity().getInventory().setContents(kit.getInv());
                CombatTask.this.bot.getBukkitEntity().getInventory().setHelmet(kit.getHelmet());
                CombatTask.this.bot.getBukkitEntity().getInventory().setChestplate(kit.getChestplate());
                CombatTask.this.bot.getBukkitEntity().getInventory().setLeggings(kit.getLeggings());
                CombatTask.this.bot.getBukkitEntity().getInventory().setBoots(kit.getBoots());
                if (kit.isCombo()) {
                    CombatTask.this.bot.getBukkitEntity()
                            .setMaximumNoDamageTicks(BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS);
                }
                AbstractFight.setCurrentFight(CombatTask.this.bot.getBukkitEntity(), CombatTask.this.fight);
                CombatTask.this.kitGiven = true;
            }
        }).runTaskLater(StrikePractice.getInstance(), 30L);
    }

    private boolean isInLiquid(Entity entity) {
        if (!(entity != null && entity.getLocation().getBlock() != null)) {
            return false;
        }

        Material type = entity.getLocation().getBlock().getType();
        return type == Material.WATER || type == Material.STATIONARY_WATER
                || type == Material.LAVA || type == Material.STATIONARY_LAVA;
    }

    public void tryHeal() {
        if (!(!this.healing && this.bot != null)) {
            return;
        }

        Player bukkitEntity = this.bot.getBukkitEntity();
        double health = bukkitEntity.getHealth();
        if (!(health <= 10.0 && (this.target == null || bukkitEntity.getHealth() < this.target.getHealth()))) {
            return;
        }

        Scheduler.runSync(() -> {
            if (this.bot != null && this.bot.getBukkitEntity() != null) {
                if ((!this.throwHealPotion() || !(health >= StrikePractice.random.nextInt(8))) && !this.eatSoup()) {
                    if (!this.hasEnchantedGapple() || !this.eatGoldenApple()) {
                        this.eatSoup();
                    }
                }
            }
        });
    }

    private boolean hasEnchantedGapple() {
        if (!(this.bot != null && this.bot.getBukkitEntity() != null)) {
            return false;
        }

        for (ItemStack item : this.bot.getBukkitEntity().getInventory().getContents()) {
            if (item != null && item.getType() == Material.GOLDEN_APPLE && item.getDurability() > 0) {
                return true;
            }
        }
        return false;
    }

    private boolean hasGoldenApple() {
        if (!(this.bot != null && this.bot.getBukkitEntity() != null)) {
            return false;
        }

        for (ItemStack item : this.bot.getBukkitEntity().getInventory().getContents()) {
            if (item != null && item.getType() == Material.GOLDEN_APPLE) {
                return true;
            }
        }
        return false;
    }

    private boolean eatGoldenApple() {
        ItemStack item = null;
        for (ItemStack currentItem : this.bot.getBukkitEntity().getInventory().getContents()) {
            if (currentItem != null && currentItem.getType() == Material.GOLDEN_APPLE) {
                item = currentItem.clone();
            }
        }
        if (item == null) {
            return false;
        }

        final boolean enchanted = item.getDurability() > 0;
        this.healing = true;
        final ItemStack otherItem = item;
        (new BukkitRunnable() {
            public void run() {
                int slot = -1;
                final Player bukkitEntity = CombatTask.this.bot.getBukkitEntity();
                if (bukkitEntity == null) {
                    return;
                }

                for (int index = 0; index < 9; index++) {
                    if (bukkitEntity.getInventory().getItem(index) != null
                            && bukkitEntity.getInventory().getItem(index).getType() == otherItem.getType()) {
                        slot = index;
                        break;
                    }
                }
                if (slot == -1) {
                    if (!(CombatTask.this.bot != null && CombatTask.this.bot.getNPC() != null
                            && CombatTask.this.bot.isSpawned()
                            && CombatTask.this.bot.getNPC().getNavigator() != null)) {
                        return;
                    }

                    CombatTask.this.bot.getNPC().getNavigator().setPaused(false);
                    bukkitEntity.getInventory().setHeldItemSlot(0);
                    CombatTask.this.healing = false;
                } else {
                    bukkitEntity.getInventory().setHeldItemSlot(slot);
                    CombatTask.this.playUseItemAnimation(bukkitEntity);
                    try {
                        PlayerAnimation.class.getField("EAT_FOOD");
                        PlayerAnimation.EAT_FOOD.play(bukkitEntity);
                    } catch (Error | Exception ignored) {
                        SPDebugger.debug("Could not find EAT_FOOD");
                    }
                    (new BukkitRunnable() {
                        private void scheduleRegeneration() {
                            (new BukkitRunnable() {
                                int counter = enchanted ? 60 : 4;
                                final double healAmount = enchanted ? 8.0 : 2.0;

                                public void run() {
                                    if (CombatTask.this.bot == null || bukkitEntity == null) {
                                        this.cancel();
                                        return;
                                    }
                                    this.counter--;
                                    if (this.counter < 0) {
                                        this.cancel();
                                        bukkitEntity.removePotionEffect(PotionEffectType.REGENERATION);
                                        return;
                                    }
                                    if (CombatTask.this.bot != null && bukkitEntity != null) {
                                        heal();
                                    }
                                }

                                private void heal() {
                                    double health = bukkitEntity.getHealth();
                                    double maxHealth = bukkitEntity.getMaxHealth();
                                    if (!(health < maxHealth)) {
                                        return;
                                    }
                                    double missingHealth = maxHealth - health;
                                    double amount = Math.min(missingHealth, this.healAmount);
                                    double newHealth = health + amount;
                                    if (newHealth > maxHealth) {
                                        newHealth = maxHealth;
                                    }
                                    bukkitEntity.setHealth(newHealth);
                                }
                            }).runTaskTimer(CombatTask.this.plugin, 4L, 10L);
                        }

                        public void run() {
                            if (!(CombatTask.this.bot != null && bukkitEntity != null)) {
                                return;
                            }

                            CombatTask.this.bot.getNPC().getNavigator().setPaused(true);
                            if (!enchanted) {
                                bukkitEntity.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION,
                                        40, 1));
                                bukkitEntity.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION,
                                        2400, 1));
                            } else {
                                bukkitEntity.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION,
                                        600, 4));
                                bukkitEntity.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION,
                                        2400, 1));
                                bukkitEntity.addPotionEffect(new PotionEffect(PotionEffectType.DAMAGE_RESISTANCE,
                                        6000, 0));
                                bukkitEntity.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE,
                                        6000, 0));
                            }
                            ItemStackUtil.removeItems(bukkitEntity.getInventory(), otherItem, 1);
                            scheduleRegeneration();
                            (new BukkitRunnable() {
                                public void run() {
                                    if (!(CombatTask.this.bot != null && CombatTask.this.bot.getNPC() != null
                                        && CombatTask.this.bot.isSpawned() && CombatTask.this.bot.getNPC()
                                        .getNavigator() != null)) {
                                        return;
                                    }

                                    CombatTask.this.bot.getNPC().getNavigator().setPaused(false);
                                    bukkitEntity.getInventory().setHeldItemSlot(0);
                                    CombatTask.this.healing = false;
                                }
                            }).runTaskLater(StrikePractice.getInstance(), 4L);
                        }
                    }).runTaskLater(StrikePractice.getInstance(), 35L);
                }
            }
        }).runTaskLater(StrikePractice.getInstance(), StrikePractice.random.nextInt(2) + 1);
        return true;
    }

    private boolean eatSoup() {
        ItemStack item = null;
        for (ItemStack currentItem : this.bot.getBukkitEntity().getInventory().getContents()) {
            if (currentItem != null && currentItem.getType() == Material.MUSHROOM_SOUP) {
                item = currentItem.clone();
            }
        }
        if (item == null) {
            return false;
        }
        this.healing = true;
        this.bot.getNPC().getNavigator().setPaused(true);
        final ItemStack otherItem = item;
        ItemStack currentItem = null;
        for (int index = 0; index < 9; index++) {
            if (this.bot.getBukkitEntity().getInventory().getItem(index) != null
                    && this.bot.getBukkitEntity().getInventory().getItem(index).equals(item)) {
                currentItem = this.bot.getBukkitEntity().getInventory().getItem(index);
                this.bot.getBukkitEntity().getInventory().setHeldItemSlot(index);
                break;
            }
        }
        if (currentItem == null) {
            this.bot.getBukkitEntity().getInventory().setHeldItemSlot(1);
            ItemStackUtil.removeItems(this.bot.getBukkitEntity().getInventory(), otherItem, 1);
            for (int i = 9; i < 36; i++) {
                if (!ItemStackUtil.isValid(this.bot.getBukkitEntity().getItemInHand())) {
                    this.bot.getBukkitEntity().getInventory()
                            .setItem(i, this.bot.getBukkitEntity().getItemInHand());
                    break;
                }
            }
            this.bot.getBukkitEntity().setItemInHand(item);
        }
        this.bot.getBukkitEntity().setItemInHand(otherItem);
        (new BukkitRunnable() {
            public void run() {
                if (!(CombatTask.this.bot != null && CombatTask.this.bot.getBukkitEntity() != null
                        && !CombatTask.this.bot.getBukkitEntity().isDead())) {
                    return;
                }

                final Player bukkitEntity = CombatTask.this.bot.getBukkitEntity();
                ItemStackUtil.removeItems(bukkitEntity.getInventory(), otherItem, otherItem.getAmount());
                if (bukkitEntity.isDead()) {
                    return;
                }

                bukkitEntity.setHealth(bukkitEntity.getHealth() < 13.0 ? bukkitEntity.getHealth() + 7.0 : 20.0);
                CombatTask.this.playUseItemAnimation(bukkitEntity);
                ItemStack heldItem = bukkitEntity.getItemInHand();
                if (heldItem != null && (heldItem.getType() == Material.MUSHROOM_SOUP
                        || !ItemStackUtil.isValid(heldItem))) {
                    bukkitEntity.setItemInHand(new ItemStack(Material.BOWL));
                }
                (new BukkitRunnable() {
                    public void run() {
                        if (!(CombatTask.this.bot != null && CombatTask.this.bot.getNPC() != null
                                && CombatTask.this.bot.isSpawned()
                                && CombatTask.this.bot.getNPC().getNavigator() != null)) {
                            return;
                        }

                        CombatTask.this.bot.getNPC().getNavigator().setPaused(false);
                        ItemStack heldItem = bukkitEntity.getItemInHand();
                        if (heldItem == null) {
                            return;
                        }

                        Item item = bukkitEntity.getWorld().dropItem(bukkitEntity.getEyeLocation(), heldItem);
                        if (heldItem.getType() == Material.MUSHROOM_SOUP || heldItem.getType() == Material.BOWL) {
                            bukkitEntity.setItemInHand(new ItemStack(Material.AIR));
                        }
                        bukkitEntity.getInventory().setHeldItemSlot(0);
                        CombatTask.this.healing = false;
                        Bukkit.getScheduler().scheduleSyncDelayedTask(StrikePractice.getInstance(), () -> {
                            if (item != null) {
                                item.remove();
                            }
                        },
                        30L);
                    }
                }).runTaskLater(StrikePractice.getInstance(), StrikePractice.random.nextInt(1) + 1);
            }
        }).runTaskLater(StrikePractice.getInstance(), StrikePractice.random.nextInt(1) + 1);
        return true;
    }

    private boolean throwHealPotion() {
        if (this.bot.getBukkitEntity() == null) {
            return true;
        }
        if (!this.bot.getBukkitEntity().isOnGround() && this.bot.getBukkitEntity().getLocation().getY()
                - this.bot.getBukkitEntity().getLocation().getBlockY() > 0.35
                && StrikePractice.random.nextInt(2) == 0) {
            return true;
        }
        final ItemStack healPotion = this.findHealPotion();
        if (healPotion == null) {
            return false;
        }
        this.healing = true;
        final int[] indices = new int[] {0};
        this.bot.getBukkitEntity().getInventory().setHeldItemSlot(2);
        if (!ItemStackUtil.isValid(this.bot.getBukkitEntity().getItemInHand())) {
            indices[0]++;
            this.bot.getBukkitEntity().getInventory().setItemInHand(healPotion);
        }
        Location location = this.bot.getBukkitEntity().getLocation().add(this.bot.getBukkitEntity()
                .getLocation().getDirection().normalize().multiply(-5)).subtract(0.0, 2.0, 0.0);
        this.bot.getNPC().getNavigator().setTarget(location);
        (new BukkitRunnable() {
            final int retreatTicks = StrikePractice.random.nextInt(3) + 3;

            int counter = this.retreatTicks;

            public void run() {
                if (CombatTask.this.bot != null && CombatTask.this.bot.getNPC() != null
                        && CombatTask.this.bot.isSpawned() && CombatTask.this.bot.getNPC().getNavigator() != null) {
                    this.counter--;
                    if (this.counter != 0) {
                        return;
                    }

                    this.cancel();
                    CombatTask.this.bot.swingMainArm();
                    final ThrownPotion thrownPotion = CombatTask.this.throwPotion(healPotion);
                    indices[0]++;
                    CombatTask.this.bot.getNPC().getNavigator().setTarget(thrownPotion.getLocation());
                    (new BukkitRunnable() {
                        public void run() {
                            if (CombatTask.this.bot != null && CombatTask.this.healing
                                    && thrownPotion != null && CombatTask.this.bot.getNPC() != null
                                    && CombatTask.this.bot.getNPC().isSpawned() && !CombatTask.this
                                    .bot.getBukkitEntity().isDead() && !thrownPotion.isDead()) {
                                CombatTask.this.bot.getNPC().getNavigator().setTarget(thrownPotion.getLocation());
                            } else {
                                this.cancel();
                            }
                        }
                    }).runTaskTimer(CombatTask.this.plugin, 0L, 1L);
                    Player bukkitEntity = CombatTask.this.bot.getBukkitEntity();
                    PlayerInventory inventory = CombatTask.this.bot.getBukkitEntity().getInventory();
                    for (int index = 0; index < inventory.getContents().length; index++) {
                        ItemStack item = inventory.getItem(index);
                        if (item != null && (item.getDurability() == 16421 || item.getDurability() == 16453
                                || item.getType().getId() == 438 && CombatTask.this.plugin.getNMSProvider()
                                .isOver188)) {
                            if (indices[0] > 0) {
                                indices[0]--;
                                inventory.setItem(index, new ItemStack(Material.AIR));
                            } else if (bukkitEntity.getHealth() <= 6.0 && CombatTask.this.isModernVersion()) {
                                inventory.setItem(index, new ItemStack(Material.AIR));
                                CombatTask.this.throwPotion(healPotion);
                                break;
                            }
                        }
                    }
                    (new BukkitRunnable() {
                        public void run() {
                            if (!(CombatTask.this.bot != null && CombatTask.this.bot.getNPC() != null
                                    && CombatTask.this.bot.isSpawned()
                                    && CombatTask.this.bot.getNPC().getNavigator() != null)) {
                                return;
                            }

                            CombatTask.this.bot.getBukkitEntity().getInventory().setHeldItemSlot(0);
                            CombatTask.this.healing = false;
                            CombatTask.this.run();
                        }
                    }).runTaskLater(StrikePractice.getInstance(), 2L);
                } else {
                    this.cancel();
                }
            }
        }).runTaskTimer(StrikePractice.getInstance(), 1L, 1L);
        return true;
    }

    private boolean isModernVersion() {
        return VersionUtil.IS_13_PLUS;
    }

    private ItemStack findHealPotion() {
        for (ItemStack item : this.bot.getBukkitEntity().getInventory().getContents()) {
            if (item != null && (item.getDurability() == 16421 || item.getDurability() == 16453
                    || item.getType().getId() == 438 && this.plugin.getNMSProvider().isOver188)) {
                return item.clone();
            }
        }
        return null;
    }

    private ThrownPotion throwPotion(ItemStack item) {
        Player bukkitEntity = this.bot.getBukkitEntity();
        if (this.plugin.getConfiguration().getBoolean("bot-fast-potions")) {
            ThrownPotion thrownPotion = (ThrownPotion) bukkitEntity.getWorld()
                    .spawnEntity(bukkitEntity.getEyeLocation(), EntityType.SPLASH_POTION);
            SoundManager.playSoundAt(bukkitEntity.getLocation(), "SHOOT_ARROW", 0.4F, 0.1F);
            if (!this.plugin.getNMSProvider().isOver188) {
                thrownPotion.getEffects().addAll(Potion.fromItemStack(item).getEffects());
            }
            thrownPotion.setItem(item);
            if (!this.isModernVersion() || this.plugin.getConfiguration().getBoolean("force-bot-pots")) {
                Vector direction = bukkitEntity.getLocation().getDirection();
                if (direction.getY() == 0.0) {
                    direction.setY(-StrikePractice.random.nextInt(2)
                            + 1 + StrikePractice.random.nextDouble() / 10.0);
                }
                thrownPotion.setVelocity(direction);
            }
            FightStatistics fightStatistics = this.fight.getStatistics(this.bot.getBukkitEntity());
            fightStatistics.setPotionsThrown(fightStatistics.getPotionsThrown() + 1);
            return thrownPotion;
        }
        Potion potion = new Potion(PotionType.INSTANT_HEAL);
        potion.setSplash(true);
        potion.apply(item);
        ThrownPotion thrownPotion = bukkitEntity.launchProjectile(ThrownPotion.class);
        thrownPotion.setItem(potion.toItemStack(1));
        thrownPotion.setVelocity(thrownPotion.getVelocity().setY(thrownPotion.getVelocity().getY()
                * (thrownPotion.getVelocity().getY() > 0.0 ? 0.6 : 1.4)));
        return thrownPotion;
    }

    private void playUseItemAnimation(Player player) {
        Class<PlayerAnimation> type = PlayerAnimation.class;
        try {
            type.getField("START_USE_ITEM");
            type.getMethod("play", Player.class).invoke(null, player);
        } catch (Error | Exception ignored) {
            try {
                type.getMethod("START_USE_MAINHAND_ITEM").invoke(null);
                type.getMethod("play", Player.class).invoke(null, player);
            } catch (Error | Exception throwable) {
                SPDebugger.debug("Could not find START_USE_ITEM or START_USE_MAINHAND_ITEM");
            }
        }
    }
}
