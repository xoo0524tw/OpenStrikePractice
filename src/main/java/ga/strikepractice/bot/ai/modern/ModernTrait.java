package ga.strikepractice.bot.ai.modern;

import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.bot.ai.common.behaviors.AlwaysSprintBehavior;
import ga.strikepractice.bot.ai.common.behaviors.ResetAIBehavior;
import ga.strikepractice.bot.ai.common.behaviors.StrafeBehavior;
import ga.strikepractice.bot.ai.legacy.behaviors.EnchantedGoldenAppleBehavior;
import ga.strikepractice.bot.ai.modern.behaviors.AssistingPotionBehavior;
import ga.strikepractice.bot.ai.modern.behaviors.InventoryArrangeBehavior;
import ga.strikepractice.bot.ai.modern.behaviors.ModernAttackBehavior;
import ga.strikepractice.bot.ai.modern.behaviors.ModernHealBehavior;
import ga.strikepractice.bot.ai.modern.behaviors.ShieldBlockBehavior;

import net.citizensnpcs.api.ai.AttackStrategy;
import net.citizensnpcs.api.trait.TraitName;

@TraitName("StrikePracticeModernBot")
public class ModernTrait extends AITrait {
    private static final AttackStrategy NO_OP_ATTACK_STRATEGY = (livingEntity, candidateLivingEntity) -> false;

    private ShieldBlockBehavior shieldBlockBehavior;
    private InventoryArrangeBehavior inventoryArrangeBehavior;

    public ModernTrait() {
        super("StrikePracticeModernBot");
    }

    @Override
    public void onSettingsApplied() {
        int count = 0;
        this.npc.getDefaultGoalController().addBehavior(new AlwaysSprintBehavior(this), ++count);
        this.npc.getDefaultGoalController()
                .addBehavior(this.inventoryArrangeBehavior = new InventoryArrangeBehavior(this), ++count);
        this.npc.getDefaultGoalController().addBehavior(new AssistingPotionBehavior(this), ++count);
        this.npc.getDefaultGoalController().addBehavior(new EnchantedGoldenAppleBehavior(this), ++count);
        this.npc.getDefaultGoalController().addBehavior(new ModernHealBehavior(this), ++count);
        this.npc.getDefaultGoalController()
                .addBehavior(this.shieldBlockBehavior = new ShieldBlockBehavior(this), ++count);
        if (this.getBotSettings().getStrafe()) {
            this.npc.getDefaultGoalController().addBehavior(new StrafeBehavior(this), ++count);
        }
        this.npc.getDefaultGoalController().addBehavior(new ModernAttackBehavior(this), ++count);
        this.npc.getDefaultGoalController().addBehavior(new ResetAIBehavior(this), ++count);
        this.npc.getNavigator().getLocalParameters().attackStrategy(NO_OP_ATTACK_STRATEGY);
    }

    public ShieldBlockBehavior getShieldBlockBehavior() {
        return this.shieldBlockBehavior;
    }

    public InventoryArrangeBehavior getInventoryArrangeBehavior() {
        return this.inventoryArrangeBehavior;
    }
}
