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
            String var1 =
                    StrikePractice.getInstance()
                            .getConfiguration()
                            .getString("automatic-events.brackets-kit");
            StrikePractice.getAPI().getKit(var1).getKitTypes().add(BattleKitType.BRACKETS);
        } catch (Exception var3) {
            Bukkit.getLogger()
                    .warning("Failed to add automatic-events.brackets-kit in event kit selector");
        }
        try {
            String var4 =
                    StrikePractice.getInstance()
                            .getConfiguration()
                            .getString("automatic-events.lms-kit");
            StrikePractice.getAPI().getKit(var4).getKitTypes().add(BattleKitType.LMS);
        } catch (Exception var2) {
            Bukkit.getLogger()
                    .warning("Failed to add automatic-events.lms-kit in event kit selector");
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player) {
            Player var2 = (Player) var1.getWhoClicked();
            if (var1.getInventory().getHolder() instanceof SimpleKitSelector.SelectorHolder
                    && var1.getView()
                            .getTitle()
                            .equals(
                                    CommonUtil.translateColors(
                                            StrikePractice.getInstance()
                                                    .getConfiguration()
                                                    .getString("inventory-title")))) {
                SimpleKitSelector.SelectorHolder var3 =
                        (SimpleKitSelector.SelectorHolder) var1.getInventory().getHolder();
                ItemStack var4 = var1.getCurrentItem();
                if (ItemStackUtil.isValid(var4)) {
                    Optional var5 =
                            StrikePractice.getAPI().getKits(var4).stream()
                                    .filter(var0 -> !var0.isElo())
                                    .findFirst();
                    if (var5.isPresent()) {
                        var3.getCallback().accept((BattleKit) var5.get());
                    } else {
                        var2.sendMessage(ChatColor.RED + "Something went wrong...");
                        var2.closeInventory();
                    }
                }
            }
        }
    }

    public static void openSelector(Player var0, BattleKitType var1, Consumer<BattleKit> var2) {
        openSelector(var0, var1, var2, null);
    }

    public static void openSelector(
            Player var0, BattleKitType var1, Consumer<BattleKit> var2, Predicate<BattleKit> var3) {
        StrikePractice var4 = StrikePractice.getInstance();
        SimpleKitSelector.SelectorHolder var5 = new SimpleKitSelector.SelectorHolder(var2);
        var4.practiceUtils.openKitSelector(var0, var5, var1, false, var3);
    }

    static class SelectorHolder implements InventoryHolder {
        private final Consumer<BattleKit> callback;

        public SelectorHolder(Consumer<BattleKit> var1) {
            this.callback = var1;
        }

        public Consumer<BattleKit> getCallback() {
            return this.callback;
        }

        public Inventory getInventory() {
            return null;
        }
    }
}
