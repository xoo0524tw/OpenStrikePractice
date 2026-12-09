package ga.strikepractice.bot.ai.legacy;

import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.bot.ai.common.behaviors.AlwaysSprintBehavior;
import ga.strikepractice.bot.ai.common.behaviors.ResetAIBehavior;
import ga.strikepractice.bot.ai.common.behaviors.StrafeBehavior;
import ga.strikepractice.bot.ai.legacy.behaviors.AttackBehavior;
import ga.strikepractice.bot.ai.legacy.behaviors.EnchantedGoldenAppleBehavior;
import ga.strikepractice.bot.ai.legacy.behaviors.HealBehavior;
import ga.strikepractice.bot.ai.legacy.behaviors.PotionDrinkBehavior;
import ga.strikepractice.bot.ai.legacy.behaviors.misc.DramaitcSwingBehavior;

import net.citizensnpcs.api.ai.AttackStrategy;
import net.citizensnpcs.api.trait.TraitName;

@TraitName("StrikePracticeLegacyBot")
public class LegacyTrait extends AITrait {

    private static final AttackStrategy NO_OP_ATTACK_STRATEGY = (var0, var1) -> false;

    public LegacyTrait() {
        super("StrikePracticeLegacyBot");
    }

    @Override
    public void onSettingsApplied() {
        int var1 = 0;
        this.npc.getDefaultGoalController().addBehavior(new AlwaysSprintBehavior(this), ++var1);
        this.npc.getDefaultGoalController().addBehavior(new PotionDrinkBehavior(this), ++var1);
        this.npc
                .getDefaultGoalController()
                .addBehavior(new EnchantedGoldenAppleBehavior(this), ++var1);
        this.npc.getDefaultGoalController().addBehavior(new HealBehavior(this), ++var1);
        if (this.getBotSettings().getStrafe()) {
            this.npc.getDefaultGoalController().addBehavior(new StrafeBehavior(this), ++var1);
        }
        this.npc.getDefaultGoalController().addBehavior(new DramaitcSwingBehavior(this), ++var1);
        this.npc.getDefaultGoalController().addBehavior(new AttackBehavior(this), ++var1);
        this.npc.getDefaultGoalController().addBehavior(new ResetAIBehavior(this), ++var1);
        this.npc.getNavigator().getLocalParameters().attackStrategy(NO_OP_ATTACK_STRATEGY);
    }

    public void onSpawn() {
        this.updateClosestTarget();
        this.resetAI();
    }
}
