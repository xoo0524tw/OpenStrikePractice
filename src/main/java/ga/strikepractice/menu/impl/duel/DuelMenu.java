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

    public DuelMenu(Player var1, Player var2, int var3) {
        this(
                var1,
                var2,
                var3,
                StrikePractice.getInstance().getMenuManager().do_("duel/kit-selector.yml"));
    }

    private DuelMenu(Player var1, Player var2, int var3, FileConfiguration var4) {
        super(
                var1,
                var4.getString("general.title").replace("<target>", var2.getName()),
                MenuSize.parse(var4.getString("general.rows")));
        this.rounds = var3;
        this.target = var2;
        this.config = var4;
        for (String var6 : var4.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(var4.getConfigurationSection("general.base-buttons." + var6));
        }
        for (BattleKit var9 : this.getPlugin().kits) {
            if (!var9.isElo()
                    && (var9.getKitTypes().contains(BattleKitType.ANY)
                            || var9.getKitTypes().contains(BattleKitType.DUEL))) {
                this.addButton(this.createKitButton(var9));
            }
        }
        if (this.getPlugin().getConfiguration().getBoolean("custom-kit.enabled")
                && PermissionsManager.hasPermission(var1, Permission.CUSTOM_KIT)) {
            BattleKit var8 =
                    this.getPlugin().getPlayerKitsHandler().getPlayerKits(var1).getCustomKit();
            if (var8 != null && var8.getIcon() != null) {
                this.addButton(this.createCustomKitButton(var8));
            }
        }
    }

    private StrikeButton createKitButton(BattleKit var1) {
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

    private StrikeButton createCustomKitButton(BattleKit var1) {
        ItemStack var2 = var1.getIcon().clone();
        ItemMeta var3 = var2.getItemMeta();
        TextResolver var4 = this.kitResolver(var1);
        if (var3 != null) {
            var3.setLore(var4.resolveList(this.config.getStringList("custom-kit.lore")));
            var2.setItemMeta(var3);
        }
        return new StrikeButton(
                var2,
                this.deserializeActions(
                        this.config.getConfigurationSection("custom-kit.actions"), var4));
    }

    @Override
    public StrikeAction deserializeAction(String var1, String var2, ClickType... var3) {
        BattleKit var4 =
                "CUSTOM_KIT".equals(var2)
                        ? this.getPlugin()
                                .getPlayerKitsHandler()
                                .getPlayerKits(this.getPlayer())
                                .getCustomKit()
                        : BattleKit.getKit(var2);
        switch (var1) {
            case "DUEL":
                return new DuelAction(
                        this.getPlayer(),
                        this.target,
                        Objects.requireNonNull(var4),
                        null,
                        this.rounds,
                        var3);
            case "SELECT":
                return new StrikeAction(
                        () ->
                                new DuelArenaMenu(
                                                this.getPlayer(),
                                                this.target,
                                                this.rounds,
                                                Objects.requireNonNull(var4))
                                        .openAsync(),
                        var3);
            default:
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
