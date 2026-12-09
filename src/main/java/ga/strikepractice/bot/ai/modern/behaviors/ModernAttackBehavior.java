package ga.strikepractice.bot.ai.modern.behaviors;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.ai.modern.ModernTrait;
import ga.strikepractice.utils.NPCUtil;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.concurrent.TimeUnit;

public class ModernAttackBehavior implements Behavior {

    private final ModernTrait trait;

    private final long attackDelayMs;

    private boolean jumpingForCrit;

    private long nextAttackTime;

    public ModernAttackBehavior(ModernTrait var1) {
        this.trait = var1;
        this.attackDelayMs = TimeUnit.MILLISECONDS.toMillis(var1.getBotSettings().getAttackDelay());
    }

    public void reset() {
        this.jumpingForCrit = false;
    }

    public BehaviorStatus run() {
        Player var1 = this.trait.getTarget();
        Player var2 = this.trait.getBotPlayer();
        if (var2 != null && var1 != null) {
            if (StrikePractice.random.nextDouble() * 100.0
                    < this.trait.getBotSettings().getHitMissChance()) {
                PlayerAnimation.ARM_SWING.play(var2);
                return BehaviorStatus.SUCCESS;
            }
            if (!this.jumpingForCrit && this.shouldJumpForCrit(var2, var1)) {
                NMS.setShouldJump(var2);
                this.jumpingForCrit = true;
                return BehaviorStatus.RUNNING;
            }
            if (this.jumpingForCrit) {
                boolean var3 = var2.getVelocity().getY() > 0.0;
                if (var3) {
                    return BehaviorStatus.RUNNING;
                }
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
        if (var2 == null || var1 == null) {
            return false;
        }
        if (this.trait.getShieldBlockBehavior().isBlocking()) {
            return false;
        }
        if (NPCUtil.getAttackCooldown(var2) < 1.0F) {
            return false;
        }
        if (System.currentTimeMillis() < this.nextAttackTime) {
            return false;
        }
        double var3 = var2.getLocation().distance(var1.getLocation());
        return var3 <= this.trait.getBotSettings().getReach();
    }

    private boolean shouldJumpForCrit(Player var1, Player var2) {
        if (!this.trait.getBotSettings().getCriticalHits()) {
            return false;
        }
        if (var2.isBlocking()) {
            return false;
        }
        Material var3 = var1.getLocation().getBlock().getType();
        if (var3 != Material.WATER
                && var3 != Material.LAVA
                && var3 != Material.LADDER
                && var3 != Material.VINE) {
            if (var1.getVelocity().getY() >= 0.0) {
                return false;
            } else if (var1.hasPotionEffect(PotionEffectType.BLINDNESS)) {
                return false;
            } else if (this.trait.getCurrentCombo()
                    < this.trait.getBotSettings().getCritRequiredCombo()) {
                return false;
            } else if (var1.getLocation().clone().subtract(0.0, 1.0, 0.0).getBlock().getType()
                    != Material.AIR) {
                return false;
            } else {
                return this.trait.getBotSettings().getCriticalHitChance() < 100.0
                        ? StrikePractice.random.nextDouble() * 100.0
                                < this.trait.getBotSettings().getCriticalHitChance()
                        : var1.getLocation().getBlock().getType() == Material.AIR
                                && var1.getLocation()
                                                .clone()
                                                .subtract(0.0, 1.0, 0.0)
                                                .getBlock()
                                                .getType()
                                        == Material.AIR;
            }
        } else {
            return false;
        }
    }
}
