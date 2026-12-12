package ga.strikepractice.bot.ai.legacy.behaviors;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.ai.AITrait;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.entity.Player;

import java.util.concurrent.TimeUnit;

public class AttackBehavior implements Behavior {
    private final AITrait trait;
    private final long attackDelayMs;
    private long nextAttackTime;

    public AttackBehavior(AITrait trait) {
        this.trait = trait;
        int cps = this.trait.getBotSettings().getCps();
        long attackInterval = Math.round(1000.0 / cps);
        this.attackDelayMs = TimeUnit.MILLISECONDS.toMillis(attackInterval);
    }

    public void reset() {}

    public BehaviorStatus run() {
        Player target = this.trait.getTarget();
        Player botPlayer = this.trait.getBotPlayer();
        if (!(botPlayer != null && target != null)) {
            return BehaviorStatus.FAILURE;
        }

        if (StrikePractice.random.nextDouble() * 100.0 < this.trait.getBotSettings().getHitMissChance()) {
            PlayerAnimation.ARM_SWING.play(botPlayer);
            return BehaviorStatus.SUCCESS;
        }
        NMS.attack(botPlayer, target);
        if (this.trait.getBotSettings().getWTap()) {
            NMS.cancelMoveDestination(botPlayer);
        }
        this.nextAttackTime = System.currentTimeMillis() + this.attackDelayMs;
        return BehaviorStatus.SUCCESS;
    }

    public boolean shouldExecute() {
        if (this.trait.getBotSettings() == null) {
            return false;
        }
        if (!this.trait.getNPC().getNavigator().isNavigating()) {
            return false;
        }
        Player target = this.trait.getTarget();
        Player botPlayer = this.trait.getBotPlayer();
        if (!(botPlayer != null && target != null)) {
            return false;
        }

        if (System.currentTimeMillis() < this.nextAttackTime) {
            return false;
        }
        double distance = botPlayer.getLocation().distance(target.getLocation());
        return distance <= this.trait.getBotSettings().getReach();
    }
}
