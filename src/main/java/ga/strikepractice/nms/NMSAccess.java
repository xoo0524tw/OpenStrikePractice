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

    int getPing(Player var1);

    Object getChannel(Player var1);

    void sendJsonMessage(Player var1, String var2);

    void openSignEditor(Player var1, Location var2);

    SignUpdate getSignUpdate(Object var1);

    void breakBlockWithAnimation(Block var1, int var2);

    int getVersion(Player var1);

    void strikeLightning(Player var1, Location var2);

    String getLanguage(Player var1);

    void sendKnockback(Player var1, double var2, double var4, double var6);

    void clearArrows(Player var1);

    void moveEntity(Entity var1, float var2, float var3);

    default ItemStack getItemInOffHand(Player var1) {
        try {
            Method var2 = PlayerInventory.class.getMethod("getItemInOffHand");
            return (ItemStack) var2.invoke(var1.getInventory());
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException var3) {
            if (SPDebugger.getDEBUG()) {
                SPDebugger.debug("getItemInOffHand failed");
                var3.printStackTrace();
            }
            return null;
        }
    }

    default void setItemInOffHand(Player var1, ItemStack var2) {
        try {
            Method var3 = PlayerInventory.class.getMethod("setItemInOffHand", ItemStack.class);
            var3.invoke(var1.getInventory(), var2);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException var4) {
            if (SPDebugger.getDEBUG()) {
                SPDebugger.debug("setItemInOffHand failed");
                var4.printStackTrace();
            }
        }
    }

    default void playDamageParticles(Damage var1, Location var2) {
        if (var1.isCritical()) {
            for (int var3 = 0; var3 < StrikePractice.random.nextInt(5) + 10; var3++) {
                var2.getWorld().playEffect(var2, Effect.CRIT, 1);
            }
        }
        if (var1.isSharpness()) {
            for (int var4 = 0; var4 < StrikePractice.random.nextInt(5) + 10; var4++) {
                var2.getWorld().playEffect(var2, Effect.MAGIC_CRIT, 1);
            }
        }
    }
}
