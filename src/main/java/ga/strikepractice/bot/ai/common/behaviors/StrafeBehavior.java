package ga.strikepractice.bot.ai.common.behaviors;

import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.utils.VersionUtil;

import net.citizensnpcs.api.ai.Navigator;
import net.citizensnpcs.api.ai.TargetType;
import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.ai.tree.ParallelBehavior;
import net.citizensnpcs.api.npc.NPC;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.Random;

public class StrafeBehavior implements Behavior, ParallelBehavior {
    private static final Random RANDOM = new Random();
    private static final long STRAFE_COOLDOWN_MS = VersionUtil.isOrOver(1, 21, 0) ? 1000L : 300L;
    private static final int MAX_SAME_DIR_STRAFES = 4;
    private final NPC npc;
    private final AITrait aiTrait;
    private boolean strafeRight;
    private long lastStrafeTime;
    private int remainingInDir = 4;
    private int retryCount;

    public StrafeBehavior(AITrait var1) {
        this.aiTrait = var1;
        this.strafeRight = RANDOM.nextBoolean();
        this.npc = var1.getNPC();
    }

    public void reset() {}

    public BehaviorStatus run() {
        Player var1 = this.aiTrait.getTarget();
        Player var2 = this.aiTrait.getBotPlayer();
        if (var1 != null && var2 != null) {
            if (this.tryStrafe()) {
                this.lastStrafeTime = System.currentTimeMillis();
            }
            return BehaviorStatus.SUCCESS;
        } else {
            return BehaviorStatus.FAILURE;
        }
    }

    public boolean shouldExecute() {
        if (System.currentTimeMillis() - this.lastStrafeTime < STRAFE_COOLDOWN_MS) {
            return false;
        }
        Player var1 = this.aiTrait.getBotPlayer();
        if (var1 == null) {
            return false;
        }
        if (!this.aiTrait.isBotComboing()) {
            return false;
        }
        if (this.aiTrait.getBotSettings().getStrafeRequiredCombo()
                > this.aiTrait.getCurrentCombo()) {
            return false;
        }
        Player var2 = this.aiTrait.getTarget();
        if (var2 == null) {
            return false;
        }
        if (var2.getWorld() != var1.getWorld()) {
            return false;
        }
        double var3 = this.aiTrait.getBotSettings().getReach();
        double var5 = var1.getLocation().distance(var2.getLocation());
        if (var3 < var5) {
            return false;
        }
        this.strafeRight = RANDOM.nextBoolean();
        return this.npc.getNavigator().isNavigating()
                && this.npc.getNavigator().getTargetType() == TargetType.ENTITY;
    }

    private boolean tryStrafe() {
        if (this.retryCount > 2) {
            this.retryCount = 0;
            return false;
        }
        Entity var1 = this.npc.getEntity();
        Location var2 = var1.getLocation();
        Location var3 = this.aiTrait.getTarget().getLocation();
        Vector var4 = var3.toVector().subtract(var2.toVector()).normalize();
        double var5 = this.aiTrait.getBotSettings().getStrafeMinDistance();
        double var7 = this.aiTrait.getBotSettings().getStrafeMaxDistance();
        double var9 = var5 + (var7 - var5) * RANDOM.nextDouble();
        Vector var11 = this.calculateStrafeVelocity(var1.getVelocity().getY(), var4, var9);
        Navigator var12 = this.npc.getNavigator();
        Location var13 = var2.clone().add(var11);
        if (var12.canNavigateTo(var13.add(0.0, 0.1, 0.0))) {
            if (!(var1.getFallDistance() > 0.0F) && var1.isOnGround()) {
                var1.setVelocity(var11);
                this.npc.faceLocation(var3);
                this.retryCount = 0;
                if (--this.remainingInDir <= 0) {
                    this.remainingInDir = 4;
                    this.strafeRight = !this.strafeRight;
                }
                return true;
            } else {
                return false;
            }
        } else {
            this.strafeRight = !this.strafeRight;
            this.retryCount++;
            return this.tryStrafe();
        }
    }

    private Vector calculateStrafeVelocity(double var1, Vector var3, double var4) {
        double var6 = this.strafeRight ? -var3.getZ() : var3.getZ();
        double var8 = this.strafeRight ? var3.getX() : -var3.getX();
        double var10 = Math.sqrt(var6 * var6 + var8 * var8);
        double var12 = var6 / var10;
        double var14 = var8 / var10;
        double var16 = var12 * var4;
        double var18 = var14 * var4;
        Vector var20 = this.npc.getEntity().getVelocity();
        double var21 = 0.7;
        return new Vector(
                var20.getX() * 0.30000000000000004 + var16 * 0.7,
                var1,
                var20.getZ() * 0.30000000000000004 + var18 * 0.7);
    }
}
