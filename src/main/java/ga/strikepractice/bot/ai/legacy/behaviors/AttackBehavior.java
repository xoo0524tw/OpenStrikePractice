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

    public AttackBehavior(AITrait var1) {
        this.trait = var1;
        int var2 = this.trait.getBotSettings().getCps();
        long var3 = Math.round(1000.0 / var2);
        this.attackDelayMs = TimeUnit.MILLISECONDS.toMillis(var3);
    }

    public void reset() {}

    public BehaviorStatus run() {
        Player var1 = this.trait.getTarget();
        Player var2 = this.trait.getBotPlayer();
        if (var2 != null && var1 != null) {
            if (StrikePractice.random.nextDouble() * 100.0
                    < this.trait.getBotSettings().getHitMissChance()) {
                PlayerAnimation.ARM_SWING.play(var2);
                return BehaviorStatus.SUCCESS;
            }
            NMS.attack(var2, var1);
            if (this.trait.getBotSettings().getWTap()) {
                NMS.cancelMoveDestination(var2);
            }
            this.nextAttackTime = System.currentTimeMillis() + this.attackDelayMs;
            return BehaviorStatus.SUCCESS;
        } else {
            return BehaviorStatus.FAILURE;
        }
    }

    public boolean shouldExecute() {
        if (this.trait.getBotSettings() == null) {
            return false;
        }
        if (!this.trait.getNPC().getNavigator().isNavigating()) {
            return false;
        }
        Player var1 = this.trait.getTarget();
        Player var2 = this.trait.getBotPlayer();
        if (var2 != null && var1 != null) {
            if (System.currentTimeMillis() < this.nextAttackTime) {
                return false;
            }
            double var3 = var2.getLocation().distance(var1.getLocation());
            return var3 <= this.trait.getBotSettings().getReach();
        } else {
            return false;
        }
    }
}
