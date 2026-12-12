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

    public ModernAttackBehavior(ModernTrait trait) {
        this.trait = trait;
        this.attackDelayMs = TimeUnit.MILLISECONDS.toMillis(trait.getBotSettings().getAttackDelay());
    }

    public void reset() {
        this.jumpingForCrit = false;
    }

    public BehaviorStatus run() {
        Player target = this.trait.getTarget();
        Player botPlayer = this.trait.getBotPlayer();
        if (!(botPlayer != null && target != null)) {
            return BehaviorStatus.FAILURE;
        }

        if (StrikePractice.random.nextDouble() * 100.0 < this.trait.getBotSettings().getHitMissChance()) {
            PlayerAnimation.ARM_SWING.play(botPlayer);
            return BehaviorStatus.SUCCESS;
        }
        if (!this.jumpingForCrit && this.shouldJumpForCrit(botPlayer, target)) {
            NMS.setShouldJump(botPlayer);
            this.jumpingForCrit = true;
            return BehaviorStatus.RUNNING;
        }
        if (this.jumpingForCrit) {
            boolean movingUp = botPlayer.getVelocity().getY() > 0.0;
            if (movingUp) {
                return BehaviorStatus.RUNNING;
            }
        }
        NMS.attack(botPlayer, target);
        if (this.trait.getBotSettings().getWTap()) {
            NMS.cancelMoveDestination(botPlayer);
        }
        this.nextAttackTime = System.currentTimeMillis() + this.attackDelayMs;
        return BehaviorStatus.SUCCESS;
    }

    public boolean shouldExecute() {
        if (this.trait.getBotSettings() == null) {
            return false;
        }
        if (!this.trait.getNPC().getNavigator().isNavigating()) {
            return false;
        }
        Player target = this.trait.getTarget();
        Player botPlayer = this.trait.getBotPlayer();
        if (botPlayer == null || target == null) {
            return false;
        }
        if (this.trait.getShieldBlockBehavior().isBlocking()) {
            return false;
        }
        if (NPCUtil.getAttackCooldown(botPlayer) < 1.0F) {
            return false;
        }
        if (System.currentTimeMillis() < this.nextAttackTime) {
            return false;
        }
        double distance = botPlayer.getLocation().distance(target.getLocation());
        return distance <= this.trait.getBotSettings().getReach();
    }

    private boolean shouldJumpForCrit(Player player, Player target) {
        if (!this.trait.getBotSettings().getCriticalHits()) {
            return false;
        }
        if (target.isBlocking()) {
            return false;
        }
        Material type = player.getLocation().getBlock().getType();
        if (!(type != Material.WATER && type != Material.LAVA && type != Material.LADDER
                && type != Material.VINE)) {
            return false;
        }

        if (player.getVelocity().getY() >= 0.0) {
            return false;
        }
        if (player.hasPotionEffect(PotionEffectType.BLINDNESS)) {
            return false;
        }
        if (this.trait.getCurrentCombo() < this.trait.getBotSettings().getCritRequiredCombo()) {
            return false;
        }
        if (player.getLocation().clone().subtract(0.0, 1.0, 0.0).getBlock().getType() != Material.AIR) {
            return false;
        }
        return this.trait.getBotSettings().getCriticalHitChance() < 100.0
                ? StrikePractice.random.nextDouble() * 100.0 < this.trait.getBotSettings().getCriticalHitChance()
                : player.getLocation().getBlock().getType() == Material.AIR
                && player.getLocation().clone().subtract(0.0, 1.0, 0.0).getBlock().getType() == Material.AIR;
    }
}
