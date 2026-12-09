package ga.strikepractice.tools;

import io.papermc.paper.scoreboard.numbers.NumberFormat;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scoreboard.Objective;

public class PlayerTools {
    public static ItemStack getOffHand(Player var0) {
        ItemStack var1 = var0.getInventory().getItemInOffHand();
        return var1.getType() == Material.AIR ? null : var0.getInventory().getItemInOffHand();
    }

    public static boolean isOnCooldown(Player var0, ItemStack var1) {
        return var0.hasCooldown(var1);
    }

    public static void removeScoreboardNumbers(Objective var0) {
        var0.numberFormat(NumberFormat.blank());
    }
}
