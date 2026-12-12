package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.tools.BlockTools;

import kotlin.Lazy;
import kotlin.LazyKt;
import kotlin.Pair;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Regex;
import kotlin.text.StringsKt;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.material.Bed;
import org.bukkit.material.MaterialData;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Map.Entry;

public final class ItemStackUtil {
    public static final ItemStackUtil INSTANCE = new ItemStackUtil();

    private static final Lazy getItemTypeMethodDelegate = LazyKt.lazy(() -> {
        try {
            return ItemStack.class.getMethod("getType");
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    });

    private static final Lazy getBlockTypeMethodDelegate = LazyKt.lazy(() -> {
        try {
            return Block.class.getMethod("getType");
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    });

    private static final Lazy ALLOW_BED_EXPLOSION_DELEGATE =
            LazyKt.lazy(() -> StrikePractice.getInstance().getArenaResetSystem().isUseFawe());

    private static final Lazy MATERIAL_CLASS_DELEGATE = LazyKt.lazy(() -> {
        try {
            return Class.forName("org.bukkit.Material");
        } catch (Throwable failure) {
            failure.printStackTrace();
            return null;
        }
    });

    private static final Lazy MATERIAL_BYNAME_METHOD_DELEGATE = LazyKt.lazy(() -> {
        try {
            Class<?> type = INSTANCE.getMATERIAL_CLASS();
            return type != null ? type.getMethod("getMaterial", String.class, boolean.class) : null;
        } catch (Throwable failure) {
            failure.printStackTrace();
            return null;
        }
    });

    private static final Lazy SET_TYPE_METHOD_DELEGATE = LazyKt.lazy(() -> {
        try {
            Class<?> type = INSTANCE.getMATERIAL_CLASS();
            return type != null ? ItemStack.class.getMethod("setType", type) : null;
        } catch (Throwable failure) {
            failure.printStackTrace();
            return null;
        }
    });

    private ItemStackUtil() {}

    private final Method getGetItemTypeMethod() {
        Lazy lazy = getItemTypeMethodDelegate;
        return (Method) lazy.getValue();
    }

    private final Method getGetBlockTypeMethod() {
        Lazy lazy = getBlockTypeMethodDelegate;
        return (Method) lazy.getValue();
    }

    public final boolean getALLOW_BED_EXPLOSION() {
        Lazy lazy = ALLOW_BED_EXPLOSION_DELEGATE;
        return (Boolean) lazy.getValue();
    }

    private final Class<?> getMATERIAL_CLASS() {
        Lazy lazy = MATERIAL_CLASS_DELEGATE;
        return (Class<?>) lazy.getValue();
    }

    private final Method getMATERIAL_BYNAME_METHOD() {
        Lazy lazy = MATERIAL_BYNAME_METHOD_DELEGATE;
        return (Method) lazy.getValue();
    }

    private final Method getSET_TYPE_METHOD() {
        Lazy lazy = SET_TYPE_METHOD_DELEGATE;
        return (Method) lazy.getValue();
    }

    public static final boolean getAllowBedExplosion() {
        return INSTANCE.getALLOW_BED_EXPLOSION();
    }

    public static final ItemStack createItem(Material material, String materialName) {
        ItemStack item = new ItemStack(material);
        if (material == Material.AIR) {
            return item;
        }
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(materialName);
        item.setItemMeta(meta);
        return item;
    }

    public static final ItemStack createItem(Material material, String materialName, byte data) {
        ItemStack item = new ItemStack(material);
        if (material == Material.AIR) {
            return item;
        }
        if (materialName != null) {
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(materialName);
            item.setItemMeta(meta);
        }
        item.setDurability(data);
        return item;
    }

    public static final ItemStack createItem(Material material, String materialName, byte data, String... lore) {
        ItemStack item = createItem(material, materialName, data);
        if (lore.length != 0 && item.getType() != Material.AIR) {
            ItemMeta meta = item.getItemMeta();
            meta.setLore(ArraysKt.toList(lore));
            item.setItemMeta(meta);
        }
        return item;
    }

    public static final ItemStack createItem(Material material, String materialName, byte data, List<String> lore) {
        ItemStack item = createItem(material, materialName, data);
        if (!lore.isEmpty() && item.getType() != Material.AIR) {
            ItemMeta meta = item.getItemMeta();
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public static final boolean removeItems(Inventory inventory, ItemStack itemStack, int amount) {
        int remaining = amount;
        int size = inventory.getSize();
        for (int index = 0; index < size; index++) {
            ItemStack item = inventory.getItem(index);
            if (item != null && itemStack.getType() == item.getType()
                    && itemStack.getDurability() == item.getDurability()) {
                int amountLeft = item.getAmount() - remaining;
                if (amountLeft > 0) {
                    item.setAmount(amountLeft);
                    return true;
                }
                inventory.setItem(index, new ItemStack(Material.AIR));
                remaining = -amountLeft;
                if (remaining == 0) {
                    return true;
                }
            }
        }
        return remaining <= 0;
    }

    public static final ItemStack createPlayerSkull(String playerName) {
        ItemStack item = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
        ItemMeta meta = item.getItemMeta();
        Intrinsics.checkNotNull(meta, "null cannot be cast to non-null type org.bukkit.inventory.meta.SkullMeta");
        SkullMeta skullMeta = (SkullMeta) meta;
        if (!StrikePractice.getInstance().getConfiguration().getBoolean("disable-skull-owners")) {
            skullMeta.setOwner(ChatColor.stripColor(playerName));
        }
        skullMeta.setDisplayName(playerName);
        item.setItemMeta((ItemMeta) skullMeta);
        return item;
    }

    public static final String serializeItem(ItemStack item) {
        ItemStack otherItem = item;
        if (otherItem == null) {
            otherItem = new ItemStack(Material.AIR);
        }
        StringBuilder builder = new StringBuilder();
        String separator = "";
        Map enchantments = otherItem.getEnchantments();
        for (Entry entry : (Iterable<Entry>) (enchantments.entrySet())) {
            Enchantment key = (Enchantment) entry.getKey();
            Integer entryValue = (Integer) entry.getValue();
            builder.append(separator);
            StringBuilder enchantmentBuilder = builder.append(key.getName()).append("-");
            enchantmentBuilder.append(entryValue.intValue());
            separator = ";";
        }
        return !Intrinsics.areEqual(builder.toString(), "") ? "" + otherItem.getType()
                + 47 + otherItem.getDurability() + 47 + otherItem.getAmount() + 47 + builder
                : "" + otherItem.getType() + 47 + otherItem.getDurability() + 47 + otherItem.getAmount();
    }

    public static final ItemStack fromString(String serialized) {
        try {
            List entries;
            label90: {
                Intrinsics.checkNotNull(serialized);
                CharSequence charSequence = serialized;
                Regex regex = new Regex("/");
                int splitLimit = 0;
                List itemFields = regex.split(charSequence, splitLimit);
                if (!itemFields.isEmpty()) {
                    ListIterator listIterator = itemFields.listIterator(itemFields.size());
                    while (listIterator.hasPrevious()) {
                        String part = (String) listIterator.previous();
                        if (part.length() != 0) {
                            entries = CollectionsKt.take(itemFields, listIterator.nextIndex() + 1);
                            break label90;
                        }
                    }
                }
                entries = CollectionsKt.emptyList();
            }
            Collection elements = entries;
            Collection fieldList = elements;
            String[] parts = (String[]) fieldList.toArray(new String[0]);
            if (parts.length < 3) {
                return new ItemStack(Material.AIR);
            }
            ItemStack item = new ItemStack(Material.getMaterial(parts[0]));
            item.setDurability(Short.parseShort(parts[1]));
            item.setAmount(Integer.parseInt(parts[2]));
            if (parts.length > 3) {
                label76: {
                    CharSequence charSequence = parts[3];
                    Regex regex = new Regex(";");
                    int splitLimit = 0;
                    List var21List = regex.split(charSequence, splitLimit);
                    fieldList = var21List;
                    if (!var21List.isEmpty()) {
                        ListIterator listIterator = var21List.listIterator(var21List.size());
                        while (listIterator.hasPrevious()) {
                            String part = (String) listIterator.previous();
                            if (part.length() != 0) {
                                entries = CollectionsKt.take(fieldList, listIterator.nextIndex() + 1);
                                break label76;
                            }
                        }
                    }
                    entries = CollectionsKt.emptyList();
                }
                fieldList = entries;
                Collection fields = fieldList;
                String[] itemParts = (String[]) fields.toArray(new String[0]);
                int index = 0;
                for (int i = itemParts.length; index < i; index++) {
                    label62: {
                        String entry = itemParts[index];
                        CharSequence charSequence = entry;
                        Regex regex = new Regex("-");
                        int splitLimit = 0;
                        List enchantmentFields = regex.split(charSequence, splitLimit);
                        if (!enchantmentFields.isEmpty()) {
                            ListIterator listIterator = enchantmentFields.listIterator(enchantmentFields.size());
                            while (listIterator.hasPrevious()) {
                                String part = (String) listIterator.previous();
                                if (part.length() != 0) {
                                    entries = CollectionsKt.take(enchantmentFields, listIterator.nextIndex() + 1);
                                    break label62;
                                }
                            }
                        }
                        entries = CollectionsKt.emptyList();
                    }
                    Collection splitFields = entries;
                    Collection enchantmentPartsList = splitFields;
                    String[] enchantmentParts = (String[]) enchantmentPartsList.toArray(new String[0]);
                    item.addUnsafeEnchantment(Enchantment.getByName(enchantmentParts[0]),
                            Integer.parseInt(enchantmentParts[1]));
                }
            }
            return item;
        } catch (Exception failure) {
            if (SPDebugger.Companion.getDEBUG()) {
                failure.printStackTrace();
            }
            return new ItemStack(Material.AIR);
        }
    }

    public static final ItemStack[] getContents(Player p) {
        int index = 0;
        for (int i = p.getInventory().getSize(); index < i; index++) {
            if (p.getInventory().getItem(index) == null) {
                p.getInventory().setItem(index, new ItemStack(Material.AIR));
            }
        }
        ItemStack[] items = p.getInventory().getContents();
        return items;
    }

    public static final boolean isValid(ItemStack item) {
        if (item == null) {
            return false;
        }
        return VersionUtil.IS_13_PLUS ? !Intrinsics.areEqual(getItemTypeName(item), "AIR")
                : item.getType() != Material.AIR;
    }

    public static final ItemStack createItemOrNull(String itemName) {
        ItemStack item;
        try {
            Class<Material> type = Material.class;
            Field field = type.getField(itemName);
            Object rawMaterial = field.get(null);
            Intrinsics.checkNotNull(rawMaterial, "null cannot be cast to non-null type org.bukkit.Material");
            Material material = (Material) rawMaterial;
            item = new ItemStack(material);
        } catch (Exception failure) {
            if (SPDebugger.Companion.getDEBUG()) {
                SPDebugger.debug("Could not find item with material: " + itemName);
                failure.printStackTrace();
            }
            item = null;
        }
        return item;
    }

    public static final String getItemTypeName(ItemStack item) {
        Object itemType;
        try {
            itemType = INSTANCE.getGetItemTypeMethod().invoke(item);
        } catch (Exception failure) {
            if (SPDebugger.Companion.getDEBUG()) {
                failure.printStackTrace();
            }
            Material material;
            label18: {
                if (item != null) {
                    material = item.getType();
                    if (material != null) {
                        break label18;
                    }
                }
                material = Material.AIR;
            }
            itemType = material;
        }
        return itemType.toString();
    }

    public static final String getBlockTypeName(Block block) {
        Object blockType;
        try {
            blockType = INSTANCE.getGetBlockTypeMethod().invoke(block);
        } catch (Exception failure) {
            if (SPDebugger.Companion.getDEBUG()) {
                failure.printStackTrace();
            }
            Material material;
            label18: {
                if (block != null) {
                    material = block.getType();
                    if (material != null) {
                        break label18;
                    }
                }
                material = Material.AIR;
            }
            blockType = material;
        }
        return blockType.toString();
    }

    public static final void setType(ItemStack item, String material) {
        try {
            Method method = INSTANCE.getMATERIAL_BYNAME_METHOD();
            Object setter;
            if (method != null) {
                Object[] arguments = new Object[] {material, false};
                setter = (Method) method.invoke(null, arguments);
            } else {
                setter = null;
            }
            Object targetMaterial = setter;
            Method var6m = INSTANCE.getSET_TYPE_METHOD();
            if (var6m != null) {
                Object[] arguments = new Object[] {targetMaterial};
                var6m.invoke(item, arguments);
            }
        } catch (Throwable failure) {
            failure.printStackTrace();
        }
    }

    public static final boolean isValid(Block block) {
        if (!(block.getType() == Material.AIR && VersionUtil.IS_13_PLUS)) {
            return false;
        }

        String blockTypeName = getBlockTypeName(block);
        String actualType = blockTypeName;
        SPDebugger.trace("Block actual material name: " + actualType);
        String expectedType = blockTypeName;
        return !Intrinsics.areEqual(expectedType, "AIR");
    }

    public static final ItemStack itemOrAir(String itemName) {
        ItemStack itemOrNull = createItemOrNull(itemName);
        if (itemOrNull == null) {
            itemOrNull = new ItemStack(Material.AIR);
        }
        return itemOrNull;
    }

    public static final boolean isBed(Block block) {
        return block == null ? false : INSTANCE.isBed(getBlockTypeName(block));
    }

    public static final boolean isBed(ItemStack item) {
        return item == null ? false : INSTANCE.isBed(getItemTypeName(item));
    }

    private final boolean isBed(String materialName) {
        return Intrinsics.areEqual(materialName, "BED") || StringsKt.endsWith(materialName, "_BED", false);
    }

    public static final boolean removePlacedBed(Block block, Fight fight) {
        ItemStackUtil.WrappedBed wrappedBed = new ItemStackUtil.WrappedBed(block);
        if (wrappedBed.isValid()) {
            Block headPart = wrappedBed.getHeadPart();
            Block footPart = wrappedBed.getFootPart();
            if (fight.getBlockChangesMap().containsKey(headPart.getLocation())
                    || fight.getBlockChangesMap().containsKey(footPart.getLocation())
                    || headPart.hasMetadata("StrikePracticePlacedInFight")
                    || footPart.hasMetadata("StrikePracticePlacedInFight")) {
                headPart.setType(Material.AIR);
                footPart.setType(Material.AIR);
                return true;
            }
        }
        return false;
    }

    public static final class WrappedBed {
        public Block headPart;
        public Block footPart;

        public WrappedBed(Block block) {
            this.init(block);
        }

        public final Block getHeadPart() {
            if (this.headPart != null) {
                return this.headPart;
            }
            Intrinsics.throwUninitializedPropertyAccessException("headPart");
            return null;
        }

        public final void setHeadPart(Block headPart) {
            this.headPart = headPart;
        }

        public final Block getFootPart() {
            if (this.footPart != null) {
                return this.footPart;
            }
            Intrinsics.throwUninitializedPropertyAccessException("footPart");
            return null;
        }

        public final void setFootPart(Block footPart) {
            this.footPart = footPart;
        }

        private final void init(Block block) {
            if (VersionUtil.IS_13_PLUS) {
                Pair pair = BlockTools.getBedParts(block);
                if (pair == null) {
                    return;
                }
                Pair materialPair = pair;
                Object first = materialPair.getFirst();
                this.setHeadPart((Block) first);
                first = materialPair.getSecond();
                this.setFootPart((Block) first);
            } else {
                MaterialData materialData = block.getState().getData();
                if (!(materialData instanceof Bed)) {
                    return;
                }

                Block resolvedBlock;
                if (((Bed) materialData).isHeadOfBed()) {
                    resolvedBlock = block;
                } else {
                    resolvedBlock = block.getRelative(((Bed) materialData).getFacing());
                }
                this.setHeadPart(resolvedBlock);
                if (((Bed) materialData).isHeadOfBed()) {
                    resolvedBlock = block.getRelative(((Bed) materialData).getFacing().getOppositeFace());
                } else {
                    resolvedBlock = block;
                }
                this.setFootPart(resolvedBlock);
            }
        }

        public final boolean isValid() {
            return this.headPart != null && this.footPart != null;
        }
    }
}
