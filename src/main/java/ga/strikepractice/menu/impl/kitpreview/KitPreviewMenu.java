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

    public KitPreviewMenu(BattleKit var1, Player var2) {
        this(StrikePractice.getInstance().getMenuManager().do_("kit-preview.yml"), var1, var2);
    }

    private KitPreviewMenu(FileConfiguration var1, BattleKit var2, Player var3) {
        super(var1.getString("general.title"), var3, MenuSize.SIX_ROWS);
        this.kit = var2;
        for (String var5 : var1.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(var1.getConfigurationSection("general.base-buttons." + var5));
        }
        this.getInventory().setItem(var1.getInt("kit-preview.helmet.slot"), var2.getHelmet());
        this.getInventory()
                .setItem(var1.getInt("kit-preview.chestplate.slot"), var2.getChestplate());
        this.getInventory().setItem(var1.getInt("kit-preview.leggings.slot"), var2.getLeggings());
        this.getInventory().setItem(var1.getInt("kit-preview.boots.slot"), var2.getBoots());
        int var9 = var1.getInt("kit-preview.content.start-slot");
        int var10 = var1.getInt("kit-preview.content.end-slot");
        int var6 = 0;
        ItemStack[] var7 = var2.getInv();
        for (int var8 = var9; var8 <= var10; var8++) {
            this.getInventory().setItem(var8, var7[var6]);
            var6++;
        }
    }

    @Override
    public TextResolver menuResolver() {
        return super.menuResolver().merge(this.kitResolver(this.kit));
    }
}
