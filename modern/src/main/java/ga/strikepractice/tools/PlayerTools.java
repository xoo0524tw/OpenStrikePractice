package ga.strikepractice.tools;

import io.papermc.paper.scoreboard.numbers.NumberFormat;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scoreboard.Objective;

public class PlayerTools {
    public static ItemStack getOffHand(Player player) {
        ItemStack itemInOffHand = player.getInventory().getItemInOffHand();
        return itemInOffHand.getType() == Material.AIR ? null : player.getInventory().getItemInOffHand();
    }

    public static boolean isOnCooldown(Player player, ItemStack item) {
        return player.hasCooldown(item);
    }

    public static void removeScoreboardNumbers(Objective objective) {
        objective.numberFormat(NumberFormat.blank());
    }
}
