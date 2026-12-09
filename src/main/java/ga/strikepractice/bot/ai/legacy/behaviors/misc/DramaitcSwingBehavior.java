package ga.strikepractice.bot.ai.legacy.behaviors.misc;

import ga.strikepractice.bot.ai.AITrait;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.ai.tree.ParallelBehavior;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.entity.Player;

public class DramaitcSwingBehavior implements Behavior, ParallelBehavior {

    private final AITrait trait;

    public DramaitcSwingBehavior(AITrait var1) {
        this.trait = var1;
    }

    public void reset() {}

    public BehaviorStatus run() {
        Player var1 = this.trait.getTarget();
        Player var2 = this.trait.getBotPlayer();
        if (var1 != null && var2 != null) {
            PlayerAnimation.ARM_SWING.play(var2);
            this.trait.getNPC().faceLocation(var1.getLocation());
            return BehaviorStatus.SUCCESS;
        } else {
            return BehaviorStatus.FAILURE;
        }
    }

    public boolean shouldExecute() {
        Player var1 = this.trait.getBotPlayer();
        Player var2 = this.trait.getTarget();
        if (var1 != null && var2 != null) {
            double var3 = this.trait.getBotSettings().getReach();
            double var5 = var1.getLocation().distance(var2.getLocation());
            return var5 > var3 && var5 < var3 + 2.0;
        } else {
            return false;
        }
    }
}
