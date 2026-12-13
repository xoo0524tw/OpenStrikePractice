package ga.strikepractice.bot.ai.modern.behaviors;

import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.tools.PlayerTools;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.NPCUtil;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.Equipment.EquipmentSlot;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

public class ShieldBlockBehavior implements Behavior {
    private static final long BLOCK_COOLDOWN_MS = 2000L;
    private static final int SHORT_BLOCK_TICKS = 15;
    private static final int LONG_BLOCK_TICKS = 25;
    private final AITrait aiTrait;
    private final NPC npc;
    private boolean blocking;
    private long blockStartTime;
    private long lastBlockTime;
    private int blockDurationTicks;
    private ItemStack savedHandItem;
    private boolean usingOffhand;
    private ShieldBlockBehavior.BlockState blockReason;

    public ShieldBlockBehavior(AITrait aiTrait) {
        this.aiTrait = aiTrait;
        this.npc = aiTrait.getNPC();
        this.lastBlockTime = 0L;
    }

    public void reset() {
        if (this.blocking && !this.usingOffhand && this.savedHandItem != null) {
            (this.npc.getOrAddTrait(Equipment.class)).set(EquipmentSlot.HAND, this.savedHandItem);
            this.savedHandItem = null;
        }
        this.blocking = false;
        this.usingOffhand = false;
        this.aiTrait.resetAI();
    }

    public BehaviorStatus run() {
        Player botPlayer = this.aiTrait.getBotPlayer();
        if (botPlayer == null) {
            return BehaviorStatus.FAILURE;
        }
        ItemStack item = (this.npc.getOrAddTrait(Equipment.class)).get(EquipmentSlot.OFF_HAND);
        if (item == null || !ItemStackUtil.getItemTypeName(item).equals("SHIELD")) {
            this.blocking = false;
            this.npc.getNavigator().setPaused(false);
            PlayerAnimation.STOP_USE_ITEM.play(botPlayer);
            return BehaviorStatus.FAILURE;
        }
        if (!this.blocking) {
            this.blocking = true;
            this.blockStartTime = System.currentTimeMillis();
            Player target = this.aiTrait.getTarget();
            if (target != null) {
                this.npc.faceLocation(target.getLocation());
            }
            this.npc.getNavigator().setPaused(true);
            PlayerAnimation.START_USE_OFFHAND_ITEM.play(botPlayer);
            return BehaviorStatus.RUNNING;
        }
        long elapsedMillis = System.currentTimeMillis() - this.blockStartTime;
        if (!(elapsedMillis >= this.blockDurationTicks * 50L)) {
            return BehaviorStatus.RUNNING;
        }

        this.aiTrait.resetAI();
        this.blocking = false;
        this.lastBlockTime = System.currentTimeMillis();
        this.npc.getNavigator().setPaused(false);
        PlayerAnimation.STOP_USE_ITEM.play(botPlayer);
        return BehaviorStatus.SUCCESS;
    }

