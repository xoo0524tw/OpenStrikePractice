package ga.strikepractice.nms;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.matchrecorder.Damage;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.signgui.SignUpdate;

import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public interface NMSAccess {
    int getPing(Player player);

    Object getChannel(Player player);

    void sendJsonMessage(Player player, String json);

    void openSignEditor(Player player, Location location);

    SignUpdate getSignUpdate(Object packet);

    void breakBlockWithAnimation(Block block, int progress);

    int getVersion(Player player);

    void strikeLightning(Player player, Location location);

    String getLanguage(Player player);

    void sendKnockback(Player player, double x, double y, double z);

    void clearArrows(Player player);

    void moveEntity(Entity entity, float yaw, float pitch);

    default ItemStack getItemInOffHand(Player player) {
        try {
            Method method = PlayerInventory.class.getMethod("getItemInOffHand");
            return (ItemStack) method.invoke(player.getInventory());
        } catch (NoSuchMethodException | IllegalAccessException
                | InvocationTargetException reflectiveOperationException) {
            if (SPDebugger.getDEBUG()) {
                SPDebugger.debug("getItemInOffHand failed");
                reflectiveOperationException.printStackTrace();
            }
            return null;
        }
    }

    default void setItemInOffHand(Player player, ItemStack item) {
        try {
            Method method = PlayerInventory.class.getMethod("setItemInOffHand", ItemStack.class);
            method.invoke(player.getInventory(), item);
        } catch (NoSuchMethodException | IllegalAccessException
                | InvocationTargetException reflectiveOperationException) {
            if (SPDebugger.getDEBUG()) {
                SPDebugger.debug("setItemInOffHand failed");
                reflectiveOperationException.printStackTrace();
            }
        }
    }

    default void playDamageParticles(Damage damage, Location location) {
        if (damage.isCritical()) {
            for (int index = 0; index < StrikePractice.random.nextInt(5) + 10; index++) {
                location.getWorld().playEffect(location, Effect.CRIT, 1);
            }
        }
        if (!damage.isSharpness()) {
            return;
        }

        for (int index = 0; index < StrikePractice.random.nextInt(5) + 10; index++) {
            location.getWorld().playEffect(location, Effect.MAGIC_CRIT, 1);
        }
    }
}
