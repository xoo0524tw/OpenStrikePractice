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

    public HealBehavior(AITrait var1) {
        this.aiTrait = var1;
        this.npc = var1.getNPC();
    }

    public void reset() {
        if (this.backedOff) {
            this.aiTrait.resetAI();
            this.backedOff = false;
        }
    }

    public BehaviorStatus run() {
        Player var1 = this.aiTrait.getTarget();
        Player var2 = this.aiTrait.getBotPlayer();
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
                    if (this.healItem.getType() == Material.POTION) {
                        if (NPCUtil.consumeItem(this.npc, this.healItem)) {
                            ((ThrownPotion)
                                            var2.launchProjectile(
                                                    ThrownPotion.class, var2.getVelocity()))
                                    .setItem(this.healItem);
                        }
                    } else if (this.healItem.getType() == Material.GOLDEN_APPLE) {
                        ItemStack var2x =
                                ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                        .get(EquipmentSlot.HAND);
                        ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                .set(EquipmentSlot.HAND, this.healItem);
                        for (int var3x = 0; var3x < 32; var3x += 7) {
                            Scheduler.runLater(
                                    () -> {
                                        PlayerAnimation.EAT_FOOD.play(var2);
                                        SoundManager.playSoundAt(
                                                var2.getLocation(),
                                                "ENTITY_GENERIC_EAT",
                                                1.0F,
                                                1.0F);
                                    },
                                    var3x);
                        }
                        Scheduler.runLater(
                                () -> {
                                    ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                            .set(EquipmentSlot.HAND, var2x);
                                    NPCUtil.consumeItem(this.npc, this.healItem);
                                    var2.setHealth(
                                            Math.min(var2.getMaxHealth(), var2.getHealth() + 4.0));
                                },
                                32L);
                    }
                };
        boolean var8 = var6 && (!var5 || !this.aiTrait.getBotSettings().getFastPot());
        if (var8) {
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
                var8 ? 10L : 2L);
        return BehaviorStatus.RUNNING;
    }

    public boolean shouldHeal() {
        if (this.npc != null && this.npc.isSpawned()) {
            Player var1 = (Player) this.npc.getEntity();
            if (var1.getHealth() > var1.getMaxHealth() / 2.0) {
                return false;
            }
            Player var2 = this.aiTrait.getTarget();
            return var2 != null && this.aiTrait.isBotComboing()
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
            for (ItemStack var6 : var2.getContents()) {
                if (var6 != null) {
                    if (var6.getType() == Material.POTION
                            && (var6.getDurability() == 16453 || var6.getDurability() == 16421)) {
                        return var6;
                    }
                    if (var6.getType() == Material.GOLDEN_APPLE) {
                        return var6;
                    }
                }
            }
            return null;
        } else {
            return null;
        }
    }

    public boolean shouldExecute() {
        return this.shouldHeal() && !this.healing && (this.healItem = this.findHealItem()) != null;
    }
}
