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

    public EnchantedGoldenAppleBehavior(AITrait aiTrait) {
        this.aiTrait = aiTrait;
        this.npc = aiTrait.getNPC();
    }

    public void reset() {
        this.aiTrait.resetAI();
        this.gappleItem = null;
        this.savedHandItem = null;
        this.eating = this.done = false;
    }

    public BehaviorStatus run() {
        Player target = this.aiTrait.getTarget();
        Player botPlayer = this.aiTrait.getBotPlayer();
        if (botPlayer == null || target == null) {
            return BehaviorStatus.FAILURE;
        }
        if (this.done) {
            return BehaviorStatus.SUCCESS;
        }
        if (this.eating) {
            if (this.animCount < 6 && --this.animCooldown <= 0) {
                PlayerAnimation.EAT_FOOD.play(botPlayer);
                SoundManager.playSoundAt(botPlayer.getLocation(), "ENTITY_GENERIC_EAT", 1.0F, 1.0F);
                this.animCooldown = 9;
                this.animCount++;
            }
            return BehaviorStatus.RUNNING;
        }
        if (this.gappleItem == null) {
            return BehaviorStatus.FAILURE;
        }
        this.eating = true;
        boolean withinEightBlocks = botPlayer.getLocation().distance(target.getLocation()) < 8.0;
        if (withinEightBlocks) {
            NPCUtil.backOff(this.npc);
        } else {
            this.npc.getNavigator().setPaused(true);
        }
        Runnable runnable = () -> {
            this.savedHandItem = ((Equipment) this.npc.getOrAddTrait(Equipment.class)).get(EquipmentSlot.HAND);
            ((Equipment) this.npc.getOrAddTrait(Equipment.class)).set(EquipmentSlot.HAND, this.gappleItem);
            this.animCount = 0;
            this.animCooldown = 9;
            Scheduler.runLater(() -> {
                this.done = true;
                this.eating = false;
                ((Equipment) this.npc.getOrAddTrait(Equipment.class)).set(EquipmentSlot.HAND, this.savedHandItem);
                NPCUtil.consumeItem(this.npc, this.gappleItem);
                botPlayer.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 2400, 3));
                botPlayer.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 600, 1));
                botPlayer.addPotionEffect(new PotionEffect(PotionEffectType.DAMAGE_RESISTANCE, 6000, 0));
                botPlayer.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 6000, 0));
            },
            32L);
        };
        if (withinEightBlocks) {
            Scheduler.runLater(runnable, 10L);
        } else {
            runnable.run();
        }
        return BehaviorStatus.RUNNING;
    }

    public ItemStack findEnchantedGapple() {
        if (!(this.npc != null && this.npc.isSpawned())) {
            return null;
        }

        Player entity = (Player) this.npc.getEntity();
        PlayerInventory inventory = entity.getInventory();
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == Material.GOLDEN_APPLE && item.getDurability() == 1) {
                return item;
            }
        }
        return null;
    }

    public boolean shouldExecute() {
        this.gappleItem = this.findEnchantedGapple();
        if (this.gappleItem == null) {
            return false;
        }
        Player botPlayer = this.aiTrait.getBotPlayer();
        return botPlayer == null ? false : !botPlayer.hasPotionEffect(PotionEffectType.ABSORPTION)
                || !botPlayer.hasPotionEffect(PotionEffectType.REGENERATION);
    }
}
