package ga.strikepractice.bot.ai.modern.behaviors;

import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.PotionEffectUtil;

import net.citizensnpcs.api.ai.tree.Behavior;
import net.citizensnpcs.api.ai.tree.BehaviorStatus;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.Equipment.EquipmentSlot;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class InventoryArrangeBehavior implements Behavior {

    private static final int HOTBAR_SIZE = 9;

    private static final long ARRANGE_COOLDOWN_MS = 10000L;

    private static final int WEAPON_SLOT = 0;

    private static final int GAPPLE_SLOT = 1;

    private static final int HEAL_POT_START_SLOT = 2;

    private static final int BUFF_POT_START_SLOT = 6;

    private static final int OTHER_SLOT = 8;

    private final AITrait aiTrait;

    private long lastArrangeTime;

    private long arrangeStartTime;

    private boolean needsInitialArrange;

    private boolean arranging;

    public InventoryArrangeBehavior(AITrait var1) {
        this.aiTrait = var1;
        this.lastArrangeTime = 0L;
        this.arrangeStartTime = 0L;
        this.arranging = false;
        this.needsInitialArrange = true;
    }

    public void reset() {
        this.arranging = false;
        this.needsInitialArrange = false;
        this.aiTrait.resetAI();
    }

    public BehaviorStatus run() {
        NPC var1 = this.aiTrait.getNPC();
        Player var2 = this.aiTrait.getBotPlayer();
        if (var2 == null) {
            return BehaviorStatus.FAILURE;
        }
        long var3 = this.aiTrait.getBotSettings().getInventoryArrangeDelay();
        if (this.arranging) {
            if (System.currentTimeMillis() - this.arrangeStartTime >= var3) {
                this.lastArrangeTime = System.currentTimeMillis();
                this.needsInitialArrange = false;
                this.arranging = false;
                this.aiTrait.resetAI();
                return BehaviorStatus.SUCCESS;
            } else {
                return BehaviorStatus.RUNNING;
            }
        } else {
            this.arranging = true;
            this.arrangeStartTime = System.currentTimeMillis();
            var1.getNavigator().setPaused(true);
            PlayerInventory var5 = var2.getInventory();
            Equipment var6 = (Equipment) var1.getOrAddTrait(Equipment.class);
            ItemStack[] var7 = new ItemStack[36];
            for (int var8 = 0; var8 < 36; var8++) {
                ItemStack var9 = var5.getItem(var8);
                var7[var8] =
                        var9 != null && !ItemStackUtil.getItemTypeName(var9).equals("AIR")
                                ? var9.clone()
                                : null;
            }
            Map var10 = this.categorizeItems(var7);
            int[] var11 = this.planHotbarSlots(var10);
            this.applyHotbarLayout(var5, var6, var7, var11);
            this.arrangeOffHand(var1, var5);
            return BehaviorStatus.RUNNING;
        }
    }

    public boolean shouldExecute() {
        Player var1 = this.aiTrait.getTarget();
        Player var2 = this.aiTrait.getBotPlayer();
        if (var2 == null || var1 == null) {
            return false;
        } else if (this.arranging) {
            return false;
        } else if (System.currentTimeMillis() - this.lastArrangeTime < 10000L) {
            return false;
        } else {
            return var2.getWorld() == var1.getWorld()
                            && var2.getLocation().distance(var1.getLocation()) < 8.0
                    ? false
                    : this.needsInitialArrange || this.needsRearrange(var2.getInventory());
        }
    }

    private Map<
                    InventoryArrangeBehavior.ArrangeState,
                    List<InventoryArrangeBehavior.InventoryEntry>>
            categorizeItems(ItemStack[] var1) {
        EnumMap var2 = new EnumMap<>(InventoryArrangeBehavior.ArrangeState.class);
        for (InventoryArrangeBehavior.ArrangeState var6 :
                InventoryArrangeBehavior.ArrangeState.values()) {
            var2.put(var6, new ArrayList());
        }
        for (int var7 = 0; var7 < var1.length; var7++) {
            ItemStack var8 = var1[var7];
            if (var8 != null) {
                InventoryArrangeBehavior.ArrangeState var9 = this.classifyItem(var8);
                ((List) var2.get(var9))
                        .add(new InventoryArrangeBehavior.InventoryEntry(var7, var8));
            }
        }
        return var2;
    }

    private int[] planHotbarSlots(
            Map<
                            InventoryArrangeBehavior.ArrangeState,
                            List<InventoryArrangeBehavior.InventoryEntry>>
                    var1) {
        int[] var2 = new int[9];
        Arrays.fill(var2, -1);
        List<InventoryArrangeBehavior.InventoryEntry> var3 =
                var1.get(InventoryArrangeBehavior.ArrangeState.WEAPON);
        var3.sort(
                (var0, var1x) -> {
                    String var2x = ItemStackUtil.getItemTypeName(var0.item);
                    String var3x = ItemStackUtil.getItemTypeName(var1x.item);
                    boolean var4 = var2x.endsWith("_AXE");
                    boolean var5 = var3x.endsWith("_AXE");
                    if (var4 && !var5) {
                        return -1;
                    } else {
                        return !var4 && var5 ? 1 : 0;
                    }
                });
        this.assignFirstSlot(var2, 0, var3);
        this.assignFirstSlot(
                var2,
                1,
                (List<InventoryArrangeBehavior.InventoryEntry>)
                        var1.get(InventoryArrangeBehavior.ArrangeState.GOLDEN_APPLE));
        this.assignSlots(
                var2,
                2,
                4,
                (List<InventoryArrangeBehavior.InventoryEntry>)
                        var1.get(InventoryArrangeBehavior.ArrangeState.HEAL_POTION));
        this.assignSlots(
                var2,
                6,
                2,
                (List<InventoryArrangeBehavior.InventoryEntry>)
                        var1.get(InventoryArrangeBehavior.ArrangeState.BUFF_POTION));
        this.assignFirstSlot(
                var2,
                8,
                (List<InventoryArrangeBehavior.InventoryEntry>)
                        var1.get(InventoryArrangeBehavior.ArrangeState.OTHER));
        return var2;
    }

    private void applyHotbarLayout(Inventory var1, Equipment var2, ItemStack[] var3, int[] var4) {
        for (int var5 = 0; var5 < 9; var5++) {
            int var6 = var4[var5];
            if (var6 != -1) {
                int var7 = this.findMatchingSlot(var1, var3[var6], var5);
                if (var7 != -1) {
                    ItemStack var8 = var1.getItem(var5);
                    ItemStack var9 = var1.getItem(var7);
                    var1.setItem(var5, var9);
                    var1.setItem(var7, var8);
                }
            }
        }
        var2.set(EquipmentSlot.HAND, var1.getItem(0));
    }

    private int findMatchingSlot(Inventory var1, ItemStack var2, int var3) {
        if (var2 == null) {
            return -1;
        }
        ItemStack var4 = var1.getItem(var3);
        if (var4 != null && var4.isSimilar(var2) && var4.getAmount() == var2.getAmount()) {
            return var3;
        }
        for (int var5 = 0; var5 < 36; var5++) {
            ItemStack var6 = var1.getItem(var5);
            if (var6 != null && var6.isSimilar(var2) && var6.getAmount() == var2.getAmount()) {
                return var5;
            }
        }
        return -1;
    }

    private void assignFirstSlot(
            int[] var1, int var2, List<InventoryArrangeBehavior.InventoryEntry> var3) {
        if (!var3.isEmpty()) {
            var1[var2] = ((InventoryArrangeBehavior.InventoryEntry) var3.get(0)).slot;
        }
    }

    private void assignSlots(
            int[] var1, int var2, int var3, List<InventoryArrangeBehavior.InventoryEntry> var4) {
        int var5 = 0;
        for (InventoryArrangeBehavior.InventoryEntry var7 : var4) {
            if (var5 >= var3) {
                break;
            }
            var1[var2 + var5] = var7.slot;
            var5++;
        }
    }

    private InventoryArrangeBehavior.ArrangeState classifyItem(ItemStack var1) {
        String var2 = ItemStackUtil.getItemTypeName(var1);
        if (var2.endsWith("_SWORD") || var2.endsWith("_AXE")) {
            return InventoryArrangeBehavior.ArrangeState.WEAPON;
        }
        if (var1.getType().isBlock() && !var1.getType().isEdible()) {
            return InventoryArrangeBehavior.ArrangeState.BLOCK;
        }
        if (var2.equals("SHIELD")) {
            return InventoryArrangeBehavior.ArrangeState.SHIELD;
        }
        if (!var2.equals("TOTEM_OF_UNDYING") && !var2.equals("TOTEM")) {
            Collection var3 = PotionEffectUtil.getPotionEffects(var1);
            if (var3 != null && !var3.isEmpty()) {
                for (PotionEffect var5 : (Iterable<PotionEffect>) (var3)) {
                    PotionEffectType var6 = var5.getType();
                    if (var6 == PotionEffectType.HEAL) {
                        return InventoryArrangeBehavior.ArrangeState.HEAL_POTION;
                    }
                    if (var6 == PotionEffectType.INCREASE_DAMAGE
                            || var6 == PotionEffectType.FIRE_RESISTANCE
                            || var6 == PotionEffectType.SPEED) {
                        return InventoryArrangeBehavior.ArrangeState.BUFF_POTION;
                    }
                }
            }
            return var2.equals("GOLDEN_APPLE")
                    ? InventoryArrangeBehavior.ArrangeState.GOLDEN_APPLE
                    : InventoryArrangeBehavior.ArrangeState.OTHER;
        } else {
            return InventoryArrangeBehavior.ArrangeState.TOTEM;
        }
    }

    private void arrangeOffHand(NPC var1, Inventory var2) {
        Equipment var3 = (Equipment) var1.getOrAddTrait(Equipment.class);
        ItemStack var4 = var3.get(EquipmentSlot.OFF_HAND);
        String var5 = var4 != null ? ItemStackUtil.getItemTypeName(var4) : "NONE";
        if (!var5.equals("SHIELD")) {
            for (int var6 = 0; var6 < 36; var6++) {
                ItemStack var7 = var2.getItem(var6);
                if (var7 != null && ItemStackUtil.getItemTypeName(var7).equals("SHIELD")) {
                    var3.set(EquipmentSlot.OFF_HAND, var7);
                    var2.setItem(var6, var4);
                    return;
                }
            }
            if (!var5.endsWith("TOTEM")) {
                for (int var10 = 0; var10 < 36; var10++) {
                    ItemStack var11 = var2.getItem(var10);
                    if (var11 != null) {
                        String var8 = ItemStackUtil.getItemTypeName(var11);
                        if (var8.equals("TOTEM_OF_UNDYING") || var8.equals("TOTEM")) {
                            String var9 = var4 != null ? ItemStackUtil.getItemTypeName(var4) : "";
                            if (!var9.equals("TOTEM_OF_UNDYING") && !var9.equals("TOTEM")) {
                                var3.set(EquipmentSlot.OFF_HAND, var11);
                                var2.setItem(var10, var4);
                            }
                            return;
                        }
                    }
                }
            }
        }
    }

    private boolean needsRearrange(Inventory var1) {
        ItemStack var2 = var1.getItem(0);
        boolean var3 = false;
        if (var2 != null) {
            String var4 = ItemStackUtil.getItemTypeName(var2);
            var3 = var4.endsWith("_SWORD") || var4.endsWith("_AXE");
        }
        if (!var3) {
            for (int var7 = 0; var7 < 36; var7++) {
                ItemStack var5 = var1.getItem(var7);
                if (var5 != null) {
                    String var6 = ItemStackUtil.getItemTypeName(var5);
                    if (var6.endsWith("_SWORD") || var6.endsWith("_AXE")) {
                        return true;
                    }
                }
            }
        }
        boolean var8 = false;
        for (int var9 = 0; var9 < 9; var9++) {
            ItemStack var11 = var1.getItem(var9);
            if (var11 != null
                    && (var11.getType() == Material.GOLDEN_APPLE || this.categorizeItems(var11))) {
                var8 = true;
                break;
            }
        }
        if (!var8) {
            for (int var10 = 9; var10 < 36; var10++) {
                ItemStack var12 = var1.getItem(var10);
                if (var12 != null
                        && (var12.getType() == Material.GOLDEN_APPLE
                                || this.categorizeItems(var12))) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean categorizeItems(ItemStack var1) {
        Collection var2 = PotionEffectUtil.getPotionEffects(var1);
        if (var2 != null) {
            for (PotionEffect var4 : (Iterable<PotionEffect>) (var2)) {
                if (var4.getType() == PotionEffectType.HEAL) {
                    return true;
                }
            }
        }
        return false;
    }

    public void scheduleRearrange() {
        this.needsInitialArrange = true;
    }

    private static class InventoryEntry {

        final int slot;

        final ItemStack item;

        InventoryEntry(int var1, ItemStack var2) {
            this.slot = var1;
            this.item = var2;
        }
    }

    private enum ArrangeState {
        WEAPON,
        BLOCK,
        HEAL_POTION,
        GOLDEN_APPLE,
        BUFF_POTION,
        SHIELD,
        TOTEM,
        OTHER
    }
}
