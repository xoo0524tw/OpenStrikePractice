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

    public InventoryArrangeBehavior(AITrait aiTrait) {
        this.aiTrait = aiTrait;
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
        NPC npc = this.aiTrait.getNPC();
        Player botPlayer = this.aiTrait.getBotPlayer();
        if (botPlayer == null) {
            return BehaviorStatus.FAILURE;
        }
        long inventoryArrangeDelay = this.aiTrait.getBotSettings().getInventoryArrangeDelay();
        if (this.arranging) {
            if (!(System.currentTimeMillis() - this.arrangeStartTime >= inventoryArrangeDelay)) {
                return BehaviorStatus.RUNNING;
            }

            this.lastArrangeTime = System.currentTimeMillis();
            this.needsInitialArrange = false;
            this.arranging = false;
            this.aiTrait.resetAI();
            return BehaviorStatus.SUCCESS;
        }
        this.arranging = true;
        this.arrangeStartTime = System.currentTimeMillis();
        npc.getNavigator().setPaused(true);
        PlayerInventory inventory = botPlayer.getInventory();
        Equipment equipment = npc.getOrAddTrait(Equipment.class);
        ItemStack[] items = new ItemStack[36];
        for (int index = 0; index < 36; index++) {
            ItemStack item = inventory.getItem(index);
            items[index] = item != null && !ItemStackUtil.getItemTypeName(item).equals("AIR") ? item.clone() : null;
        }
        Map<ArrangeState, List<InventoryEntry>> categorizedItems = this.categorizeItems(items);
        int[] indices = this.planHotbarSlots(categorizedItems);
        this.applyHotbarLayout(inventory, equipment, items, indices);
        this.arrangeOffHand(npc, inventory);
        return BehaviorStatus.RUNNING;
    }

    public boolean shouldExecute() {
        Player target = this.aiTrait.getTarget();
        Player botPlayer = this.aiTrait.getBotPlayer();
        if (botPlayer == null || target == null) {
            return false;
        }
        if (this.arranging) {
            return false;
        }
        if (System.currentTimeMillis() - this.lastArrangeTime < 10000L) {
            return false;
        }
        return botPlayer.getWorld() == target.getWorld()
                && botPlayer.getLocation().distance(target.getLocation()) < 8.0
                ? false : this.needsInitialArrange || this.needsRearrange(botPlayer.getInventory());
    }

    private Map<ArrangeState, List<InventoryEntry>> categorizeItems(ItemStack[] items) {
        EnumMap<ArrangeState, List<InventoryEntry>> itemsByCategory = new EnumMap<>(ArrangeState.class);
        for (ArrangeState arrangeState : ArrangeState.values()) {
            itemsByCategory.put(arrangeState, new ArrayList<>());
        }
        for (int index = 0; index < items.length; index++) {
            ItemStack item = items[index];
            if (item != null) {
                ArrangeState arrangeState = this.classifyItem(item);
                itemsByCategory.get(arrangeState).add(new InventoryEntry(index, item));
            }
        }
        return itemsByCategory;
    }

    private int[] planHotbarSlots(Map<ArrangeState, List<InventoryEntry>> itemsByCategory) {
        int[] indices = new int[9];
        Arrays.fill(indices, -1);
        List<InventoryEntry> inventoryEntries = itemsByCategory.get(ArrangeState.WEAPON);
        inventoryEntries.sort((inventoryEntry, candidateInventoryEntry) -> {
            String itemTypeName = ItemStackUtil.getItemTypeName(inventoryEntry.item);
            String otherItemType = ItemStackUtil.getItemTypeName(candidateInventoryEntry.item);
            boolean axe = itemTypeName.endsWith("_AXE");
            boolean isAxe = otherItemType.endsWith("_AXE");
            if (axe && !isAxe) {
                return -1;
            }
            return !axe && isAxe ? 1 : 0;
        });
        this.assignFirstSlot(indices, 0, inventoryEntries);
        this.assignFirstSlot(indices, 1, itemsByCategory.get(ArrangeState.HEALING_FOOD));
        this.assignSlots(indices, 2, 4, itemsByCategory.get(ArrangeState.HEALING_POTION));
        this.assignSlots(indices, 6, 2, itemsByCategory.get(ArrangeState.BUFF_POTION));
        this.assignFirstSlot(indices, 8, itemsByCategory.get(ArrangeState.UTILITY));
        return indices;
    }

    private void applyHotbarLayout(Inventory inventory, Equipment equipment, ItemStack[] items, int[] indices) {
        for (int index = 0; index < 9; index++) {
            int i = indices[index];
            if (i != -1) {
                int matchingSlot = this.findMatchingSlot(inventory, items[i], index);
                if (matchingSlot != -1) {
                    ItemStack item = inventory.getItem(index);
                    ItemStack otherItem = inventory.getItem(matchingSlot);
                    inventory.setItem(index, otherItem);
                    inventory.setItem(matchingSlot, item);
                }
            }
        }
        equipment.set(EquipmentSlot.HAND, inventory.getItem(0));
    }

    private int findMatchingSlot(Inventory inventory, ItemStack item, int startSlot) {
        if (item == null) {
            return -1;
        }
        ItemStack otherItem = inventory.getItem(startSlot);
        if (otherItem != null && otherItem.isSimilar(item) && otherItem.getAmount() == item.getAmount()) {
            return startSlot;
        }
        for (int index = 0; index < 36; index++) {
            ItemStack currentItem = inventory.getItem(index);
            if (currentItem != null && currentItem.isSimilar(item) && currentItem.getAmount() == item.getAmount()) {
                return index;
            }
        }
        return -1;
    }

    private void assignFirstSlot(int[] slots, int startSlot, List<InventoryEntry> items) {
        if (!items.isEmpty()) {
            slots[startSlot] = (items.get(0)).slot;
        }
    }

    private void assignSlots(int[] slots, int startSlot, int slotCount,
            List<InventoryEntry> items) {
        int count = 0;
        for (InventoryEntry inventoryEntry : items) {
            if (count >= slotCount) {
                break;
            }
            slots[startSlot + count] = inventoryEntry.slot;
            count++;
        }
    }

    private ArrangeState classifyItem(ItemStack item) {
        String itemTypeName = ItemStackUtil.getItemTypeName(item);
        if (itemTypeName.endsWith("_SWORD") || itemTypeName.endsWith("_AXE")) {
            return ArrangeState.WEAPON;
        }
        if (item.getType().isBlock() && !item.getType().isEdible()) {
            return ArrangeState.BLOCKS;
        }
        if (itemTypeName.equals("SHIELD")) {
            return ArrangeState.SHIELD;
        }
        if (!(!itemTypeName.equals("TOTEM_OF_UNDYING") && !itemTypeName.equals("TOTEM"))) {
            return ArrangeState.TOTEM;
        }

        Collection<PotionEffect> effects = PotionEffectUtil.getPotionEffects(item);
        if (effects != null && !effects.isEmpty()) {
            for (PotionEffect potionEffect : effects) {
                PotionEffectType potionEffectType = potionEffect.getType();
                if (potionEffectType == PotionEffectType.HEAL) {
                    return ArrangeState.HEALING_POTION;
                }
                if (potionEffectType == PotionEffectType.INCREASE_DAMAGE
                        || potionEffectType == PotionEffectType.FIRE_RESISTANCE
                        || potionEffectType == PotionEffectType.SPEED) {
                    return ArrangeState.BUFF_POTION;
                }
            }
        }
        return itemTypeName.equals("GOLDEN_APPLE") ? ArrangeState.HEALING_FOOD
                : ArrangeState.UTILITY;
    }

    private void arrangeOffHand(NPC npc, Inventory inventory) {
        Equipment equipment = npc.getOrAddTrait(Equipment.class);
        ItemStack item = equipment.get(EquipmentSlot.OFF_HAND);
        String mainHandType = item != null ? ItemStackUtil.getItemTypeName(item) : "NONE";
        if (mainHandType.equals("SHIELD")) {
            return;
        }

        for (int index = 0; index < 36; index++) {
            ItemStack otherItem = inventory.getItem(index);
            if (otherItem != null && ItemStackUtil.getItemTypeName(otherItem).equals("SHIELD")) {
                equipment.set(EquipmentSlot.OFF_HAND, otherItem);
                inventory.setItem(index, item);
                return;
            }
        }
        if (mainHandType.endsWith("TOTEM")) {
            return;
        }

        for (int i = 0; i < 36; i++) {
            ItemStack otherItem = inventory.getItem(i);
            if (otherItem != null) {
                String itemTypeName = ItemStackUtil.getItemTypeName(otherItem);
                if (itemTypeName.equals("TOTEM_OF_UNDYING") || itemTypeName.equals("TOTEM")) {
                    String offHandType = item != null ? ItemStackUtil.getItemTypeName(item) : "";
                    if (!offHandType.equals("TOTEM_OF_UNDYING") && !offHandType.equals("TOTEM")) {
                        equipment.set(EquipmentSlot.OFF_HAND, otherItem);
                        inventory.setItem(i, item);
                    }
                    return;
                }
            }
        }
    }

    private boolean needsRearrange(Inventory inventory) {
        ItemStack item = inventory.getItem(0);
        boolean hasWeapon = false;
        if (item != null) {
            String itemTypeName = ItemStackUtil.getItemTypeName(item);
            hasWeapon = itemTypeName.endsWith("_SWORD") || itemTypeName.endsWith("_AXE");
        }
        if (!hasWeapon) {
            for (int index = 0; index < 36; index++) {
                ItemStack otherItem = inventory.getItem(index);
                if (otherItem != null) {
                    String itemTypeName = ItemStackUtil.getItemTypeName(otherItem);
                    if (itemTypeName.endsWith("_SWORD") || itemTypeName.endsWith("_AXE")) {
                        return true;
                    }
                }
            }
        }
        boolean hasItem = false;
        for (int index = 0; index < 9; index++) {
            ItemStack otherItem = inventory.getItem(index);
            if (otherItem != null && (otherItem.getType() == Material.GOLDEN_APPLE
                    || this.categorizeItems(otherItem))) {
                hasItem = true;
                break;
            }
        }
        if (!hasItem) {
            for (int i = 9; i < 36; i++) {
                ItemStack otherItem = inventory.getItem(i);
                if (otherItem != null && (otherItem.getType() == Material.GOLDEN_APPLE
                        || this.categorizeItems(otherItem))) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean categorizeItems(ItemStack item) {
        Collection<PotionEffect> potionEffects = PotionEffectUtil.getPotionEffects(item);
        if (potionEffects != null) {
            for (PotionEffect potionEffect : potionEffects) {
                if (potionEffect.getType() == PotionEffectType.HEAL) {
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

        InventoryEntry(int slot, ItemStack item) {
            this.slot = slot;
            this.item = item;
        }
    }

    private enum ArrangeState {
        WEAPON,
        BLOCKS,
        HEALING_POTION,
        HEALING_FOOD,
        BUFF_POTION,
        SHIELD,
        TOTEM,
        UTILITY;
    }
}
