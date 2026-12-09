package ga.strikepractice.bot.ai.legacy.behaviors;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.utils.MapUtil;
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
import org.bukkit.entity.ThrownPotion;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.Potion;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class PotionDrinkBehavior implements Behavior {
    private static final int DRINK_ANIM_INTERVAL = 9;
    private static final Set<PotionEffectType> BUFF_EFFECTS =
            MapUtil.setOf(PotionEffectType.FIRE_RESISTANCE, PotionEffectType.INCREASE_DAMAGE);
    private final StrikePractice plugin = StrikePractice.getInstance();
    private final NPC npc;
    private final AITrait aiTrait;
    private List<ItemStack> buffPotions;
    private ItemStack savedHandItem;
    private boolean drinking;
    private boolean done;
    private int animCooldown;
    private int animCount;

    public PotionDrinkBehavior(AITrait var1) {
        this.aiTrait = var1;
        this.npc = var1.getNPC();
    }

    public void reset() {
        this.aiTrait.resetAI();
        this.savedHandItem = null;
        this.drinking = this.done = false;
    }

    public BehaviorStatus run() {
        Player var1 = this.aiTrait.getTarget();
        Player var2 = this.aiTrait.getBotPlayer();
        if (var2 != null && var1 != null) {
            if (this.done) {
                return BehaviorStatus.SUCCESS;
            }
            if (this.drinking) {
                if (this.animCount < 6 && --this.animCooldown <= 0) {
                    PlayerAnimation.EAT_FOOD.play(var2);
                    SoundManager.playSoundAt(var2.getLocation(), "DRINK", 1.0F, 1.0F);
                    this.animCooldown = 9;
                    this.animCount++;
                }
                return BehaviorStatus.RUNNING;
            } else {
                for (ItemStack var4 : this.buffPotions) {
                    Potion var5 = Potion.fromItemStack(var4);
                    for (PotionEffect var7 : var5.getEffects()) {
                        if (!var2.hasPotionEffect(var7.getType())) {
                            this.drinking = true;
                            boolean var8 = var2.getLocation().distance(var1.getLocation()) < 8.0;
                            if (var8) {
                                NPCUtil.backOff(this.npc);
                            } else {
                                this.npc.getNavigator().setPaused(true);
                            }
                            if (var5.isSplash()) {
                                this.plugin
                                        .getServer()
                                        .getScheduler()
                                        .runTaskLater(
                                                this.plugin,
                                                () -> {
                                                    ((ThrownPotion)
                                                                    var2.launchProjectile(
                                                                            ThrownPotion.class,
                                                                            var2.getVelocity()))
                                                            .setItem(var4);
                                                    this.done = true;
                                                    this.drinking = false;
                                                },
                                                var8 ? 10L : 0L);
                            } else {
                                Runnable var9 =
                                        () -> {
                                            this.savedHandItem =
                                                    ((Equipment)
                                                                    this.npc.getOrAddTrait(
                                                                            Equipment.class))
                                                            .get(EquipmentSlot.HAND);
                                            ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                                    .set(EquipmentSlot.HAND, var4);
                                            this.animCount = 0;
                                            this.animCooldown = 9;
                                            Scheduler.runLater(
                                                    () -> {
                                                        this.done = true;
                                                        this.drinking = false;
                                                        ((Equipment)
                                                                        this.npc.getOrAddTrait(
                                                                                Equipment.class))
                                                                .set(
                                                                        EquipmentSlot.HAND,
                                                                        this.savedHandItem);
                                                        NPCUtil.consumeItem(this.npc, var4);
                                                        var5.apply(var2);
                                                    },
                                                    32L);
                                        };
                                if (var8) {
                                    Scheduler.runLater(var9, 10L);
                                } else {
                                    var9.run();
                                }
                            }
                            return BehaviorStatus.RUNNING;
                        }
                    }
                }
                return BehaviorStatus.FAILURE;
            }
        } else {
            return BehaviorStatus.FAILURE;
        }
    }

    public List<ItemStack> findBuffPotions() {
        if (this.npc != null && this.npc.isSpawned()) {
            Player var1 = (Player) this.npc.getEntity();
            PlayerInventory var2 = var1.getInventory();
            ArrayList var3 = new ArrayList();
            for (ItemStack var7 : var2.getContents()) {
                if (var7 != null && var7.getType() == Material.POTION) {
                    Potion var8 = Potion.fromItemStack(var7);
                    for (PotionEffect var10 : var8.getEffects()) {
                        PotionEffectType var11 = var10.getType();
                        if (BUFF_EFFECTS.contains(var11)) {
                            var3.add(var7);
                        }
                    }
                }
            }
            return var3;
        } else {
            return null;
        }
    }

    public boolean shouldExecute() {
        this.buffPotions = this.findBuffPotions();
        if (this.buffPotions.isEmpty()) {
            return false;
        }
        Player var1 = this.aiTrait.getBotPlayer();
        if (var1 == null) {
            return false;
        }
        for (ItemStack var3 : this.buffPotions) {
            Potion var4 = Potion.fromItemStack(var3);
            for (PotionEffect var6 : var4.getEffects()) {
                if (!var1.hasPotionEffect(var6.getType())) {
                    return true;
                }
            }
        }
        return false;
    }
}
