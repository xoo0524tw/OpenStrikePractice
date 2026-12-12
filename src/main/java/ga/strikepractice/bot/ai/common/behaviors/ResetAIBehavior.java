package ga.strikepractice.bot.ai.common.behaviors;

import ga.strikepractice.bot.ai.AITrait;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.npc.NPC;

public class ResetAIBehavior implements Behavior {
    private final NPC npc;
    private final AITrait trait;

    public ResetAIBehavior(AITrait trait) {
        this.npc = trait.getNPC();
        this.trait = trait;
    }

    public void reset() {}

    public BehaviorStatus run() {
        this.trait.resetAI();
        return BehaviorStatus.SUCCESS;
    }

    public boolean shouldExecute() {
        return !this.npc.getNavigator().isNavigating();
    }
}
