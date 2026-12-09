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

    public ModernHealBehavior(ModernTrait var1) {
        this.trait = var1;
        this.npc = var1.getNPC();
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
        Player var1 = this.trait.getTarget();
        Player var2 = this.trait.getBotPlayer();
        if (var2 == null || var1 == null) {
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
        double var3 = var2.getVelocity().getY();
        boolean var5 = var3 < -0.1 || var3 > 0.1;
        boolean var6 = var2.getLocation().distance(var1.getLocation()) < 8.0;
        Runnable var7 =
                () -> {
                    if (NPCUtil.supportsModernCombat()
                            && ItemStackUtil.getItemTypeName(this.healItem)
                                    .equals("SPLASH_POTION")) {
                        if (NPCUtil.consumeItem(this.npc, this.healItem)) {
                            this.threwPotion = true;
                            ((ThrownPotion)
                                            var2.launchProjectile(
                                                    ThrownPotion.class, var2.getVelocity()))
                                    .setItem(this.healItem);
                        }
                    } else if (this.healItem.getType() == Material.GOLDEN_APPLE) {
                        boolean var2x =
                                this.healItem.equals(
                                        ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                                .get(EquipmentSlot.OFF_HAND));
                        ItemStack var3x =
                                ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                        .get(EquipmentSlot.HAND);
                        if (!var2x) {
                            ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                    .set(EquipmentSlot.HAND, this.healItem);
                        }
                        for (int var4 = 0; var4 < 34; var4 += 7) {
                            Scheduler.runLater(
                                    () -> {
                                        if (var2x) {
                                            PlayerAnimation.START_USE_OFFHAND_ITEM.play(var2);
                                        } else {
                                            PlayerAnimation.START_USE_MAINHAND_ITEM.play(var2);
                                        }
                                        SoundManager.playSoundAt(
                                                var2.getLocation(),
                                                "ENTITY_GENERIC_EAT",
                                                1.0F,
                                                1.0F);
                                    },
                                    var4);
                        }
                        Scheduler.runLater(
                                () -> {
                                    if (!var2x) {
                                        ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                                .set(EquipmentSlot.HAND, var3x);
                                    }
                                    if (NPCUtil.consumeItem(this.npc, this.healItem)) {
                                        var2.setHealth(
                                                Math.min(
                                                        var2.getMaxHealth(),
                                                        var2.getHealth() + 4.0));
                                    }
                                },
                                34L);
                    }
                };
        boolean var8 = this.healItem.getType() == Material.GOLDEN_APPLE;
        boolean var9 = var6 && (var8 || !var5 || !this.trait.getBotSettings().getFastPot());
        if (var9) {
            NPCUtil.backOff(this.npc);
            this.backedOff = true;
        } else {
            this.npc.faceLocation(
                    var2.getLocation()
                            .add(var2.getLocation().getDirection().normalize().multiply(-5)));
        }
        Scheduler.runLater(
                () -> {
                    var7.run();
                    Scheduler.runTaskLaterAsynchronously(
                            () -> {
                                this.done = true;
                                this.healing = false;
                                this.healItem = null;
                                this.nextHealTime = System.currentTimeMillis() + 2300L;
                            },
                            35L);
                },
                var9 ? 10L : 2L);
        return BehaviorStatus.RUNNING;
    }

    public boolean shouldHeal() {
        if (this.npc != null && this.npc.isSpawned()) {
            Player var1 = (Player) this.npc.getEntity();
            if (var1.getHealth() > var1.getMaxHealth() / 2.0) {
                return false;
            }
            Player var2 = this.trait.getTarget();
            return var2 != null && this.trait.isBotComboing()
                    ? var2.getHealth() > var1.getHealth()
                    : System.currentTimeMillis() >= this.nextHealTime;
        } else {
            return false;
        }
    }

    public ItemStack findHealItem() {
        if (this.npc != null && this.npc.isSpawned()) {
            Player var1 = (Player) this.npc.getEntity();
            PlayerInventory var2 = var1.getInventory();
            ItemStack var3 = null;
            if (NPCUtil.supportsModernCombat()) {
                for (int var4 = 0; var4 < 9; var4++) {
                    ItemStack var5 = var2.getItem(var4);
                    if (var5 != null) {
                        if (ItemStackUtil.getItemTypeName(var5).equals("SPLASH_POTION")) {
                            Collection var6 = PotionEffectUtil.getPotionEffects(var5);
                            if (var6 != null) {
                                for (PotionEffect var8 : (Iterable<PotionEffect>) (var6)) {
                                    if (var8.getType() == PotionEffectType.HEAL) {
                                        return var5;
                                    }
                                }
                            }
                        }
                        if (var3 == null && var5.getType() == Material.GOLDEN_APPLE) {
                            var3 = var5;
                        }
                    }
                }
                ItemStack var9 = var2.getItem(40);
                if (var9 != null) {
                    if (ItemStackUtil.getItemTypeName(var9).equals("SPLASH_POTION")) {
                        Collection var12 = PotionEffectUtil.getPotionEffects(var9);
                        if (var12 != null) {
                            for (PotionEffect var15 : (Iterable<PotionEffect>) (var12)) {
                                if (var15.getType() == PotionEffectType.HEAL) {
                                    return var9;
                                }
                            }
                        }
                    }
                    if (var3 == null && var9.getType() == Material.GOLDEN_APPLE) {
                        var3 = var9;
                    }
                }
            } else {
                for (int var10 = 0; var10 < 9; var10++) {
                    ItemStack var13 = var2.getItem(var10);
                    if (var13 != null && var13.getType() == Material.GOLDEN_APPLE) {
                        return var13;
                    }
                }
                ItemStack var11 = var2.getItem(40);
                if (var11 != null && var11.getType() == Material.GOLDEN_APPLE) {
                    return var11;
                }
            }
            return var3;
        } else {
            return null;
        }
    }

    public boolean shouldExecute() {
        return this.trait.getShieldBlockBehavior().isBlocking()
                        && this.trait.getShieldBlockBehavior().getBlockReason()
                                != ShieldBlockBehavior.BlockState.LOW_HEALTH
                ? false
                : this.shouldHeal()
                        && !this.healing
                        && (this.healItem = this.findHealItem()) != null;
    }
}
