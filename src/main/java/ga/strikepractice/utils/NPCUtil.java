package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.MemoryNPCDataStore;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.Equipment.EquipmentSlot;
import net.citizensnpcs.api.trait.trait.Inventory;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;

import java.lang.reflect.Method;

public final class NPCUtil {
    private static final Method getAttackCooldownMethod;
    private static NPCRegistry customRegistry = null;

    public static boolean supportsModernCombat() {
        return VersionUtil.isOrOver(1, 21, 0) && getAttackCooldownMethod != null;
    }

    public static float getAttackCooldown(Player var0) {
        if (getAttackCooldownMethod == null) {
            throw new RuntimeException(
                    "Attack cooldown not supported on this server version, therefore bots can not run.");
        }
        try {
            return (Float) getAttackCooldownMethod.invoke(var0);
        } catch (Exception var2) {
            return 1.0F;
        }
    }

    public static NPCRegistry getNPCRegistry() {
        if (StrikePractice.getInstance().getConfiguration().getBoolean("disable-custom-registry")) {
            return CitizensAPI.getNPCRegistry();
        }
        if (customRegistry == null) {
            customRegistry = CitizensAPI.createAnonymousNPCRegistry(new MemoryNPCDataStore());
        }
        return customRegistry;
    }

    public static String getName(Player var0) {
        NPC var1 = getNPCRegistry().getNPC(var0);
        return var1 != null ? var1.getName() : var0.getName();
    }

    public static Player getPlayer(NPC var0) {
        return var0 != null && var0.getEntity() != null ? (Player) var0.getEntity() : null;
    }

    public static boolean consumeItem(NPC var0, ItemStack var1) {
        Player var2 = getPlayer(var0);
        if (var2 == null) {
            return false;
        }
        PlayerInventory var3 = var2.getInventory();
        for (ItemStack var7 : var3.getContents()) {
            if (var7 != null && var7.isSimilar(var1)) {
                int var8 = var7.getAmount();
                if (var8 > 1) {
                    var7.setAmount(var8 - 1);
                } else {
                    var3.removeItem(new ItemStack[] {var7});
                }
                return true;
            }
        }
        return false;
    }

    public static void equipKit(NPC var0, BattleKit var1) {
        Entity var2 = var0.getEntity();
        if (var2 instanceof LivingEntity) {
            if (var1 != null) {
                ((Inventory) var0.getOrAddTrait(Inventory.class)).setContents(var1.getInv());
                Equipment var3 = (Equipment) var0.getOrAddTrait(Equipment.class);
                var3.set(EquipmentSlot.HELMET, var1.getHelmet());
                var3.set(EquipmentSlot.CHESTPLATE, var1.getChestplate());
                var3.set(EquipmentSlot.LEGGINGS, var1.getLeggings());
                var3.set(EquipmentSlot.BOOTS, var1.getBoots());
                if (var1.getInv().length > 40) {
                    var3.set(EquipmentSlot.OFF_HAND, var1.getInv()[40]);
                }
                LivingEntity var4 = (LivingEntity) var2;
                for (PotionEffect var6 : var1.getPotions()) {
                    var6.apply(var4);
                }
                if (var1.isCombo()) {
                    var4.setMaximumNoDamageTicks(BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS);
                } else {
                    var4.setMaximumNoDamageTicks(
                            BattleKit.InventorySlotPair.DEFAULT_NO_DAMAGE_TICKS);
                }
            }
        }
    }

    public static void backOff(NPC var0) {
        Entity var1 = var0.getEntity();
        if (var1 != null) {
            Location var2 = var1.getLocation();
            var0.getNavigator()
                    .setStraightLineTarget(var2.add(var2.getDirection().normalize().multiply(-5)));
            if (var1 instanceof Player) {
                ((Player) var1).setSprinting(true);
            }
        }
    }

    static {
        Method var0;
        try {
            var0 = Player.class.getMethod("getAttackCooldown");
        } catch (NoSuchMethodException var2) {
            var0 = null;
        }
        getAttackCooldownMethod = var0;
    }
}
