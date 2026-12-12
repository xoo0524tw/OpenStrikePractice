package ga.strikepractice.bot.ai.modern.behaviors;

import ga.strikepractice.bot.ai.modern.ModernTrait;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.NPCUtil;
import ga.strikepractice.utils.PotionEffectUtil;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SoundManager;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.Equipment.EquipmentSlot;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Collection;

public class ModernHealBehavior implements Behavior {
    private static final long HEAL_COOLDOWN_MS = 2300L;
    private static final int EAT_TICKS = 34;
    private static final int ANIMATION_INTERVAL_TICKS = 7;
    private final NPC npc;
    private final ModernTrait trait;
    private long nextHealTime;
    private ItemStack healItem;
    private boolean healing;
    private boolean done;
    private boolean backedOff;
    private boolean threwPotion;

    public ModernHealBehavior(ModernTrait trait) {
        this.trait = trait;
        this.npc = trait.getNPC();
    }

    public void reset() {
        if (this.backedOff) {
            this.trait.resetAI();
            this.backedOff = false;
        }
        if (this.threwPotion) {
            this.trait.getInventoryArrangeBehavior().scheduleRearrange();
        }
    }

    public BehaviorStatus run() {
        Player target = this.trait.getTarget();
        Player botPlayer = this.trait.getBotPlayer();
        if (botPlayer == null || target == null) {
            return BehaviorStatus.FAILURE;
        }
        if (this.healing) {
            return BehaviorStatus.RUNNING;
        }
        if (this.done) {
            this.done = false;
            return BehaviorStatus.SUCCESS;
        }
        if (this.healItem == null) {
            return BehaviorStatus.FAILURE;
        }
        this.healing = true;
        double y = botPlayer.getVelocity().getY();
        boolean moving = y < -0.1 || y > 0.1;
        boolean withinEightBlocks = botPlayer.getLocation().distance(target.getLocation()) < 8.0;
        Runnable runnable = () -> {
            if (NPCUtil.supportsModernCombat() && ItemStackUtil.getItemTypeName(this.healItem)
                    .equals("SPLASH_POTION")) {
                if (NPCUtil.consumeItem(this.npc, this.healItem)) {
                    this.threwPotion = true;
                    ((ThrownPotion) botPlayer.launchProjectile(ThrownPotion.class, botPlayer.getVelocity()))
                            .setItem(this.healItem);
                }
            } else if (this.healItem.getType() == Material.GOLDEN_APPLE) {
                boolean holdingHealItem = this.healItem.equals(((Equipment) this.npc.getOrAddTrait(Equipment.class))
                        .get(EquipmentSlot.OFF_HAND));
                ItemStack item = ((Equipment) this.npc.getOrAddTrait(Equipment.class)).get(EquipmentSlot.HAND);
                if (!holdingHealItem) {
                    ((Equipment) this.npc.getOrAddTrait(Equipment.class)).set(EquipmentSlot.HAND, this.healItem);
                }
                for (int index = 0; index < 34; index += 7) {
                    Scheduler.runLater(() -> {
                        if (holdingHealItem) {
                            PlayerAnimation.START_USE_OFFHAND_ITEM.play(botPlayer);
                        } else {
                            PlayerAnimation.START_USE_MAINHAND_ITEM.play(botPlayer);
                        }
                        SoundManager.playSoundAt(botPlayer.getLocation(), "ENTITY_GENERIC_EAT", 1.0F, 1.0F);
                    },
                    index);
                }
                Scheduler.runLater(() -> {
                    if (!holdingHealItem) {
                        ((Equipment) this.npc.getOrAddTrait(Equipment.class)).set(EquipmentSlot.HAND, item);
                    }
                    if (NPCUtil.consumeItem(this.npc, this.healItem)) {
                        botPlayer.setHealth(Math.min(botPlayer.getMaxHealth(), botPlayer.getHealth() + 4.0));
                    }
                },
                34L);
            }
        };
        boolean potion = this.healItem.getType() == Material.GOLDEN_APPLE;
        boolean canHeal = withinEightBlocks && (potion || !moving || !this.trait.getBotSettings().getFastPot());
        if (canHeal) {
            NPCUtil.backOff(this.npc);
            this.backedOff = true;
        } else {
            this.npc.faceLocation(botPlayer.getLocation()
                    .add(botPlayer.getLocation().getDirection().normalize().multiply(-5)));
        }
        Scheduler.runLater(() -> {
            runnable.run();
            Scheduler.runTaskLaterAsynchronously(() -> {
                this.done = true;
                this.healing = false;
                this.healItem = null;
                this.nextHealTime = System.currentTimeMillis() + 2300L;
            },
            35L);
        },
        canHeal ? 10L : 2L);
        return BehaviorStatus.RUNNING;
    }