    public boolean shouldExecute() {
        Player botPlayer = this.aiTrait.getBotPlayer();
        Player target = this.aiTrait.getTarget();
        if (botPlayer == null || target == null) {
            return false;
        }
        if (this.blocking) {
            return false;
        }
        if (System.currentTimeMillis() - this.lastBlockTime < 2000L) {
            return false;
        }
        ItemStack item = (this.npc.getOrAddTrait(Equipment.class)).get(EquipmentSlot.OFF_HAND);
        if (item == null || !ItemStackUtil.getItemTypeName(item).equals("SHIELD")) {
            return false;
        }
        if (PlayerTools.isOnCooldown(botPlayer, item)) {
            return false;
        }
        double distance = botPlayer.getWorld() == target.getWorld()
                ? botPlayer.getLocation().distance(target.getLocation()) : 1000.0;
        if (this.isAxeCritIncoming(target, distance)) {
            this.blockDurationTicks = 15;
            this.blockReason = ShieldBlockBehavior.BlockState.AXE_CRIT;
            return true;
        }
        if (this.isOpponentBlocking(target) && distance < 4.0) {
            this.blockDurationTicks = 25;
            this.blockReason = ShieldBlockBehavior.BlockState.MIRROR_SHIELD;
            return true;
        }
        if (distance > 15.0 && this.hasIncomingArrow(botPlayer)) {
            this.blockDurationTicks = 25;
            this.blockReason = ShieldBlockBehavior.BlockState.ARROW_DEFENSE;
            return true;
        }
        if (botPlayer.getHealth() < botPlayer.getMaxHealth() * 0.35 && distance < 5.0
                && NPCUtil.getAttackCooldown(target) > 0.85F) {
            this.blockDurationTicks = 15;
            this.blockReason = ShieldBlockBehavior.BlockState.LOW_HEALTH;
            return true;
        }
        if (!(distance <= this.aiTrait.getBotSettings().getReach() + 1.5
                && NPCUtil.getAttackCooldown(target) > 0.9F && this.isLookingAtBot(botPlayer, target))) {
            return false;
        }

        this.blockDurationTicks = 15;
        this.blockReason = ShieldBlockBehavior.BlockState.MELEE_DEFENSE;
        return true;
    }

    private boolean isAxeCritIncoming(Player player, double distance) {
        if (distance > 5.0) {
            return false;
        }
        double y = player.getVelocity().getY();
        boolean falling = y < -0.1 && !player.isOnGround();
        ItemStack heldItem = player.getInventory().getItemInHand();
        if (heldItem == null) {
            return false;
        }
        String itemTypeName = ItemStackUtil.getItemTypeName(heldItem);
        boolean axe = itemTypeName.endsWith("_AXE");
        return falling && axe;
    }

    private boolean isOpponentBlocking(Player player) {
        if (!player.isBlocking()) {
            return false;
        }
        ItemStack heldItem = player.getInventory().getItemInHand();
        ItemStack offHand = PlayerTools.getOffHand(player);
        String mainHandType = heldItem != null ? ItemStackUtil.getItemTypeName(heldItem) : "";
        String offHandType = offHand != null ? ItemStackUtil.getItemTypeName(offHand) : "";
        return mainHandType.equals("SHIELD") || offHandType.equals("SHIELD");
    }

    private boolean hasIncomingArrow(Player player) {
        return player.getNearbyEntities(15.0, 15.0, 15.0).stream().filter(entity -> entity instanceof Arrow)
                .map(candidateEntity -> (Arrow) candidateEntity).anyMatch(arrow -> {
            Vector velocity = arrow.getVelocity();
            if (velocity.length() < 0.1) {
                return false;
            }
            Vector vector = player.getLocation().toVector().subtract(arrow.getLocation().toVector()).normalize();
            return velocity.normalize().dot(vector) > 0.7;
        });
    }

    private boolean isLookingAtBot(Player player, Player target) {
        Vector direction = target.getLocation().getDirection();
        Vector vector = player.getLocation().toVector().subtract(target.getLocation().toVector()).normalize();
        return direction.dot(vector) > 0.5;
    }

    public boolean isBlocking() {
        return this.blocking;
    }

    public ShieldBlockBehavior.BlockState getBlockReason() {
        return this.blockReason;
    }

    public enum BlockState {
        AXE_CRIT,
        MIRROR_SHIELD,
        ARROW_DEFENSE,
        LOW_HEALTH,
        MELEE_DEFENSE;

        // Keep field references from plugins compiled against earlier builds.
        @Deprecated
        public static final BlockState OPPONENT_SHIELD = MIRROR_SHIELD;
        @Deprecated
        public static final BlockState INCOMING_ARROW = ARROW_DEFENSE;
        @Deprecated
        public static final BlockState MELEE_ATTACK = MELEE_DEFENSE;
    }
}
