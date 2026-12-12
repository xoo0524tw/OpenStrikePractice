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

    public DifficultySelectionMenu(Player player, BotFight botFight) {
        this(player, StrikePractice.getInstance().getMenuManager().do_("bot/difficulty-selector.yml"), botFight);
    }

    private DifficultySelectionMenu(Player player, FileConfiguration config, BotFight botFight) {
        super(player, config.getString("general.title"), MenuSize.parse(config.getString("general.rows")));
        this.config = config;
        this.botFight = botFight;
        for (String key : config.getConfigurationSection("general.base-buttons").getKeys(false)) {
            this.loadButton(config.getConfigurationSection("general.base-buttons." + key));
        }
        for (Entry entry : this.getPlugin().getBotManager().getSettings().entrySet()) {
            String key = (String) entry.getKey();
            BotSettings entryValue = (BotSettings) entry.getValue();
            this.addButton(this.createDifficultyButton(key, entryValue));
        }
    }

    public StrikeButton createDifficultyButton(String name, BotSettings botSettings) {
        ItemStack icon = botSettings.getIcon();
        if (icon == null) {
            return null;
        }
        TextResolver textResolver = this.deserializeActions(name, botSettings);
        ItemStack item = icon.clone();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setLore(textResolver.resolveList(this.config.getStringList("difficulties.lore")));
            item.setItemMeta(meta);
        }
        return new StrikeButton(item,
                this.deserializeActions(this.config.getConfigurationSection("difficulties.actions"), textResolver));
    }

    private TextResolver deserializeActions(String actionName, BotSettings actionData) {
        return new TextResolver().replace("<difficulty>", actionName).replaceObject("<cps>", actionData.getCps())
                .replaceObject("<wtap>", actionData.getWTap()).replaceObject("<reach>", actionData.getReach())
                .replaceObject("<strafe>", actionData.getStrafe())
                .replaceObject("<attack-delay>", actionData.getAttackDelay())
                .replaceObject("<miss-chance>", actionData.getHitMissChance())
                .replaceObject("<pot-miss-chance>", actionData.getPotMissChance());
    }

    @Override
    public StrikeAction deserializeAction(String actionName, String actionData, ClickType... clickType) {
        return "SELECT".equals(actionName) ? new StrikeAction(() -> this.selectDifficulty(actionData), clickType)
                : super.deserializeAction(actionName, actionData, clickType);
    }

    public void selectDifficulty(String difficultyName) {
        this.botFight.setDifficulty(difficultyName);
        if (this.botFight.canStart()) {
            this.botFight.start();
        } else {
            DefaultArena.sendNoArenasMessage(this.getPlayer());
        }
    }
}
