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

    public StrafeBehavior(AITrait aiTrait) {
        this.aiTrait = aiTrait;
        this.strafeRight = RANDOM.nextBoolean();
        this.npc = aiTrait.getNPC();
    }

    public void reset() {}

    public BehaviorStatus run() {
        Player target = this.aiTrait.getTarget();
        Player botPlayer = this.aiTrait.getBotPlayer();
        if (!(target != null && botPlayer != null)) {
            return BehaviorStatus.FAILURE;
        }

        if (this.tryStrafe()) {
            this.lastStrafeTime = System.currentTimeMillis();
        }
        return BehaviorStatus.SUCCESS;
    }

    public boolean shouldExecute() {
        if (System.currentTimeMillis() - this.lastStrafeTime < STRAFE_COOLDOWN_MS) {
            return false;
        }
        Player botPlayer = this.aiTrait.getBotPlayer();
        if (botPlayer == null) {
            return false;
        }
        if (!this.aiTrait.isBotComboing()) {
            return false;
        }
        if (this.aiTrait.getBotSettings().getStrafeRequiredCombo() > this.aiTrait.getCurrentCombo()) {
            return false;
        }
        Player target = this.aiTrait.getTarget();
        if (target == null) {
            return false;
        }
        if (target.getWorld() != botPlayer.getWorld()) {
            return false;
        }
        double reach = this.aiTrait.getBotSettings().getReach();
        double distance = botPlayer.getLocation().distance(target.getLocation());
        if (reach < distance) {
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
        Entity entity = this.npc.getEntity();
        Location location = entity.getLocation();
        Location targetLocation = this.aiTrait.getTarget().getLocation();
        Vector vector = targetLocation.toVector().subtract(location.toVector()).normalize();
        double strafeMinDistance = this.aiTrait.getBotSettings().getStrafeMinDistance();
        double strafeMaxDistance = this.aiTrait.getBotSettings().getStrafeMaxDistance();
        double strafeSpeed = strafeMinDistance + (strafeMaxDistance - strafeMinDistance) * RANDOM.nextDouble();
        Vector strafeVelocity = this.calculateStrafeVelocity(entity.getVelocity().getY(), vector, strafeSpeed);
        Navigator navigator = this.npc.getNavigator();
        Location otherLocation = location.clone().add(strafeVelocity);
        if (!navigator.canNavigateTo(otherLocation.add(0.0, 0.1, 0.0))) {
            this.strafeRight = !this.strafeRight;
            this.retryCount++;
            return this.tryStrafe();
        }

        if (!(!(entity.getFallDistance() > 0.0F) && entity.isOnGround())) {
            return false;
        }

        entity.setVelocity(strafeVelocity);
        this.npc.faceLocation(targetLocation);
        this.retryCount = 0;
        if (--this.remainingInDir <= 0) {
            this.remainingInDir = 4;
            this.strafeRight = !this.strafeRight;
        }
        return true;
    }

    private Vector calculateStrafeVelocity(double verticalVelocity, Vector direction, double speed) {
        double z = this.strafeRight ? -direction.getZ() : direction.getZ();
        double x = this.strafeRight ? direction.getX() : -direction.getX();
        double magnitude = Math.sqrt(z * z + x * x);
        double unitX = z / magnitude;
        double unitZ = x / magnitude;
        double strafeX = unitX * speed;
        double strafeZ = unitZ * speed;
        Vector velocity = this.npc.getEntity().getVelocity();
        double unusedWeight = 0.7;
        return new Vector(velocity.getX() * 0.30000000000000004 + strafeX * 0.7,
                verticalVelocity, velocity.getZ() * 0.30000000000000004 + strafeZ * 0.7);
    }
}
