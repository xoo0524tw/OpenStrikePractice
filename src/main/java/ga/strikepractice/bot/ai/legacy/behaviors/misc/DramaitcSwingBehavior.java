package ga.strikepractice.bot.ai.legacy.behaviors.misc;

import ga.strikepractice.bot.ai.AITrait;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.ai.tree.ParallelBehavior;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.entity.Player;

public class DramaitcSwingBehavior implements Behavior, ParallelBehavior {
    private final AITrait trait;

    public DramaitcSwingBehavior(AITrait trait) {
        this.trait = trait;
    }

    public void reset() {}

    public BehaviorStatus run() {
        Player target = this.trait.getTarget();
        Player botPlayer = this.trait.getBotPlayer();
        if (!(target != null && botPlayer != null)) {
            return BehaviorStatus.FAILURE;
        }

        PlayerAnimation.ARM_SWING.play(botPlayer);
        this.trait.getNPC().faceLocation(target.getLocation());
        return BehaviorStatus.SUCCESS;
    }

    public boolean shouldExecute() {
        Player botPlayer = this.trait.getBotPlayer();
        Player target = this.trait.getTarget();
        if (!(botPlayer != null && target != null)) {
            return false;
        }

        double reach = this.trait.getBotSettings().getReach();
        double distance = botPlayer.getLocation().distance(target.getLocation());
        return distance > reach && distance < reach + 2.0;
    }
}
