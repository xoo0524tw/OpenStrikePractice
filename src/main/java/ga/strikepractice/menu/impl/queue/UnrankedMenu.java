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

    public UnrankedMenu(Player player) {
        this(player, StrikePractice.getInstance().getMenuManager().do_("unranked-queue.yml"));
    }

    private UnrankedMenu(Player player, FileConfiguration config) {
        super(player, config.getString("general.title"), MenuSize.parse(config.getString("general.rows")));
        this.config = config;
        for (String key : config.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(config.getConfigurationSection("general.base-buttons." + key));
        }
        for (BattleKit kit : this.getPlugin().kits) {
            if (!kit.isElo() && (kit.getKitTypes().contains(BattleKitType.ANY)
                    || kit.getKitTypes().contains(BattleKitType.QUEUE))) {
                this.addButton(this.createKitButton(kit));
            }
        }
    }

    private StrikeButton createKitButton(BattleKit kit) {
        if (kit.getIcon() == null) {
            throw new RuntimeException("Kit " + kit.getName()
                    + " does not have an icon set, cannot create button for it");
        }
        ItemStack icon = kit.getIcon().clone();
        ItemMeta meta = icon.getItemMeta();
        TextResolver textResolver = this.kitResolver(kit);
        if (meta != null) {
            meta.setLore(textResolver.resolveList(this.config.getStringList("kits.lore")));
            icon.setItemMeta(meta);
        }
        return new StrikeButton(icon,
                this.deserializeActions(this.config.getConfigurationSection("kits.actions"), textResolver));
    }

    @Override
    public boolean refreshable() {
        return true;
    }
}
