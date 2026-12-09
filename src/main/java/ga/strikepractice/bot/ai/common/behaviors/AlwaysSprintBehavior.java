package ga.strikepractice.bot.ai.common.behaviors;

import ga.strikepractice.bot.ai.AITrait;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.ai.tree.ParallelBehavior;

import org.bukkit.entity.Player;

public class AlwaysSprintBehavior implements Behavior, ParallelBehavior {

    private final AITrait trait;

    public AlwaysSprintBehavior(AITrait var1) {
        this.trait = var1;
    }

    public void reset() {}

    public BehaviorStatus run() {
        Player var1 = this.trait.getBotPlayer();
        if (var1 != null) {
            var1.setSprinting(true);
            return BehaviorStatus.SUCCESS;
        } else {
            return BehaviorStatus.FAILURE;
        }
    }

    public boolean shouldExecute() {
        Player var1 = this.trait.getBotPlayer();
        return var1 != null && !var1.isSprinting();
    }
}
