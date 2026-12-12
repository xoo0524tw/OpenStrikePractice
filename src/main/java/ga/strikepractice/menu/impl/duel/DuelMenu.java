package ga.strikepractice.menu.impl.duel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.menu.api.MenuSize;
import ga.strikepractice.menu.api.PaginatedMenu;
import ga.strikepractice.menu.api.StrikeAction;
import ga.strikepractice.menu.api.StrikeButton;
import ga.strikepractice.menu.api.TextResolver;
import ga.strikepractice.menu.impl.duel.actions.DuelAction;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Objects;

public final class DuelMenu extends PaginatedMenu {
    private final int rounds;
    private final Player target;
    private final FileConfiguration config;

    public DuelMenu(Player challenger, Player opponent, int bestOf) {
        this(challenger, opponent, bestOf,
                StrikePractice.getInstance().getMenuManager().do_("duel/kit-selector.yml"));
    }

    private DuelMenu(Player player, Player target, int rounds, FileConfiguration config) {
        super(player, config.getString("general.title").replace("<target>", target.getName()),
                MenuSize.parse(config.getString("general.rows")));
        this.rounds = rounds;
        this.target = target;
        this.config = config;
        for (String key : config.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(config.getConfigurationSection("general.base-buttons." + key));
        }
        for (BattleKit kit : this.getPlugin().kits) {
            if (!kit.isElo() && (kit.getKitTypes().contains(BattleKitType.ANY)
                    || kit.getKitTypes().contains(BattleKitType.DUEL))) {
                this.addButton(this.createKitButton(kit));
            }
        }
        if (this.getPlugin().getConfiguration().getBoolean("custom-kit.enabled")
                && PermissionsManager.hasPermission(player, Permission.CUSTOM_KIT)) {
            BattleKit customKit = this.getPlugin().getPlayerKitsHandler().getPlayerKits(player).getCustomKit();
            if (customKit != null && customKit.getIcon() != null) {
                this.addButton(this.createCustomKitButton(customKit));
            }
        }
    }

    private StrikeButton createKitButton(BattleKit kit) {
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

    private StrikeButton createCustomKitButton(BattleKit kit) {
        ItemStack icon = kit.getIcon().clone();
        ItemMeta meta = icon.getItemMeta();
        TextResolver textResolver = this.kitResolver(kit);
        if (meta != null) {
            meta.setLore(textResolver.resolveList(this.config.getStringList("custom-kit.lore")));
            icon.setItemMeta(meta);
        }
        return new StrikeButton(icon,
                this.deserializeActions(this.config.getConfigurationSection("custom-kit.actions"), textResolver));
    }

    @Override
    public StrikeAction deserializeAction(String actionName, String actionData, ClickType... clickType) {
        BattleKit kit = "CUSTOM_KIT".equals(actionData) ? this.getPlugin().getPlayerKitsHandler()
                .getPlayerKits(this.getPlayer()).getCustomKit() : BattleKit.getKit(actionData);
        switch (actionName) {
            case "DUEL":
                return new DuelAction(this.getPlayer(), this.target, Objects.requireNonNull(kit),
                        null, this.rounds, clickType);
            case "SELECT":
                return new StrikeAction(() -> new DuelArenaMenu(this.getPlayer(),
                        this.target, this.rounds, Objects.requireNonNull(kit)).openAsync(), clickType);
            default:
                return super.deserializeAction(actionName, actionData, clickType);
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
