package ga.strikepractice.menu.impl.difficulty;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.bot.BotSettings;
import ga.strikepractice.fights.BotFight;
import ga.strikepractice.menu.api.MenuSize;
import ga.strikepractice.menu.api.PaginatedMenu;
import ga.strikepractice.menu.api.StrikeAction;
import ga.strikepractice.menu.api.StrikeButton;
import ga.strikepractice.menu.api.TextResolver;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Map.Entry;

public class DifficultySelectionMenu extends PaginatedMenu {

    private final BotFight botFight;

    private final FileConfiguration config;

    public DifficultySelectionMenu(Player var1, BotFight var2) {
        this(
                var1,
                StrikePractice.getInstance().getMenuManager().do_("bot/difficulty-selector.yml"),
                var2);
    }

    private DifficultySelectionMenu(Player var1, FileConfiguration var2, BotFight var3) {
        super(
                var1,
                var2.getString("general.title"),
                MenuSize.parse(var2.getString("general.rows")));
        this.config = var2;
        this.botFight = var3;
        for (String var5 : var2.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(var2.getConfigurationSection("general.base-buttons." + var5));
        }
        for (Entry var9 : this.getPlugin().getBotManager().getSettings().entrySet()) {
            String var6 = (String) var9.getKey();
            BotSettings var7 = (BotSettings) var9.getValue();
            this.addButton(this.createDifficultyButton(var6, var7));
        }
    }

    public StrikeButton createDifficultyButton(String var1, BotSettings var2) {
        ItemStack var3 = var2.getIcon();
        if (var3 == null) {
            return null;
        }
        TextResolver var4 = this.deserializeActions(var1, var2);
        ItemStack var5 = var3.clone();
        ItemMeta var6 = var5.getItemMeta();
        if (var6 != null) {
            var6.setLore(var4.resolveList(this.config.getStringList("difficulties.lore")));
            var5.setItemMeta(var6);
        }
        return new StrikeButton(
                var5,
                this.deserializeActions(
                        this.config.getConfigurationSection("difficulties.actions"), var4));
    }

    private TextResolver deserializeActions(String var1, BotSettings var2) {
        return new TextResolver()
                .replace("<difficulty>", var1)
                .replaceObject("<cps>", var2.getCps())
                .replaceObject("<wtap>", var2.getWTap())
                .replaceObject("<reach>", var2.getReach())
                .replaceObject("<strafe>", var2.getStrafe())
                .replaceObject("<attack-delay>", var2.getAttackDelay())
                .replaceObject("<miss-chance>", var2.getHitMissChance())
                .replaceObject("<pot-miss-chance>", var2.getPotMissChance());
    }

    @Override
    public StrikeAction deserializeAction(String var1, String var2, ClickType... var3) {
        return "SELECT".equals(var1)
                ? new StrikeAction(() -> this.selectDifficulty(var2), var3)
                : super.deserializeAction(var1, var2, var3);
    }

    public void selectDifficulty(String var1) {
        this.botFight.setDifficulty(var1);
        if (this.botFight.canStart()) {
            this.botFight.start();
        } else {
            DefaultArena.sendNoArenasMessage(this.getPlayer());
        }
    }
}
