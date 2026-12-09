package ga.strikepractice.npc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.BotFight;
import ga.strikepractice.menu.impl.difficulty.DifficultySelectionMenu;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

public class DifficultySelector implements Listener {

    private static StrikePractice plugin;

    private static String title;

    public DifficultySelector(StrikePractice var1) {
        plugin = var1;
        title =
                CommonUtil.translateColors(
                        var1.getConfiguration().getString("bot-difficulty.title"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player) {
            Player var2 = (Player) var1.getWhoClicked();
            if (var1.getInventory().getHolder() instanceof DifficultySelectorHolder
                    && var1.getView().getTitle().equals(title)) {
                if (var1.getClickedInventory() == null
                        || var1.getClickedInventory().equals(var2.getInventory())) {
                    return;
                }
                if (ItemStackUtil.isValid(var1.getCurrentItem())) {
                    var1.setCancelled(true);
                    DifficultySelectorHolder var3 =
                            (DifficultySelectorHolder) var1.getInventory().getHolder();
                    CitizensNPC.Difficulty var4 = CitizensNPC.Difficulty.EASY;
                    int var5 = var1.getInventory().getSize();
                    int var6 = var5 == 27 ? 9 : (var5 == 45 ? 18 : var5 / 2);
                    if (var6 + 7 > 8) {
                        var6 = 0;
                    }
                    if (var1.getSlot() == 3 + var6) {
                        var4 = CitizensNPC.Difficulty.NORMAL;
                    } else if (var1.getSlot() == 5 + var6) {
                        var4 = CitizensNPC.Difficulty.HARD;
                    } else if (var1.getSlot() == 7 + var6) {
                        var4 = CitizensNPC.Difficulty.HACKER;
                    }
                    var3.startWithDifficulty(var4);
                    var2.closeInventory();
                }
            }
        }
    }

    public static void open(Player var0, BotFight var1) {
        if (plugin.getBotManager().isModernBotsEnabled()) {
            new DifficultySelectionMenu(var0, var1).openAsync();
        } else {
            int var2 = plugin.getConfiguration().getInt("bot-difficulty.inventory-size");
            Inventory var3 =
                    Bukkit.createInventory(new DifficultySelectorHolder(var1, var0), var2, title);
            int[] var4 = new int[] {1, 3, 5, 7};
            int var5 = var2 == 27 ? 9 : (var2 == 45 ? 18 : var2 / 2);
            if (var5 < 9) {
                var5 = 0;
            }
            for (CitizensNPC.Difficulty var9 : CitizensNPC.Difficulty.values()) {
                try {
                    var3.setItem(var4[var9.ordinal()] + var5, var9.getIcon());
                } catch (ArrayIndexOutOfBoundsException var11) {
                }
            }
            var0.openInventory(var3);
        }
    }
}
