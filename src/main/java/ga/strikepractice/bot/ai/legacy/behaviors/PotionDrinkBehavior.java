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

    public PotionDrinkBehavior(AITrait aiTrait) {
        this.aiTrait = aiTrait;
        this.npc = aiTrait.getNPC();
    }

    public void reset() {
        this.aiTrait.resetAI();
        this.savedHandItem = null;
        this.drinking = this.done = false;
    }

    public BehaviorStatus run() {
        Player target = this.aiTrait.getTarget();
        Player botPlayer = this.aiTrait.getBotPlayer();
        if (!(botPlayer != null && target != null)) {
            return BehaviorStatus.FAILURE;
        }

        if (this.done) {
            return BehaviorStatus.SUCCESS;
        }
        if (this.drinking) {
            if (this.animCount < 6 && --this.animCooldown <= 0) {
                PlayerAnimation.EAT_FOOD.play(botPlayer);
                SoundManager.playSoundAt(botPlayer.getLocation(), "DRINK", 1.0F, 1.0F);
                this.animCooldown = 9;
                this.animCount++;
            }
            return BehaviorStatus.RUNNING;
        }
        for (ItemStack item : this.buffPotions) {
            Potion potion = Potion.fromItemStack(item);
            for (PotionEffect potionEffect : potion.getEffects()) {
                if (!botPlayer.hasPotionEffect(potionEffect.getType())) {
                    this.drinking = true;
                    boolean withinEightBlocks = botPlayer.getLocation().distance(target.getLocation()) < 8.0;
                    if (withinEightBlocks) {
                        NPCUtil.backOff(this.npc);
                    } else {
                        this.npc.getNavigator().setPaused(true);
                    }
                    if (potion.isSplash()) {
                        this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
                            ((ThrownPotion) botPlayer.launchProjectile(ThrownPotion.class,
                                    botPlayer.getVelocity())).setItem(item);
                            this.done = true;
                            this.drinking = false;
                        },
                        withinEightBlocks ? 10L : 0L);
                    } else {
                        Runnable runnable = () -> {
                            this.savedHandItem = ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                    .get(EquipmentSlot.HAND);
                            ((Equipment) this.npc.getOrAddTrait(Equipment.class)).set(EquipmentSlot.HAND, item);
                            this.animCount = 0;
                            this.animCooldown = 9;
                            Scheduler.runLater(() -> {
                                this.done = true;
                                this.drinking = false;
                                ((Equipment) this.npc.getOrAddTrait(Equipment.class)).set(EquipmentSlot.HAND,
                                        this.savedHandItem);
                                NPCUtil.consumeItem(this.npc, item);
                                potion.apply(botPlayer);
                            },
                            32L);
                        };
                        if (withinEightBlocks) {
                            Scheduler.runLater(runnable, 10L);
                        } else {
                            runnable.run();
                        }
                    }
                    return BehaviorStatus.RUNNING;
                }
            }
        }
        return BehaviorStatus.FAILURE;
    }

    public List<ItemStack> findBuffPotions() {
        if (!(this.npc != null && this.npc.isSpawned())) {
            return null;
        }

        Player entity = (Player) this.npc.getEntity();
        PlayerInventory inventory = entity.getInventory();
        ArrayList potions = new ArrayList();
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == Material.POTION) {
                Potion potion = Potion.fromItemStack(item);
                for (PotionEffect potionEffect : potion.getEffects()) {
                    PotionEffectType potionEffectType = potionEffect.getType();
                    if (BUFF_EFFECTS.contains(potionEffectType)) {
                        potions.add(item);
                    }
                }
            }
        }
        return potions;
    }

    public boolean shouldExecute() {
        this.buffPotions = this.findBuffPotions();
        if (this.buffPotions.isEmpty()) {
            return false;
        }
        Player botPlayer = this.aiTrait.getBotPlayer();
        if (botPlayer == null) {
            return false;
        }
        for (ItemStack item : this.buffPotions) {
            Potion potion = Potion.fromItemStack(item);
            for (PotionEffect potionEffect : potion.getEffects()) {
                if (!botPlayer.hasPotionEffect(potionEffect.getType())) {
                    return true;
                }
            }
        }
        return false;
    }
}
