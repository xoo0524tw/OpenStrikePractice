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

    private static final Lazy getItemTypeMethodDelegate =
            LazyKt.lazy(
                    () -> {
                        try {
                            return ItemStack.class.getMethod("getType");
                        } catch (NoSuchMethodException e) {
                            throw new RuntimeException(e);
                        }
                    });

    private static final Lazy getBlockTypeMethodDelegate =
            LazyKt.lazy(
                    () -> {
                        try {
                            return Block.class.getMethod("getType");
                        } catch (NoSuchMethodException e) {
                            throw new RuntimeException(e);
                        }
                    });

    private static final Lazy ALLOW_BED_EXPLOSION_DELEGATE =
            LazyKt.lazy(() -> StrikePractice.getInstance().getArenaResetSystem().isUseFawe());

    private static final Lazy MATERIAL_CLASS_DELEGATE =
            LazyKt.lazy(
                    () -> {
                        try {
                            return Class.forName("org.bukkit.Material");
                        } catch (Throwable var3) {
                            var3.printStackTrace();
                            return null;
                        }
                    });

    private static final Lazy MATERIAL_BYNAME_METHOD_DELEGATE =
            LazyKt.lazy(
                    () -> {
                        try {
                            Class<?> var10000 = INSTANCE.getMATERIAL_CLASS();
                            return var10000 != null
                                    ? var10000.getMethod("getMaterial", String.class, boolean.class)
                                    : null;
                        } catch (Throwable var3) {
                            var3.printStackTrace();
                            return null;
                        }
                    });

    private static final Lazy SET_TYPE_METHOD_DELEGATE =
            LazyKt.lazy(
                    () -> {
                        try {
                            Class<?> var10000 = INSTANCE.getMATERIAL_CLASS();
                            return var10000 != null
                                    ? ItemStack.class.getMethod("setType", var10000)
                                    : null;
                        } catch (Throwable var6) {
                            var6.printStackTrace();
                            return null;
                        }
                    });

    private ItemStackUtil() {}

    private final Method getGetItemTypeMethod() {
        Lazy var1 = getItemTypeMethodDelegate;
        return (Method) var1.getValue();
    }

    private final Method getGetBlockTypeMethod() {
        Lazy var1 = getBlockTypeMethodDelegate;
        return (Method) var1.getValue();
    }

    public final boolean getALLOW_BED_EXPLOSION() {
        Lazy var1 = ALLOW_BED_EXPLOSION_DELEGATE;
        return (Boolean) var1.getValue();
    }

    private final Class<?> getMATERIAL_CLASS() {
        Lazy var1 = MATERIAL_CLASS_DELEGATE;
        return (Class<?>) var1.getValue();
    }

    private final Method getMATERIAL_BYNAME_METHOD() {
        Lazy var1 = MATERIAL_BYNAME_METHOD_DELEGATE;
        return (Method) var1.getValue();
    }

    private final Method getSET_TYPE_METHOD() {
        Lazy var1 = SET_TYPE_METHOD_DELEGATE;
        return (Method) var1.getValue();
    }

    public static final boolean getAllowBedExplosion() {
        return INSTANCE.getALLOW_BED_EXPLOSION();
    }

    public static final ItemStack createItem(Material material, String var1) {
        ItemStack var2 = new ItemStack(material);
        if (material == Material.AIR) {
            return var2;
        }
        ItemMeta var3 = var2.getItemMeta();
        var3.setDisplayName(var1);
        var2.setItemMeta(var3);
        return var2;
    }

    public static final ItemStack createItem(Material material, String var1, byte var2) {
        ItemStack var3 = new ItemStack(material);
        if (material == Material.AIR) {
            return var3;
        }
        if (var1 != null) {
            ItemMeta var4 = var3.getItemMeta();
            var4.setDisplayName(var1);
            var3.setItemMeta(var4);
        }
        var3.setDurability(var2);
        return var3;
    }

    public static final ItemStack createItem(
            Material material, String var1, byte var2, String... lore) {
        ItemStack var4 = createItem(material, var1, var2);
        if (lore.length != 0 && var4.getType() != Material.AIR) {
            ItemMeta var5 = var4.getItemMeta();
            var5.setLore(ArraysKt.toList(lore));
            var4.setItemMeta(var5);
        }
        return var4;
    }

    public static final ItemStack createItem(
            Material material, String var1, byte var2, List<String> lore) {
        ItemStack var4 = createItem(material, var1, var2);
        if (!lore.isEmpty() && var4.getType() != Material.AIR) {
            ItemMeta var5 = var4.getItemMeta();
            var5.setLore(lore);
            var4.setItemMeta(var5);
        }
        return var4;
    }

    public static final boolean removeItems(Inventory inventory, ItemStack itemStack, int var2) {
        int var3 = var2;
        int var4 = inventory.getSize();
        for (int var5 = 0; var5 < var4; var5++) {
            ItemStack var6 = inventory.getItem(var5);
            if (var6 != null
                    && itemStack.getType() == var6.getType()
                    && itemStack.getDurability() == var6.getDurability()) {
                int var7 = var6.getAmount() - var3;
                if (var7 > 0) {
                    var6.setAmount(var7);
                    return true;
                }
                inventory.setItem(var5, new ItemStack(Material.AIR));
                var3 = -var7;
                if (var3 == 0) {
                    return true;
                }
            }
        }
        return var3 <= 0;
    }

    public static final ItemStack createPlayerSkull(String var0) {
        ItemStack var1 = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
        ItemMeta var10000 = var1.getItemMeta();
        Intrinsics.checkNotNull(
                var10000,
                "null cannot be cast to non-null type org.bukkit.inventory.meta.SkullMeta");
        SkullMeta var2 = (SkullMeta) var10000;
        if (!StrikePractice.getInstance().getConfiguration().getBoolean("disable-skull-owners")) {
            var2.setOwner(ChatColor.stripColor(var0));
        }
        var2.setDisplayName(var0);
        var1.setItemMeta((ItemMeta) var2);
        return var1;
    }

    public static final String serializeItem(ItemStack var0) {
        ItemStack var1 = var0;
        if (var1 == null) {
            var1 = new ItemStack(Material.AIR);
        }
        StringBuilder var2 = new StringBuilder();
        String var3 = "";
        Map var10000 = var1.getEnchantments();
        for (Entry var5 : (Iterable<Entry>) (var10000.entrySet())) {
            Enchantment var6 = (Enchantment) var5.getKey();
            Integer var7 = (Integer) var5.getValue();
            var2.append(var3);
            StringBuilder var8 = var2.append(var6.getName()).append("-");
            var8.append(var7.intValue());
            var3 = ";";
        }
        return !Intrinsics.areEqual(var2.toString(), "")
                ? ""
                        + var1.getType()
                        + 47
                        + var1.getDurability()
                        + 47
                        + var1.getAmount()
                        + 47
                        + var2
                : "" + var1.getType() + 47 + var1.getDurability() + 47 + var1.getAmount();
    }

    public static final ItemStack fromString(String var0) {
        try {
            List var10000;
            label90:
            {
                Intrinsics.checkNotNull(var0);
                CharSequence var2 = var0;
                Regex var3 = new Regex("/");
                int var4 = 0;
                List var14 = var3.split(var2, var4);
                if (!var14.isEmpty()) {
                    ListIterator var20 = var14.listIterator(var14.size());
                    while (var20.hasPrevious()) {
                        String var5 = (String) var20.previous();
                        if (var5.length() != 0) {
                            var10000 = CollectionsKt.take(var14, var20.nextIndex() + 1);
                            break label90;
                        }
                    }
                }
                var10000 = CollectionsKt.emptyList();
            }
            Collection var15 = var10000;
            Collection var21 = var15;
            String[] var1 = (String[]) var21.toArray(new String[0]);
            if (var1.length < 3) {
                return new ItemStack(Material.AIR);
            }
            ItemStack var16 = new ItemStack(Material.getMaterial(var1[0]));
            var16.setDurability(Short.parseShort(var1[1]));
            var16.setAmount(Integer.parseInt(var1[2]));
            if (var1.length > 3) {
                label76:
                {
                    CharSequence var22 = var1[3];
                    Regex var26 = new Regex(";");
                    int var30 = 0;
                    List var21List = var26.split(var22, var30);
                    var21 = var21List;
                    if (!var21List.isEmpty()) {
                        ListIterator var31 = var21List.listIterator(var21List.size());
                        while (var31.hasPrevious()) {
                            String var7 = (String) var31.previous();
                            if (var7.length() != 0) {
                                var10000 = CollectionsKt.take(var21, var31.nextIndex() + 1);
                                break label76;
                            }
                        }
                    }
                    var10000 = CollectionsKt.emptyList();
                }
                var21 = var10000;
                Collection var32 = var21;
                String[] var19 = (String[]) var32.toArray(new String[0]);
                int var25 = 0;
                for (int var29 = var19.length; var25 < var29; var25++) {
                    label62:
                    {
                        String var33 = var19[var25];
                        CharSequence var35 = var33;
                        Regex var9 = new Regex("-");
                        int var10 = 0;
                        List var36 = var9.split(var35, var10);
                        if (!var36.isEmpty()) {
                            ListIterator var40 = var36.listIterator(var36.size());
                            while (var40.hasPrevious()) {
                                String var11 = (String) var40.previous();
                                if (var11.length() != 0) {
                                    var10000 = CollectionsKt.take(var36, var40.nextIndex() + 1);
                                    break label62;
                                }
                            }
                        }
                        var10000 = CollectionsKt.emptyList();
                    }
                    Collection var37 = var10000;
                    Collection var41 = var37;
                    String[] var34 = (String[]) var41.toArray(new String[0]);
                    var16.addUnsafeEnchantment(
                            Enchantment.getByName(var34[0]), Integer.parseInt(var34[1]));
                }
            }
            return var16;
        } catch (Exception var13) {
            if (SPDebugger.Companion.getDEBUG()) {
                var13.printStackTrace();
            }
            return new ItemStack(Material.AIR);
        }
    }

    public static final ItemStack[] getContents(Player p) {
        int var1 = 0;
        for (int var2 = p.getInventory().getSize(); var1 < var2; var1++) {
            if (p.getInventory().getItem(var1) == null) {
                p.getInventory().setItem(var1, new ItemStack(Material.AIR));
            }
        }
        ItemStack[] var10000 = p.getInventory().getContents();
        return var10000;
    }

    public static final boolean isValid(ItemStack var0) {
        if (var0 == null) {
            return false;
        } else {
            return VersionUtil.IS_13_PLUS
                    ? !Intrinsics.areEqual(getItemTypeName(var0), "AIR")
                    : var0.getType() != Material.AIR;
        }
    }

    public static final ItemStack createItemOrNull(String itemName) {
        ItemStack var1;
        try {
            Class<Material> var10 = Material.class;
            Field var2 = var10.getField(itemName);
            Object var12 = var2.get(null);
            Intrinsics.checkNotNull(
                    var12, "null cannot be cast to non-null type org.bukkit.Material");
            Material var11 = (Material) var12;
            var1 = new ItemStack(var11);
        } catch (Exception var9) {
            if (SPDebugger.Companion.getDEBUG()) {
                SPDebugger.debug("Could not find item with material: " + itemName);
                var9.printStackTrace();
            }
            var1 = null;
        }
        return var1;
    }

    public static final String getItemTypeName(ItemStack var0) {
        Object var1;
        try {
            var1 = INSTANCE.getGetItemTypeMethod().invoke(var0);
        } catch (Exception var3) {
            if (SPDebugger.Companion.getDEBUG()) {
                var3.printStackTrace();
            }
            Material var10000;
            label18:
            {
                if (var0 != null) {
                    var10000 = var0.getType();
                    if (var10000 != null) {
                        break label18;
                    }
                }
                var10000 = Material.AIR;
            }
            var1 = var10000;
        }
        return var1.toString();
    }

    public static final String getBlockTypeName(Block var0) {
        Object var1;
        try {
            var1 = INSTANCE.getGetBlockTypeMethod().invoke(var0);
        } catch (Exception var3) {
            if (SPDebugger.Companion.getDEBUG()) {
                var3.printStackTrace();
            }
            Material var10000;
            label18:
            {
                if (var0 != null) {
                    var10000 = var0.getType();
                    if (var10000 != null) {
                        break label18;
                    }
                }
                var10000 = Material.AIR;
            }
            var1 = var10000;
        }
        return var1.toString();
    }

    public static final void setType(ItemStack item, String material) {
        try {
            Method var10000 = INSTANCE.getMATERIAL_BYNAME_METHOD();
            Object var6;
            if (var10000 != null) {
                Object[] var3 = new Object[] {material, false};
                var6 = (Method) var10000.invoke(null, var3);
            } else {
                var6 = null;
            }
            Object var2 = var6;
            Method var6m = INSTANCE.getSET_TYPE_METHOD();
            if (var6m != null) {
                Object[] var5 = new Object[] {var2};
                var6m.invoke(item, var5);
            }
        } catch (Throwable var4) {
            var4.printStackTrace();
        }
    }

    public static final boolean isValid(Block block) {
        if (block.getType() == Material.AIR && VersionUtil.IS_13_PLUS) {
            String var2 = getBlockTypeName(block);
            String var3 = var2;
            SPDebugger.trace("Block actual material name: " + var3);
            String var1 = var2;
            return !Intrinsics.areEqual(var1, "AIR");
        } else {
            return false;
        }
    }

    public static final ItemStack itemOrAir(String itemName) {
        ItemStack var10000 = createItemOrNull(itemName);
        if (var10000 == null) {
            var10000 = new ItemStack(Material.AIR);
        }
        return var10000;
    }

    public static final boolean isBed(Block var0) {
        return var0 == null ? false : INSTANCE.isBed(getBlockTypeName(var0));
    }

    public static final boolean isBed(ItemStack var0) {
        return var0 == null ? false : INSTANCE.isBed(getItemTypeName(var0));
    }

    private final boolean isBed(String var1) {
        return Intrinsics.areEqual(var1, "BED") || StringsKt.endsWith(var1, "_BED", false);
    }

    public static final boolean removePlacedBed(Block block, Fight fight) {
        ItemStackUtil.WrappedBed var2 = new ItemStackUtil.WrappedBed(block);
        if (var2.isValid()) {
            Block var3 = var2.getHeadPart();
            Block var4 = var2.getFootPart();
            if (fight.getBlockChangesMap().containsKey(var3.getLocation())
                    || fight.getBlockChangesMap().containsKey(var4.getLocation())
                    || var3.hasMetadata("StrikePracticePlacedInFight")
                    || var4.hasMetadata("StrikePracticePlacedInFight")) {
                var3.setType(Material.AIR);
                var4.setType(Material.AIR);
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

        public final void setHeadPart(Block var1) {
            this.headPart = var1;
        }

        public final Block getFootPart() {
            if (this.footPart != null) {
                return this.footPart;
            }
            Intrinsics.throwUninitializedPropertyAccessException("footPart");
            return null;
        }

        public final void setFootPart(Block var1) {
            this.footPart = var1;
        }

        private final void init(Block var1) {
            if (VersionUtil.IS_13_PLUS) {
                Pair var10000 = BlockTools.getBedParts(var1);
                if (var10000 == null) {
                    return;
                }
                Pair var2 = var10000;
                Object var10001 = var2.getFirst();
                this.setHeadPart((Block) var10001);
                var10001 = var2.getSecond();
                this.setFootPart((Block) var10001);
            } else {
                MaterialData var3 = var1.getState().getData();
                if (var3 instanceof Bed) {
                    Block var5;
                    if (((Bed) var3).isHeadOfBed()) {
                        var5 = var1;
                    } else {
                        var5 = var1.getRelative(((Bed) var3).getFacing());
                    }
                    this.setHeadPart(var5);
                    if (((Bed) var3).isHeadOfBed()) {
                        var5 = var1.getRelative(((Bed) var3).getFacing().getOppositeFace());
                    } else {
                        var5 = var1;
                    }
                    this.setFootPart(var5);
                }
            }
        }

        public final boolean isValid() {
            return this.headPart != null && this.footPart != null;
        }
    }
}
