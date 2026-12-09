package ga.strikepractice.menu.impl.arenaselector;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.menu.api.MenuSize;
import ga.strikepractice.menu.api.PaginatedMenu;
import ga.strikepractice.menu.api.StrikeAction;
import ga.strikepractice.menu.api.StrikeButton;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

public class ArenaSelectorMenu extends PaginatedMenu {

    private final BattleKit kit;

    private final Consumer<Arena> callback;

    public ArenaSelectorMenu(Player var1, BattleKit var2, Consumer<Arena> var3) {
        this(
                var1,
                var2,
                var3,
                StrikePractice.getInstance().getMenuManager().do_("arena/arena-selector.yml"));
    }

    private ArenaSelectorMenu(
            Player var1, BattleKit var2, Consumer<Arena> var3, FileConfiguration var4) {
        super(
                var1,
                var4.getString("general.title"),
                MenuSize.parse(var4.getString("general.rows")));
        this.kit = var2;
        this.callback = var3;
        if (!PermissionsManager.hasPermission(var1, Permission.MAP_SELECTOR)) {
            var3.accept(null);
        } else {
            for (String var6 :
                    var4.getConfigurationSection("general.base-buttons").getKeys(false)) {
                this.loadButton(var4.getConfigurationSection("general.base-buttons." + var6));
            }
            Set var10 = this.getPlugin().getArenasManager().getArenasForKit(var1, var2);
            HashSet var11 = new HashSet(var10.size() / 3 + 5);
            for (Arena var8 : (Iterable<Arena>) (var10)) {
                ItemStack var9 = var8.getIcon();
                if (!var11.contains(var9)) {
                    var11.add(var9);
                    this.addButton(
                            new StrikeButton(
                                    var9,
                                    new StrikeAction(
                                            () -> {
                                                Arena var5 = null;
                                                for (Arena var7 :
                                                        this.getPlugin()
                                                                .getArenasManager()
                                                                .getArenasForKit(var1, var2)) {
                                                    ItemStack var8x = var7.getIcon();
                                                    String var9x =
                                                            var8x.getItemMeta().getDisplayName();
                                                    if (var9x.equals(
                                                                    var9.getItemMeta()
                                                                            .getDisplayName())
                                                            && var9.getType() == var8x.getType()
                                                            && var9.getDurability()
                                                                    == var8x.getDurability()) {
                                                        var5 = var7;
                                                        break;
                                                    }
                                                }
                                                if (var5 == null) {
                                                    var5 =
                                                            this.getPlugin()
                                                                    .getArenasManager()
                                                                    .getRandomArenaForKit(
                                                                            var1, var2);
                                                }
                                                var3.accept(var5);
                                            })));
                }
            }
        }
    }

    @Override
    public StrikeAction deserializeAction(String var1, String var2, ClickType... var3) {
        return "RANDOM".equals(var1)
                ? new StrikeAction(
                        () -> {
                            Arena var1x =
                                    this.getPlugin()
                                            .getArenasManager()
                                            .getRandomArenaForKit(this.getPlayer(), this.kit);
                            this.callback.accept(var1x);
                        })
                : super.deserializeAction(var1, var2, var3);
    }
}
