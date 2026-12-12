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

    public DifficultySelector(StrikePractice instance) {
        plugin = instance;
        title = CommonUtil.translateColors(instance.getConfiguration().getString("bot-difficulty.title"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        if (!(event.getInventory().getHolder() instanceof DifficultySelectorHolder
                && event.getView().getTitle().equals(title))) {
            return;
        }

        if (event.getClickedInventory() == null || event.getClickedInventory().equals(whoClicked.getInventory())) {
            return;
        }
        if (!ItemStackUtil.isValid(event.getCurrentItem())) {
            return;
        }

        event.setCancelled(true);
        DifficultySelectorHolder difficultySelectorHolder =
                (DifficultySelectorHolder) event.getInventory().getHolder();
        CitizensNPC.Difficulty difficulty = CitizensNPC.Difficulty.EASY;
        int size = event.getInventory().getSize();
        int offset = size == 27 ? 9 : (size == 45 ? 18 : size / 2);
        if (offset + 7 > 8) {
            offset = 0;
        }
        if (event.getSlot() == 3 + offset) {
            difficulty = CitizensNPC.Difficulty.NORMAL;
        } else if (event.getSlot() == 5 + offset) {
            difficulty = CitizensNPC.Difficulty.HARD;
        } else if (event.getSlot() == 7 + offset) {
            difficulty = CitizensNPC.Difficulty.HACKER;
        }
        difficultySelectorHolder.startWithDifficulty(difficulty);
        whoClicked.closeInventory();
    }

    public static void open(Player player, BotFight botFight) {
        if (plugin.getBotManager().isModernBotsEnabled()) {
            new DifficultySelectionMenu(player, botFight).openAsync();
        } else {
            int botDifficultyInventorySize = plugin.getConfiguration().getInt("bot-difficulty.inventory-size");
            Inventory inventory = Bukkit.createInventory(new DifficultySelectorHolder(botFight, player),
                    botDifficultyInventorySize, title);
            int[] indices = new int[] {1, 3, 5, 7};
            int offset = botDifficultyInventorySize == 27 ? 9 : (botDifficultyInventorySize == 45
                    ? 18 : botDifficultyInventorySize / 2);
            if (offset < 9) {
                offset = 0;
            }
            for (CitizensNPC.Difficulty difficulty : CitizensNPC.Difficulty.values()) {
                try {
                    inventory.setItem(indices[difficulty.ordinal()] + offset, difficulty.getIcon());
                } catch (ArrayIndexOutOfBoundsException ignored) {
                }
            }
            player.openInventory(inventory);
        }
    }
}
