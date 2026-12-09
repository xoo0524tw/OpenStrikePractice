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

    public DuelArenaMenu(Player var1, Player var2, int var3, BattleKit var4) {
        this(
                var1,
                var2,
                var3,
                var4,
                StrikePractice.getInstance().getMenuManager().do_("duel/arena-selector.yml"));
    }

    private DuelArenaMenu(
            Player var1, Player var2, int var3, BattleKit var4, FileConfiguration var5) {
        super(
                var1,
                var5.getString("general.title"),
                MenuSize.parse(var5.getString("general.rows")));
        this.rounds = var3;
        this.target = var2;
        this.kit = var4;
        this.config = var5;
        for (String var7 : var5.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(var5.getConfigurationSection("general.base-buttons." + var7));
        }
        for (Arena var8 :
                this.getPlugin().getArenasManager().getArenasForKit(this.getPlayer(), this.kit)) {
            this.addButton(this.createArenaButton(var8));
        }
        this.arenaIcons.clear();
    }

    private StrikeButton createArenaButton(Arena var1) {
        ItemStack var2 = var1.getIcon().clone();
        for (ItemStack var4 : this.arenaIcons) {
            if (var2.isSimilar(var4)) {
                return null;
            }
        }
        this.arenaIcons.add(var2);
        ItemMeta var5 = var2.getItemMeta();
        TextResolver var6 = new TextResolver();
        var6.replace("<arena_name>", var1.getName());
        if (var5 != null) {
            var5.setLore(var6.resolveList(this.config.getStringList("kits.lore")));
            var2.setItemMeta(var5);
        }
        return new StrikeButton(
                var2,
                this.deserializeActions(
                        this.config.getConfigurationSection("arenas.actions"), var6));
    }

    @Override
    public StrikeAction deserializeAction(String var1, String var2, ClickType... var3) {
        if ("DUEL".equals(var1)) {
            Arena var9 = this.getPlugin().getArenasManager().getArena(var2);
            if (var9 == null) {
                throw new NullPointerException("Arena '" + var2 + "' doesn't exist");
            }
            Arena var5 = null;
            if (!var9.isUsing() && !var9.needsRollback()) {
                var5 = var9;
            } else {
                for (Arena var8 :
                        this.getPlugin()
                                .getArenasManager()
                                .getArenasForKit(this.getPlayer(), this.kit)) {
                    if (var9.getIcon().isSimilar(var8.getIcon())) {
                        var5 = var8;
                    }
                }
            }
            return new DuelAction(this.getPlayer(), this.target, this.kit, var5, this.rounds, var3);
        } else if ("RANDOM".equals(var1)) {
            Arena var4 =
                    this.getPlugin()
                            .getArenasManager()
                            .getRandomArenaForKit(this.getPlayer(), this.kit);
            return new DuelAction(this.getPlayer(), this.target, this.kit, var4, this.rounds, var3);
        } else {
            return super.deserializeAction(var1, var2, var3);
        }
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
