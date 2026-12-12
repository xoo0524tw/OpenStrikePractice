package ga.strikepractice.menu.impl.duel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.menu.api.MenuSize;
import ga.strikepractice.menu.api.PaginatedMenu;
import ga.strikepractice.menu.api.StrikeAction;
import ga.strikepractice.menu.api.StrikeButton;
import ga.strikepractice.menu.api.TextResolver;
import ga.strikepractice.menu.impl.duel.actions.DuelAction;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class DuelArenaMenu extends PaginatedMenu {
    private final int rounds;
    private final Player target;
    private final BattleKit kit;
    private final FileConfiguration config;

    private final List<ItemStack> arenaIcons = new ArrayList<>();

    public DuelArenaMenu(Player challenger, Player opponent, int bestOf, BattleKit kit) {
        this(challenger, opponent, bestOf, kit,
                StrikePractice.getInstance().getMenuManager().do_("duel/arena-selector.yml"));
    }

    private DuelArenaMenu(Player player, Player target, int rounds, BattleKit kit, FileConfiguration config) {
        super(player, config.getString("general.title"), MenuSize.parse(config.getString("general.rows")));
        this.rounds = rounds;
        this.target = target;
        this.kit = kit;
        this.config = config;
        for (String key : config.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(config.getConfigurationSection("general.base-buttons." + key));
        }
        for (Arena arena : this.getPlugin().getArenasManager().getArenasForKit(this.getPlayer(), this.kit)) {
            this.addButton(this.createArenaButton(arena));
        }
        this.arenaIcons.clear();
    }

    private StrikeButton createArenaButton(Arena arena) {
        ItemStack icon = arena.getIcon().clone();
        for (ItemStack item : this.arenaIcons) {
            if (icon.isSimilar(item)) {
                return null;
            }
        }
        this.arenaIcons.add(icon);
        ItemMeta meta = icon.getItemMeta();
        TextResolver textResolver = new TextResolver();
        textResolver.replace("<arena_name>", arena.getName());
        if (meta != null) {
            meta.setLore(textResolver.resolveList(this.config.getStringList("kits.lore")));
            icon.setItemMeta(meta);
        }
        return new StrikeButton(icon,
                this.deserializeActions(this.config.getConfigurationSection("arenas.actions"), textResolver));
    }

    @Override
    public StrikeAction deserializeAction(String actionName, String actionData, ClickType... clickType) {
        if ("DUEL".equals(actionName)) {
            Arena arena = this.getPlugin().getArenasManager().getArena(actionData);
            if (arena == null) {
                throw new NullPointerException("Arena '" + actionData + "' doesn't exist");
            }
            Arena otherArena = null;
            if (!arena.isUsing() && !arena.needsRollback()) {
                otherArena = arena;
            } else {
                for (Arena currentArena : this.getPlugin().getArenasManager()
                        .getArenasForKit(this.getPlayer(), this.kit)) {
                    if (arena.getIcon().isSimilar(currentArena.getIcon())) {
                        otherArena = currentArena;
                    }
                }
            }
            return new DuelAction(this.getPlayer(), this.target, this.kit, otherArena, this.rounds, clickType);
        }
        if (!"RANDOM".equals(actionName)) {
            return super.deserializeAction(actionName, actionData, clickType);
        }

        Arena arena = this.getPlugin().getArenasManager().getRandomArenaForKit(this.getPlayer(), this.kit);
        return new DuelAction(this.getPlayer(), this.target, this.kit, arena, this.rounds, clickType);
    }

    @Override
    public TextResolver menuResolver() {
        return super.menuResolver().replace("<target>", this.target.getName());
    }

    @Override
    public boolean refreshable() {
        return true;
    }
}
