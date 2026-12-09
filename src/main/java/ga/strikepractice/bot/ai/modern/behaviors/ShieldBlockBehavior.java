package ga.strikepractice.bot.ai.modern.behaviors;

import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.tools.PlayerTools;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.NPCUtil;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.Equipment.EquipmentSlot;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

public class ShieldBlockBehavior implements Behavior {
    private static final long BLOCK_COOLDOWN_MS = 2000L;
    private static final int SHORT_BLOCK_TICKS = 15;
    private static final int LONG_BLOCK_TICKS = 25;
    private final AITrait aiTrait;
    private final NPC npc;
    private boolean blocking;
    private long blockStartTime;
    private long lastBlockTime;
    private int blockDurationTicks;
    private ItemStack savedHandItem;
    private boolean usingOffhand;
    private ShieldBlockBehavior.BlockState blockReason;

    public ShieldBlockBehavior(AITrait var1) {
        this.aiTrait = var1;
        this.npc = var1.getNPC();
        this.lastBlockTime = 0L;
    }

    public void reset() {
        if (this.blocking && !this.usingOffhand && this.savedHandItem != null) {
            ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                    .set(EquipmentSlot.HAND, this.savedHandItem);
            this.savedHandItem = null;
        }
        this.blocking = false;
        this.usingOffhand = false;
        this.aiTrait.resetAI();
    }

    public BehaviorStatus run() {
        Player var1 = this.aiTrait.getBotPlayer();
        if (var1 == null) {
            return BehaviorStatus.FAILURE;
        }
        ItemStack var2 =
                ((Equipment) this.npc.getOrAddTrait(Equipment.class)).get(EquipmentSlot.OFF_HAND);
        if (var2 == null || !ItemStackUtil.getItemTypeName(var2).equals("SHIELD")) {
            this.blocking = false;
            this.npc.getNavigator().setPaused(false);
            PlayerAnimation.STOP_USE_ITEM.play(var1);
            return BehaviorStatus.FAILURE;
        }
        if (!this.blocking) {
            this.blocking = true;
            this.blockStartTime = System.currentTimeMillis();
            Player var5 = this.aiTrait.getTarget();
            if (var5 != null) {
                this.npc.faceLocation(var5.getLocation());
            }
            this.npc.getNavigator().setPaused(true);
            PlayerAnimation.START_USE_OFFHAND_ITEM.play(var1);
            return BehaviorStatus.RUNNING;
        } else {
            long var3 = System.currentTimeMillis() - this.blockStartTime;
            if (var3 >= this.blockDurationTicks * 50L) {
                this.aiTrait.resetAI();
                this.blocking = false;
                this.lastBlockTime = System.currentTimeMillis();
                this.npc.getNavigator().setPaused(false);
                PlayerAnimation.STOP_USE_ITEM.play(var1);
                return BehaviorStatus.SUCCESS;
            } else {
                return BehaviorStatus.RUNNING;
            }
        }
    }

    public boolean shouldExecute() {
        Player var1 = this.aiTrait.getBotPlayer();
        Player var2 = this.aiTrait.getTarget();
        if (var1 == null || var2 == null) {
            return false;
        } else if (this.blocking) {
            return false;
        } else if (System.currentTimeMillis() - this.lastBlockTime < 2000L) {
            return false;
        } else {
            ItemStack var3 =
                    ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                            .get(EquipmentSlot.OFF_HAND);
            if (var3 == null || !ItemStackUtil.getItemTypeName(var3).equals("SHIELD")) {
                return false;
            } else if (PlayerTools.isOnCooldown(var1, var3)) {
                return false;
            } else {
                double var4 =
                        var1.getWorld() == var2.getWorld()
                                ? var1.getLocation().distance(var2.getLocation())
                                : 1000.0;
                if (this.isAxeCritIncoming(var2, var4)) {
                    this.blockDurationTicks = 15;
                    this.blockReason = ShieldBlockBehavior.BlockState.AXE_CRIT;
                    return true;
                } else if (this.isOpponentBlocking(var2) && var4 < 4.0) {
                    this.blockDurationTicks = 25;
                    this.blockReason = ShieldBlockBehavior.BlockState.OPPONENT_SHIELD;
                    return true;
                } else if (var4 > 15.0 && this.hasIncomingArrow(var1)) {
                    this.blockDurationTicks = 25;
                    this.blockReason = ShieldBlockBehavior.BlockState.INCOMING_ARROW;
                    return true;
                } else if (var1.getHealth() < var1.getMaxHealth() * 0.35
                        && var4 < 5.0
                        && NPCUtil.getAttackCooldown(var2) > 0.85F) {
                    this.blockDurationTicks = 15;
                    this.blockReason = ShieldBlockBehavior.BlockState.LOW_HEALTH;
                    return true;
                } else if (var4 <= this.aiTrait.getBotSettings().getReach() + 1.5
                        && NPCUtil.getAttackCooldown(var2) > 0.9F
                        && this.isLookingAtBot(var1, var2)) {
                    this.blockDurationTicks = 15;
                    this.blockReason = ShieldBlockBehavior.BlockState.MELEE_ATTACK;
                    return true;
                } else {
                    return false;
                }
            }
        }
    }

    private boolean isAxeCritIncoming(Player var1, double var2) {
        if (var2 > 5.0) {
            return false;
        }
        double var4 = var1.getVelocity().getY();
        boolean var6 = var4 < -0.1 && !var1.isOnGround();
        ItemStack var7 = var1.getInventory().getItemInHand();
        if (var7 == null) {
            return false;
        }
        String var8 = ItemStackUtil.getItemTypeName(var7);
        boolean var9 = var8.endsWith("_AXE");
        return var6 && var9;
    }

    private boolean isOpponentBlocking(Player var1) {
        if (!var1.isBlocking()) {
            return false;
        }
        ItemStack var2 = var1.getInventory().getItemInHand();
        ItemStack var3 = PlayerTools.getOffHand(var1);
        String var4 = var2 != null ? ItemStackUtil.getItemTypeName(var2) : "";
        String var5 = var3 != null ? ItemStackUtil.getItemTypeName(var3) : "";
        return var4.equals("SHIELD") || var5.equals("SHIELD");
    }

    private boolean hasIncomingArrow(Player var1) {
        return var1.getNearbyEntities(15.0, 15.0, 15.0).stream()
                .filter(var0 -> var0 instanceof Arrow)
                .map(var0 -> (Arrow) var0)
                .anyMatch(
                        var1x -> {
                            Vector var2 = var1x.getVelocity();
                            if (var2.length() < 0.1) {
                                return false;
                            }
                            Vector var3 =
                                    var1.getLocation()
                                            .toVector()
                                            .subtract(var1x.getLocation().toVector())
                                            .normalize();
                            return var2.normalize().dot(var3) > 0.7;
                        });
    }

    private boolean isLookingAtBot(Player var1, Player var2) {
        Vector var3 = var2.getLocation().getDirection();
        Vector var4 =
                var1.getLocation().toVector().subtract(var2.getLocation().toVector()).normalize();
        return var3.dot(var4) > 0.5;
    }

    public boolean isBlocking() {
        return this.blocking;
    }

    public ShieldBlockBehavior.BlockState getBlockReason() {
        return this.blockReason;
    }

    public enum BlockState {
        AXE_CRIT,
        OPPONENT_SHIELD,
        INCOMING_ARROW,
        LOW_HEALTH,
        MELEE_ATTACK
    }
}
