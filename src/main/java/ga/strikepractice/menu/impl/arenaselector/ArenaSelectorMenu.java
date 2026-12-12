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

    public ArenaSelectorMenu(Player player, BattleKit kit, Consumer<Arena> consumer) {
        this(player, kit, consumer, StrikePractice.getInstance().getMenuManager().do_("arena/arena-selector.yml"));
    }

    private ArenaSelectorMenu(Player player, BattleKit kit, Consumer<Arena> callback, FileConfiguration config) {
        super(player, config.getString("general.title"), MenuSize.parse(config.getString("general.rows")));
        this.kit = kit;
        this.callback = callback;
        if (!PermissionsManager.hasPermission(player, Permission.MAP_SELECTOR)) {
            callback.accept(null);
        } else {
            for (String key : config.getConfigurationSection("general.base-buttons").getKeys(false)) {
                this.loadButton(config.getConfigurationSection("general.base-buttons." + key));
            }
            Set<Arena> members = this.getPlugin().getArenasManager().getArenasForKit(player, kit);
            HashSet<ItemStack> usedSlots = new HashSet<>(members.size() / 3 + 5);
            for (Arena arena : (Iterable<Arena>) (members)) {
                ItemStack icon = arena.getIcon();
                if (!usedSlots.contains(icon)) {
                    usedSlots.add(icon);
                    this.addButton(new StrikeButton(icon, new StrikeAction(() -> {
                        Arena otherArena = null;
                        for (Arena currentArena : this.getPlugin().getArenasManager()
                                .getArenasForKit(player, kit)) {
                            ItemStack kitIcon = currentArena.getIcon();
                            String displayName = kitIcon.getItemMeta().getDisplayName();
                            if (displayName.equals(icon.getItemMeta()
                                    .getDisplayName()) && icon.getType() == kitIcon.getType()
                                    && icon.getDurability() == kitIcon.getDurability()) {
                                otherArena = currentArena;
                                break;
                            }
                        }
                        if (otherArena == null) {
                            otherArena = this.getPlugin().getArenasManager().getRandomArenaForKit(player, kit);
                        }
                        callback.accept(otherArena);
                    })));
                }
            }
        }
    }

    @Override
    public StrikeAction deserializeAction(String actionName, String actionData, ClickType... clickType) {
        return "RANDOM".equals(actionName) ? new StrikeAction(() -> {
            Arena arena = this.getPlugin().getArenasManager().getRandomArenaForKit(this.getPlayer(), this.kit);
            this.callback.accept(arena);
        })
        : super.deserializeAction(actionName, actionData, clickType);
    }
}
