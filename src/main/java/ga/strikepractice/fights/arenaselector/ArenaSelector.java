package ga.strikepractice.fights.arenaselector;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.menu.impl.arenaselector.ArenaSelectorMenu;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

public class ArenaSelector implements InventoryHolder {
    public static String inventoryTitle;
    public static ItemStack randomArenaIcon;
    private final Consumer<Arena> callback;
    private BattleKit kit;

    public static void open(Player player, BattleKit kit, Consumer<Arena> consumer) {
        if (StrikePractice.getInstance().getConfiguration().getBoolean("modern-kit-guis")) {
            new ArenaSelectorMenu(player, kit, consumer).openAsync();
        } else {
            new ArenaSelector(player, kit, consumer);
        }
    }

    public ArenaSelector(Player player, BattleKit kit, Consumer<Arena> callback) {
        this.callback = callback;
        try {
            if (inventoryTitle != null && randomArenaIcon != null
                    && PermissionsManager.hasPermission(player, Permission.MAP_SELECTOR)) {
                this.kit = kit;
                StrikePractice plugin = StrikePractice.getInstance();
                Set<Arena> availableArenas = plugin.getArenasManager().getArenasForKit(player, kit);
                int inventorySize = plugin.practiceUtils.roundInventorySize(availableArenas.size() + 18);
                Inventory inventory = Bukkit.createInventory(this, inventorySize, inventoryTitle);
                HashSet<ItemStack> usedSlots = new HashSet<>(availableArenas.size() / 3 + 5);
                for (Arena arena : (Iterable<Arena>) (availableArenas)) {
                    ItemStack icon = arena.getIcon();
                    if (icon == null) {
                        Bukkit.getLogger().warning("Invalid arena icon " + arena.getName());
                    } else {
                        usedSlots.add(icon);
                    }
                }
                for (ItemStack item : (Iterable<ItemStack>) (usedSlots)) {
                    inventory.addItem(new ItemStack[] {item});
                }
                inventory.setItem(inventory.getSize() - 5, randomArenaIcon);
                player.openInventory(inventory);
            } else {
                this.callback.accept(null);
            }
        } catch (Exception failure) {
            failure.printStackTrace();
        }
    }

    public Consumer<Arena> getCallback() {
        return this.callback;
    }

    public BattleKit getKit() {
        return this.kit;
    }

    public Inventory getInventory() {
        return null;
    }
}
