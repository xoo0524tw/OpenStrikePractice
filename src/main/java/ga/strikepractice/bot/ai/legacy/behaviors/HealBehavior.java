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
import org.bukkit.entity.ThrownPotion;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class HealBehavior implements Behavior {
    private static final long HEAL_COOLDOWN_MS = 2300L;
    private static final int EAT_TICKS = 32;
    private static final int ANIMATION_INTERVAL_TICKS = 7;
    private final NPC npc;
    private final AITrait aiTrait;
    private long nextHealTime;
    private ItemStack healItem;
    private boolean healing;
    private boolean done;
    private boolean backedOff;

    public HealBehavior(AITrait aiTrait) {
        this.aiTrait = aiTrait;
        this.npc = aiTrait.getNPC();
    }

    public void reset() {
        if (this.backedOff) {
            this.aiTrait.resetAI();
            this.backedOff = false;
        }
    }

    public BehaviorStatus run() {
        Player target = this.aiTrait.getTarget();
        Player botPlayer = this.aiTrait.getBotPlayer();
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
            if (this.healItem.getType() == Material.POTION) {
                if (NPCUtil.consumeItem(this.npc, this.healItem)) {
                    ((ThrownPotion) botPlayer.launchProjectile(ThrownPotion.class, botPlayer.getVelocity()))
                            .setItem(this.healItem);
                }
            } else if (this.healItem.getType() == Material.GOLDEN_APPLE) {
                ItemStack item = ((Equipment) this.npc.getOrAddTrait(Equipment.class)).get(EquipmentSlot.HAND);
                ((Equipment) this.npc.getOrAddTrait(Equipment.class)).set(EquipmentSlot.HAND, this.healItem);
                for (int index = 0; index < 32; index += 7) {
                    Scheduler.runLater(() -> {
                        PlayerAnimation.EAT_FOOD.play(botPlayer);
                        SoundManager.playSoundAt(botPlayer.getLocation(), "ENTITY_GENERIC_EAT", 1.0F, 1.0F);
                    },
                    index);
                }
                Scheduler.runLater(() -> {
                    ((Equipment) this.npc.getOrAddTrait(Equipment.class)).set(EquipmentSlot.HAND, item);
                    NPCUtil.consumeItem(this.npc, this.healItem);
                    botPlayer.setHealth(Math.min(botPlayer.getMaxHealth(), botPlayer.getHealth() + 4.0));
                },
                32L);
            }
        };
        boolean canAttack = withinEightBlocks && (!moving || !this.aiTrait.getBotSettings().getFastPot());
        if (canAttack) {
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
        canAttack ? 10L : 2L);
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
        Player target = this.aiTrait.getTarget();
        return target != null && this.aiTrait.isBotComboing() ? target.getHealth() > entity.getHealth()
                : System.currentTimeMillis() >= this.nextHealTime;
    }

    public ItemStack findHealItem() {
        if (!(this.npc != null && this.npc.isSpawned())) {
            return null;
        }

        Player entity = (Player) this.npc.getEntity();
        PlayerInventory inventory = entity.getInventory();
        for (ItemStack item : inventory.getContents()) {
            if (item != null) {
                if (item.getType() == Material.POTION
                        && (item.getDurability() == 16453 || item.getDurability() == 16421)) {
                    return item;
                }
                if (item.getType() == Material.GOLDEN_APPLE) {
                    return item;
                }
            }
        }
        return null;
    }

    public boolean shouldExecute() {
        return this.shouldHeal() && !this.healing && (this.healItem = this.findHealItem()) != null;
    }
}
