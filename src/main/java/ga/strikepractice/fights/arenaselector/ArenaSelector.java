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

    public static void open(Player var0, BattleKit var1, Consumer<Arena> var2) {
        if (StrikePractice.getInstance().getConfiguration().getBoolean("modern-kit-guis")) {
            new ArenaSelectorMenu(var0, var1, var2).openAsync();
        } else {
            new ArenaSelector(var0, var1, var2);
        }
    }

    public ArenaSelector(Player var1, BattleKit var2, Consumer<Arena> var3) {
        this.callback = var3;
        try {
            if (inventoryTitle != null
                    && randomArenaIcon != null
                    && PermissionsManager.hasPermission(var1, Permission.MAP_SELECTOR)) {
                this.kit = var2;
                StrikePractice var4 = StrikePractice.getInstance();
                Set var5 = var4.getArenasManager().getArenasForKit(var1, var2);
                int var6 = var4.practiceUtils.roundInventorySize(var5.size() + 18);
                Inventory var7 = Bukkit.createInventory(this, var6, inventoryTitle);
                HashSet var8 = new HashSet(var5.size() / 3 + 5);
                for (Arena var10 : (Iterable<Arena>) (var5)) {
                    ItemStack var11 = var10.getIcon();
                    if (var11 == null) {
                        Bukkit.getLogger().warning("Invalid arena icon " + var10.getName());
                    } else {
                        var8.add(var11);
                    }
                }
                for (ItemStack var14 : (Iterable<ItemStack>) (var8)) {
                    var7.addItem(new ItemStack[] {var14});
                }
                var7.setItem(var7.getSize() - 5, randomArenaIcon);
                var1.openInventory(var7);
            } else {
                this.callback.accept(null);
            }
        } catch (Exception var12) {
            var12.printStackTrace();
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
