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

    private static final AttackStrategy NO_OP_ATTACK_STRATEGY = (var0, var1) -> false;

    private ShieldBlockBehavior shieldBlockBehavior;

    private InventoryArrangeBehavior inventoryArrangeBehavior;

    public ModernTrait() {
        super("StrikePracticeModernBot");
    }

    @Override
    public void onSettingsApplied() {
        int var1 = 0;
        this.npc.getDefaultGoalController().addBehavior(new AlwaysSprintBehavior(this), ++var1);
        this.npc
                .getDefaultGoalController()
                .addBehavior(
                        this.inventoryArrangeBehavior = new InventoryArrangeBehavior(this), ++var1);
        this.npc.getDefaultGoalController().addBehavior(new AssistingPotionBehavior(this), ++var1);
        this.npc
                .getDefaultGoalController()
                .addBehavior(new EnchantedGoldenAppleBehavior(this), ++var1);
        this.npc.getDefaultGoalController().addBehavior(new ModernHealBehavior(this), ++var1);
        this.npc
                .getDefaultGoalController()
                .addBehavior(this.shieldBlockBehavior = new ShieldBlockBehavior(this), ++var1);
        if (this.getBotSettings().getStrafe()) {
            this.npc.getDefaultGoalController().addBehavior(new StrafeBehavior(this), ++var1);
        }
        this.npc.getDefaultGoalController().addBehavior(new ModernAttackBehavior(this), ++var1);
        this.npc.getDefaultGoalController().addBehavior(new ResetAIBehavior(this), ++var1);
        this.npc.getNavigator().getLocalParameters().attackStrategy(NO_OP_ATTACK_STRATEGY);
    }

    public ShieldBlockBehavior getShieldBlockBehavior() {
        return this.shieldBlockBehavior;
    }

    public InventoryArrangeBehavior getInventoryArrangeBehavior() {
        return this.inventoryArrangeBehavior;
    }
}
