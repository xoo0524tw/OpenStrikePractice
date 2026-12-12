package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class SimpleKitSelector implements Listener {
    public SimpleKitSelector() {
        this.registerEventKits();
    }

    private void registerEventKits() {
        try {
            String automaticEventsBracketsKit = StrikePractice.getInstance()
                    .getConfiguration().getString("automatic-events.brackets-kit");
            StrikePractice.getAPI().getKit(automaticEventsBracketsKit).getKitTypes().add(BattleKitType.BRACKETS);
        } catch (Exception ignored) {
            Bukkit.getLogger().warning("Failed to add automatic-events.brackets-kit in event kit selector");
        }
        try {
            String automaticEventsLmsKit = StrikePractice.getInstance().getConfiguration()
                    .getString("automatic-events.lms-kit");
            StrikePractice.getAPI().getKit(automaticEventsLmsKit).getKitTypes().add(BattleKitType.LMS);
        } catch (Exception ignored) {
            Bukkit.getLogger().warning("Failed to add automatic-events.lms-kit in event kit selector");
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        if (!(event.getInventory().getHolder() instanceof SimpleKitSelector.SelectorHolder && event.getView()
                .getTitle().equals(CommonUtil.translateColors(StrikePractice.getInstance()
                .getConfiguration().getString("inventory-title"))))) {
            return;
        }

        SimpleKitSelector.SelectorHolder selectorHolder =
                (SimpleKitSelector.SelectorHolder) event.getInventory().getHolder();
        ItemStack clickedItem = event.getCurrentItem();
        if (!ItemStackUtil.isValid(clickedItem)) {
            return;
        }

        Optional<BattleKit> matchingKit = StrikePractice.getAPI().getKits(clickedItem).stream()
                .filter(kit -> !kit.isElo()).findFirst();
        if (matchingKit.isPresent()) {
            selectorHolder.getCallback().accept(matchingKit.get());
        } else {
            whoClicked.sendMessage(ChatColor.RED + "Something went wrong...");
            whoClicked.closeInventory();
        }
    }

    public static void openSelector(Player player, BattleKitType battleKitType, Consumer<BattleKit> consumer) {
        openSelector(player, battleKitType, consumer, null);
    }

    public static void openSelector(Player player, BattleKitType battleKitType,
            Consumer<BattleKit> consumer, Predicate<BattleKit> predicate) {
        StrikePractice plugin = StrikePractice.getInstance();
        SimpleKitSelector.SelectorHolder selectorHolder = new SimpleKitSelector.SelectorHolder(consumer);
        plugin.practiceUtils.openKitSelector(player, selectorHolder, battleKitType, false, predicate);
    }

    static class SelectorHolder implements InventoryHolder {
        private final Consumer<BattleKit> callback;

        public SelectorHolder(Consumer<BattleKit> callback) {
            this.callback = callback;
        }

        public Consumer<BattleKit> getCallback() {
            return this.callback;
        }

        public Inventory getInventory() {
            return null;
        }
    }
}