    public boolean shouldHeal() {
        if (!(this.npc != null && this.npc.isSpawned())) {
            return false;
        }

        Player entity = (Player) this.npc.getEntity();
        if (entity.getHealth() > entity.getMaxHealth() / 2.0) {
            return false;
        }
        Player target = this.trait.getTarget();
        return target != null && this.trait.isBotComboing() ? target.getHealth() > entity.getHealth()
                : System.currentTimeMillis() >= this.nextHealTime;
    }

    public ItemStack findHealItem() {
        if (!(this.npc != null && this.npc.isSpawned())) {
            return null;
        }

        Player entity = (Player) this.npc.getEntity();
        PlayerInventory inventory = entity.getInventory();
        ItemStack item = null;
        if (NPCUtil.supportsModernCombat()) {
            for (int index = 0; index < 9; index++) {
                ItemStack otherItem = inventory.getItem(index);
                if (otherItem != null) {
                    if (ItemStackUtil.getItemTypeName(otherItem).equals("SPLASH_POTION")) {
                        Collection effects = PotionEffectUtil.getPotionEffects(otherItem);
                        if (effects != null) {
                            for (PotionEffect potionEffect : (Iterable<PotionEffect>) (effects)) {
                                if (potionEffect.getType() == PotionEffectType.HEAL) {
                                    return otherItem;
                                }
                            }
                        }
                    }
                    if (item == null && otherItem.getType() == Material.GOLDEN_APPLE) {
                        item = otherItem;
                    }
                }
            }
            ItemStack otherItem = inventory.getItem(40);
            if (otherItem != null) {
                if (ItemStackUtil.getItemTypeName(otherItem).equals("SPLASH_POTION")) {
                    Collection potionEffects = PotionEffectUtil.getPotionEffects(otherItem);
                    if (potionEffects != null) {
                        for (PotionEffect potionEffect : (Iterable<PotionEffect>) (potionEffects)) {
                            if (potionEffect.getType() == PotionEffectType.HEAL) {
                                return otherItem;
                            }
                        }
                    }
                }
                if (item == null && otherItem.getType() == Material.GOLDEN_APPLE) {
                    item = otherItem;
                }
            }
        } else {
            for (int index = 0; index < 9; index++) {
                ItemStack otherItem = inventory.getItem(index);
                if (otherItem != null && otherItem.getType() == Material.GOLDEN_APPLE) {
                    return otherItem;
                }
            }
            ItemStack otherItem = inventory.getItem(40);
            if (otherItem != null && otherItem.getType() == Material.GOLDEN_APPLE) {
                return otherItem;
            }
        }
        return item;
    }

    public boolean shouldExecute() {
        return this.trait.getShieldBlockBehavior().isBlocking()
                && this.trait.getShieldBlockBehavior().getBlockReason() != ShieldBlockBehavior.BlockState.LOW_HEALTH
                ? false : this.shouldHeal() && !this.healing && (this.healItem = this.findHealItem()) != null;
    }
}
