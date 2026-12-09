package ga.strikepractice.menu.impl.queue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.menu.api.MenuSize;
import ga.strikepractice.menu.api.PaginatedMenu;
import ga.strikepractice.menu.api.StrikeButton;
import ga.strikepractice.menu.api.TextResolver;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class UnrankedMenu extends PaginatedMenu {

    private final FileConfiguration config;

    public UnrankedMenu(Player var1) {
        this(var1, StrikePractice.getInstance().getMenuManager().do_("unranked-queue.yml"));
    }

    private UnrankedMenu(Player var1, FileConfiguration var2) {
        super(
                var1,
                var2.getString("general.title"),
                MenuSize.parse(var2.getString("general.rows")));
        this.config = var2;
        for (String var4 : var2.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(var2.getConfigurationSection("general.base-buttons." + var4));
        }
        for (BattleKit var6 : this.getPlugin().kits) {
            if (!var6.isElo()
                    && (var6.getKitTypes().contains(BattleKitType.ANY)
                            || var6.getKitTypes().contains(BattleKitType.QUEUE))) {
                this.addButton(this.createKitButton(var6));
            }
        }
    }

    private StrikeButton createKitButton(BattleKit var1) {
        if (var1.getIcon() == null) {
            throw new RuntimeException(
                    "Kit "
                            + var1.getName()
                            + " does not have an icon set, cannot create button for it");
        }
        ItemStack var2 = var1.getIcon().clone();
        ItemMeta var3 = var2.getItemMeta();
        TextResolver var4 = this.kitResolver(var1);
        if (var3 != null) {
            var3.setLore(var4.resolveList(this.config.getStringList("kits.lore")));
            var2.setItemMeta(var3);
        }
        return new StrikeButton(
                var2,
                this.deserializeActions(this.config.getConfigurationSection("kits.actions"), var4));
    }

    @Override
    public boolean refreshable() {
        return true;
    }
}
