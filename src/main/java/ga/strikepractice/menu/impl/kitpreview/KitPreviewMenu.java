package ga.strikepractice.menu.impl.kitpreview;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.menu.api.MenuSize;
import ga.strikepractice.menu.api.SingularMenu;
import ga.strikepractice.menu.api.TextResolver;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class KitPreviewMenu extends SingularMenu {
    private final BattleKit kit;

    public KitPreviewMenu(BattleKit kit, Player player) {
        this(StrikePractice.getInstance().getMenuManager().do_("kit-preview.yml"), kit, player);
    }

    private KitPreviewMenu(FileConfiguration config, BattleKit kit, Player player) {
        super(config.getString("general.title"), player, MenuSize.SEXTUPLE);
        this.kit = kit;
        for (String key : config.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(config.getConfigurationSection("general.base-buttons." + key));
        }
        this.getInventory().setItem(config.getInt("kit-preview.helmet.slot"), kit.getHelmet());
        this.getInventory().setItem(config.getInt("kit-preview.chestplate.slot"), kit.getChestplate());
        this.getInventory().setItem(config.getInt("kit-preview.leggings.slot"), kit.getLeggings());
        this.getInventory().setItem(config.getInt("kit-preview.boots.slot"), kit.getBoots());
        int kitPreviewContentStartSlot = config.getInt("kit-preview.content.start-slot");
        int kitPreviewContentEndSlot = config.getInt("kit-preview.content.end-slot");
        int index = 0;
        ItemStack[] items = kit.getInv();
        for (int i = kitPreviewContentStartSlot; i <= kitPreviewContentEndSlot; i++) {
            this.getInventory().setItem(i, items[index]);
            index++;
        }
    }

    @Override
    public TextResolver menuResolver() {
        return super.menuResolver().merge(this.kitResolver(this.kit));
    }
}
