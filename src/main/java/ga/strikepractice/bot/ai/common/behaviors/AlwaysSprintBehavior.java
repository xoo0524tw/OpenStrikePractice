package ga.strikepractice.bot.ai.common.behaviors;

import ga.strikepractice.bot.ai.AITrait;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.ai.tree.ParallelBehavior;

import org.bukkit.entity.Player;

public class AlwaysSprintBehavior implements Behavior, ParallelBehavior {
    private final AITrait trait;

    public AlwaysSprintBehavior(AITrait trait) {
        this.trait = trait;
    }

    public void reset() {}

    public BehaviorStatus run() {
        Player botPlayer = this.trait.getBotPlayer();
        if (botPlayer != null) {
            botPlayer.setSprinting(true);
            return BehaviorStatus.SUCCESS;
        }
        return BehaviorStatus.FAILURE;
    }

    public boolean shouldExecute() {
        Player botPlayer = this.trait.getBotPlayer();
        return botPlayer != null && !botPlayer.isSprinting();
    }
}
