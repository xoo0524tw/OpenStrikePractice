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

    public static float getAttackCooldown(Player player) {
        if (getAttackCooldownMethod == null) {
            throw new RuntimeException(
                    "Attack cooldown not supported on this server version, therefore bots can not run.");
        }
        try {
            return (Float) getAttackCooldownMethod.invoke(player);
        } catch (Exception ignored) {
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

    public static String getName(Player player) {
        NPC npc = getNPCRegistry().getNPC(player);
        return npc != null ? npc.getName() : player.getName();
    }

    public static Player getPlayer(NPC npc) {
        return npc != null && npc.getEntity() != null ? (Player) npc.getEntity() : null;
    }

    public static boolean consumeItem(NPC npc, ItemStack item) {
        Player player = getPlayer(npc);
        if (player == null) {
            return false;
        }
        PlayerInventory inventory = player.getInventory();
        for (ItemStack currentItem : inventory.getContents()) {
            if (currentItem != null && currentItem.isSimilar(item)) {
                int amount = currentItem.getAmount();
                if (amount > 1) {
                    currentItem.setAmount(amount - 1);
                } else {
                    inventory.removeItem(new ItemStack[] {currentItem});
                }
                return true;
            }
        }
        return false;
    }

    public static void equipKit(NPC npc, BattleKit kit) {
        Entity entity = npc.getEntity();
        if (!(entity instanceof LivingEntity)) {
            return;
        }

        if (kit == null) {
            return;
        }

        ((Inventory) npc.getOrAddTrait(Inventory.class)).setContents(kit.getInv());
        Equipment equipment = (Equipment) npc.getOrAddTrait(Equipment.class);
        equipment.set(EquipmentSlot.HELMET, kit.getHelmet());
        equipment.set(EquipmentSlot.CHESTPLATE, kit.getChestplate());
        equipment.set(EquipmentSlot.LEGGINGS, kit.getLeggings());
        equipment.set(EquipmentSlot.BOOTS, kit.getBoots());
        if (kit.getInv().length > 40) {
            equipment.set(EquipmentSlot.OFF_HAND, kit.getInv()[40]);
        }
        LivingEntity livingEntity = (LivingEntity) entity;
        for (PotionEffect potionEffect : kit.getPotions()) {
            potionEffect.apply(livingEntity);
        }
        if (kit.isCombo()) {
            livingEntity.setMaximumNoDamageTicks(BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS);
        } else {
            livingEntity.setMaximumNoDamageTicks(BattleKit.InventorySlotPair.DEFAULT_NO_DAMAGE_TICKS);
        }
    }

    public static void backOff(NPC npc) {
        Entity entity = npc.getEntity();
        if (entity == null) {
            return;
        }

        Location location = entity.getLocation();
        npc.getNavigator().setStraightLineTarget(location.add(location.getDirection().normalize().multiply(-5)));
        if (entity instanceof Player) {
            ((Player) entity).setSprinting(true);
        }
    }

    static {
        Method attackCooldownMethod;
        try {
            attackCooldownMethod = Player.class.getMethod("getAttackCooldown");
        } catch (NoSuchMethodException ignored) {
            attackCooldownMethod = null;
        }
        getAttackCooldownMethod = attackCooldownMethod;
    }
}
