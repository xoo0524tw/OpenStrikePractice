package ga.strikepractice.bot.ai.modern.behaviors;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.tools.PotionTools;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.NPCUtil;
import ga.strikepractice.utils.PotionEffectUtil;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SoundManager;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.Equipment.EquipmentSlot;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public class AssistingPotionBehavior implements Behavior {
    private static final int DRINK_ANIM_INTERVAL = 9;
    private static final Set<PotionEffectType> BUFF_EFFECTS =
            MapUtil.setOf(PotionEffectType.FIRE_RESISTANCE, PotionEffectType.INCREASE_DAMAGE);
    private final StrikePractice plugin = StrikePractice.getInstance();
    private final NPC npc;
    private final AITrait aiTrait;
    private List<ItemStack> buffPotions;
    private ItemStack savedHandItem;
    private boolean drinking;
    private boolean playingDrinkAnim;
    private boolean done;
    private int animCooldown;
    private int animCount;
    private List<ItemStack> cachedPotions;
    private int inventoryHash;

    public AssistingPotionBehavior(AITrait var1) {
        this.aiTrait = var1;
        this.npc = var1.getNPC();
    }

    public void reset() {
        this.aiTrait.resetAI();
        this.savedHandItem = null;
        this.drinking = this.done = false;
    }

    public BehaviorStatus run() {
        Player var1 = this.aiTrait.getTarget();
        Player var2 = this.aiTrait.getBotPlayer();
        if (var2 != null && var1 != null) {
            if (this.done) {
                return BehaviorStatus.SUCCESS;
            }
            if (this.drinking) {
                if (this.playingDrinkAnim && this.animCount < 6 && --this.animCooldown <= 0) {
                    PlayerAnimation.START_USE_MAINHAND_ITEM.play(var2);
                    SoundManager.playSoundAt(var2.getLocation(), "DRINK", 1.0F, 1.0F);
                    this.animCooldown = 9;
                    this.animCount++;
                }
                return BehaviorStatus.RUNNING;
            } else {
                for (ItemStack var4 : this.buffPotions) {
                    Collection<PotionEffect> var5 = PotionEffectUtil.getPotionEffects(var4);
                    if (var5 != null
                            && !var5.isEmpty()
                            && !var5.stream()
                                    .noneMatch(
                                            var1x ->
                                                    BUFF_EFFECTS.contains(var1x.getType())
                                                            && !var2.hasPotionEffect(
                                                                    var1x.getType()))) {
                        this.drinking = true;
                        boolean var6 =
                                var2.getWorld() == var1.getWorld()
                                        && var2.getLocation().distance(var1.getLocation()) < 8.0;
                        if (var6) {
                            NPCUtil.backOff(this.npc);
                        } else {
                            this.npc.getNavigator().setPaused(true);
                        }
                        if (ItemStackUtil.getItemTypeName(var4).equals("SPLASH_POTION")) {
                            this.playingDrinkAnim = false;
                            this.plugin
                                    .getServer()
                                    .getScheduler()
                                    .runTaskLater(
                                            this.plugin,
                                            () -> {
                                                NPCUtil.consumeItem(this.npc, var4);
                                                ((ThrownPotion)
                                                                var2.launchProjectile(
                                                                        ThrownPotion.class,
                                                                        var2.getVelocity()))
                                                        .setItem(var4);
                                                this.done = true;
                                                this.drinking = false;
                                            },
                                            var6 ? 10L : 0L);
                        } else {
                            Runnable var7 =
                                    () -> {
                                        this.savedHandItem =
                                                ((Equipment)
                                                                this.npc.getOrAddTrait(
                                                                        Equipment.class))
                                                        .get(EquipmentSlot.HAND);
                                        ((Equipment) this.npc.getOrAddTrait(Equipment.class))
                                                .set(EquipmentSlot.HAND, var4);
                                        this.animCount = 0;
                                        this.playingDrinkAnim = true;
                                        this.animCooldown = 9;
                                        Scheduler.runLater(
                                                () -> {
                                                    this.done = true;
                                                    this.drinking = false;
                                                    ((Equipment)
                                                                    this.npc.getOrAddTrait(
                                                                            Equipment.class))
                                                            .set(
                                                                    EquipmentSlot.HAND,
                                                                    this.savedHandItem);
                                                    NPCUtil.consumeItem(this.npc, var4);
                                                    PotionTools.applyEffects(var2, var4);
                                                },
                                                32L);
                                    };
                            if (var6) {
                                Scheduler.runLater(var7, 10L);
                            } else {
                                var7.run();
                            }
                        }
                        return BehaviorStatus.RUNNING;
                    }
                }
                return BehaviorStatus.FAILURE;
            }
        } else {
            return BehaviorStatus.FAILURE;
        }
    }

    public List<ItemStack> findBuffPotions() {
        if (this.npc != null && this.npc.isSpawned()) {
            Player var1 = (Player) this.npc.getEntity();
            PlayerInventory var2 = var1.getInventory();
            ItemStack[] var3 = var2.getContents();
            int var4 = this.hashInventory(var3);
            if (this.cachedPotions != null && this.inventoryHash == var4) {
                return this.cachedPotions;
            }
            this.inventoryHash = var4;
            ArrayList var5 = new ArrayList();
            for (int var6 = 0; var6 < 9; var6++) {
                ItemStack var7 = var3[var6];
                if (var7 != null) {
                    Collection var8 = PotionEffectUtil.getPotionEffects(var7);
                    if (var8 != null && !var8.isEmpty()) {
                        for (PotionEffect var10 : (Iterable<PotionEffect>) (var8)) {
                            PotionEffectType var11 = var10.getType();
                            if (BUFF_EFFECTS.contains(var11)) {
                                var5.add(var7);
                            }
                        }
                    }
                }
            }
            this.cachedPotions = var5;
            return var5;
        } else {
            return null;
        }
    }

    private int hashInventory(ItemStack[] var1) {
        int var2 = 0;
        for (int var3 = 0; var3 < var1.length; var3++) {
            ItemStack var4 = var1[var3];
            if (var4 != null) {
                var2 = 31 * var2 + var4.getType().hashCode();
                var2 = 31 * var2 + var4.getAmount();
                var2 = 31 * var2 + var3;
            }
        }
        return var2;
    }

    public boolean shouldExecute() {
        this.buffPotions = this.findBuffPotions();
        if (this.buffPotions.isEmpty()) {
            return false;
        }
        Player var1 = this.aiTrait.getBotPlayer();
        if (var1 == null) {
            return false;
        }
        for (ItemStack var3 : this.buffPotions) {
            for (PotionEffect var5 : PotionEffectUtil.getPotionEffects(var3)) {
                if (!var1.hasPotionEffect(var5.getType())) {
                    return true;
                }
            }
        }
        return false;
    }
}
