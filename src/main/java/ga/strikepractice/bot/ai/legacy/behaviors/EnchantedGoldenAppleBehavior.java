package ga.strikepractice.bot.ai.legacy.behaviors;

import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.utils.NPCUtil;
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
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class EnchantedGoldenAppleBehavior implements Behavior {
    private static final int EAT_ANIM_INTERVAL = 9;
    private final NPC npc;
    private final AITrait aiTrait;
    private ItemStack gappleItem;
    private ItemStack savedHandItem;
    private boolean eating;
    private boolean done;
    private int animCooldown;
    private int animCount;

    public EnchantedGoldenAppleBehavior(AITrait var1) {
        this.aiTrait = var1;
        this.npc = var1.getNPC();
    }

    public void reset() {
        this.aiTrait.resetAI();
        this.gappleItem = null;
        this.savedHandItem = null;
        this.eating = this.done = false;
    }

    public BehaviorStatus run() {
        Player var1 = this.aiTrait.getTarget();
        Player var2 = this.aiTrait.getBotPlayer();
        if (var2 == null || var1 == null) {
            return BehaviorStatus.FAILURE;
        }
        if (this.done) {
            return BehaviorStatus.SUCCESS;
        }
        if (this.eating) {
            if (this.animCount < 6 && --this.animCooldown <= 0) {
                PlayerAnimation.EAT_FOOD.play(var2);
                SoundManager.playSoundAt(var2.getLocation(), "ENTITY_GENERIC_EAT", 1.0F, 1.0F);
                this.animCooldown = 9;
                this.animCount++;
            }
            return BehaviorStatus.RUNNING;
        } else {
            if (this.gappleItem == null) {
                return BehaviorStatus.FAILURE;
            }
            this.eating = true;
            boolean var3 = var2.getLocation().distance(var1.getLocation()) < 8.0;
            if (var3) {
                NPCUtil.backOff(this.npc);
            } else {
                this.npc.getNavigator().setPaused(true);
            }
            Runnable var4 =
                    () -> {
                        this.savedHandItem =
                                ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                        .get(EquipmentSlot.HAND);
                        ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                .set(EquipmentSlot.HAND, this.gappleItem);
                        this.animCount = 0;
                        this.animCooldown = 9;
                        Scheduler.runLater(
                                () -> {
                                    this.done = true;
                                    this.eating = false;
                                    ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                            .set(EquipmentSlot.HAND, this.savedHandItem);
                                    NPCUtil.consumeItem(this.npc, this.gappleItem);
                                    var2.addPotionEffect(
                                            new PotionEffect(PotionEffectType.ABSORPTION, 2400, 3));
                                    var2.addPotionEffect(
                                            new PotionEffect(
                                                    PotionEffectType.REGENERATION, 600, 1));
                                    var2.addPotionEffect(
                                            new PotionEffect(
                                                    PotionEffectType.DAMAGE_RESISTANCE, 6000, 0));
                                    var2.addPotionEffect(
                                            new PotionEffect(
                                                    PotionEffectType.FIRE_RESISTANCE, 6000, 0));
                                },
                                32L);
                    };
            if (var3) {
                Scheduler.runLater(var4, 10L);
            } else {
                var4.run();
            }
            return BehaviorStatus.RUNNING;
        }
    }

    public ItemStack findEnchantedGapple() {
        if (this.npc != null && this.npc.isSpawned()) {
            Player var1 = (Player) this.npc.getEntity();
            PlayerInventory var2 = var1.getInventory();
            for (ItemStack var6 : var2.getContents()) {
                if (var6 != null
                        && var6.getType() == Material.GOLDEN_APPLE
                        && var6.getDurability() == 1) {
                    return var6;
                }
            }
            return null;
        } else {
            return null;
        }
    }

    public boolean shouldExecute() {
        this.gappleItem = this.findEnchantedGapple();
        if (this.gappleItem == null) {
            return false;
        }
        Player var1 = this.aiTrait.getBotPlayer();
        return var1 == null
                ? false
                : !var1.hasPotionEffect(PotionEffectType.ABSORPTION)
                        || !var1.hasPotionEffect(PotionEffectType.REGENERATION);
    }
}
