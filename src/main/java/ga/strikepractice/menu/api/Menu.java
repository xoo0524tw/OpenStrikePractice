package ga.strikepractice.menu.api;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.menu.MenuManager;
import ga.strikepractice.menu.api.actions.BackAction;
import ga.strikepractice.menu.api.actions.ChatAction;
import ga.strikepractice.menu.api.actions.CloseAction;
import ga.strikepractice.menu.api.actions.CommandAction;
import ga.strikepractice.menu.api.actions.ConsoleAction;
import ga.strikepractice.menu.api.actions.LanguageAction;
import ga.strikepractice.menu.api.actions.MessageAction;
import ga.strikepractice.placeholders.PlaceholderAPIManager;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public abstract class Menu implements InventoryHolder {
    private final Player player;
    private final MenuSize size;
    private final String title;
    private final StrikePractice plugin;
    private final MenuManager manager;
    private Menu previousMenu;

    public Menu(Player player, MenuSize size, String title) {
        checkNotNullParameter(player, "player");
        checkNotNullParameter(size, "size");
        checkNotNullParameter(title, "title");
        this.player = player;
        this.size = size;
        this.title = title;
        StrikePractice plugin = StrikePractice.getInstance();
        this.plugin = plugin;
        MenuManager manager = this.plugin.getMenuManager();
        this.manager = manager;
    }

    public final Player getPlayer() {
        return this.player;
    }

    public final MenuSize getSize() {
        return this.size;
    }

    public final String getTitle() {
        return this.title;
    }

    public final StrikePractice getPlugin() {
        return this.plugin;
    }

    public final MenuManager getManager() {
        return this.manager;
    }

    public final Menu getPreviousMenu() {
        return this.previousMenu;
    }

    public final void setPreviousMenu(Menu previousMenu) {
        this.previousMenu = previousMenu;
    }

    public abstract void open();

    public abstract void refresh();

    public abstract boolean refreshable();

    public abstract boolean handleClick(int slot, ClickType clickType);

    public abstract void addButton(StrikeButton strikeButton, int... indices);

    public final void openAsync() {
        Scheduler.runAsync(() -> Menu.deserializeActions(this));
    }

    private final boolean canGoBack() {
        return this.previousMenu != null;
    }

    public final void goBack() {
        if (this.previousMenu != null) {
            this.previousMenu.openAsync();
        }
    }

    public void loadButton(ConfigurationSection section, TextResolver... resolvers) {
        checkNotNullParameter(section, "section");
        checkNotNullParameter(resolvers, "resolvers");
        String enabled = section.getString("enabled");
        String lowerCase = enabled.toLowerCase(Locale.ROOT);
        if (Objects.equals("false", lowerCase)) {
            return;
        }

        ItemStack itemStack = section.getItemStack("item");
        List<Integer> configuredSlots = section.getIntegerList("slots");
        ConfigurationSection actions = section.getConfigurationSection("actions");
        StrikeButton strikeButton = new StrikeButton(itemStack, this.deserializeActions(actions), enabled);
        int[] indices = new int[configuredSlots.size()];
        int index = 0;
        for (Number slot : configuredSlots) {
            indices[index++] = slot.intValue();
        }
        this.addButton(strikeButton, indices);
    }

    public final ItemStack resolveItem(ItemStack item, TextResolver... resolvers) {
        checkNotNullParameter(item, "item");
        checkNotNullParameter(resolvers, "resolvers");
        ItemStack otherItem = item.clone();
        ItemMeta meta = otherItem.getItemMeta();
        if (meta == null) {
            return otherItem;
        }
        String displayName = meta.getDisplayName();
        if (displayName != null) {
            meta.setDisplayName(this.resolveText(displayName, Arrays.copyOf(resolvers, resolvers.length)));
        }
        List<String> lore = meta.getLore();
        if (lore != null) {
            meta.setLore(this.resolveLines(lore, Arrays.copyOf(resolvers, resolvers.length)));
        }
        otherItem.setItemMeta(meta);
        return otherItem;
    }

    public TextResolver menuResolver() {
        TextResolver resolver = new TextResolver().replaceObject("<has_back>", this.canGoBack());
        String title = this.previousMenu == null ? null : this.previousMenu.title;
        return resolver.replace("<previous_title>", title == null ? "" : title);
    }

    public final TextResolver kitResolver(BattleKit kit) {
        checkNotNullParameter(kit, "kit");
        TextResolver textResolver = new TextResolver().replace("<kit_name>", kit.getName())
                .replace("<kit_fancyname>", kit.getFancyName()).replaceObject("<kit_is_ranked>", kit.isElo())
                .replaceObject("<kit_is_unranked>", !kit.isElo()).replaceObject("<kit_is_build>", kit.isBuild())
                .replaceObject("<kit_is_combo>", kit.isCombo()).replaceObject("<kit_is_damage>", !kit.isNoDamage())
                .replaceObject("<kit_is_nodamage>", kit.isNoDamage())
                .replaceObject("<kit_is_falldamage>", !kit.isNoFallDamage())
                .replaceObject("<kit_is_nofalldamage>", kit.isNoFallDamage())
                .replace("<kit_in_queue>", "<in_queue_count_" + kit.getName() + '>')
                .replace("<kit_in_fight>", "<in_fight_count_" + kit.getName() + '>');
        for (int index = 1; index < 11; index++) {
            textResolver.replace("<kit_top" + index + "_elo>", "<top_elo_" + kit.getName() + index + '>');
            textResolver.replace("<kit_top" + index + "_wins>", "<top_wins_" + kit.getName() + index + '>');
            textResolver.replace("<kit_top" + index + "_elo_value>",
                    "<top_elo_" + kit.getName() + index + "_value>");
            textResolver.replace("<kit_top" + index + "_wins_value>",
                    "<top_wins_" + kit.getName() + index + "_value>");
        }
        return textResolver;
    }

    public List<StrikeAction> deserializeActions(ConfigurationSection section, TextResolver... resolvers) {
        checkNotNullParameter(section, "section");
        checkNotNullParameter(resolvers, "resolvers");
        ArrayList<StrikeAction> actions = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            ConfigurationSection configurationSection = section.getConfigurationSection(key);
            StrikeAction strikeAction =
                    this.deserializeAction(configurationSection, Arrays.copyOf(resolvers, resolvers.length));
            if (strikeAction != null) {
                actions.add(strikeAction);
            }
        }
        return actions;
    }

    public StrikeAction deserializeAction(ConfigurationSection section, TextResolver... resolvers) {
        checkNotNullParameter(section, "section");
        checkNotNullParameter(resolvers, "resolvers");
        String type = section.getString("type");
        String value = section.getString("value", "");
        String resolvedText = this.resolveText(value, Arrays.copyOf(resolvers, resolvers.length));
        List<String> clickTypes = section.getStringList("click-types");
        ArrayList<ClickType> parsedClickTypes = new ArrayList<>();
        for (String actionText : clickTypes) {
            ClickType clickType;
            try {
                clickType = ClickType.valueOf(actionText);
            } catch (Throwable ignored) {
                clickType = null;
            }
            if (clickType != null) {
                parsedClickTypes.add(clickType);
            }
        }
        ClickType[] resolvedClicks = parsedClickTypes.toArray(new ClickType[0]);
        return this.deserializeAction(type, resolvedText, Arrays.copyOf(resolvedClicks, resolvedClicks.length));
    }

    public StrikeAction deserializeAction(String type, String value, ClickType... clickTypes) {
        checkNotNullParameter(type, "type");
        checkNotNullParameter(value, "value");
        checkNotNullParameter(clickTypes, "clickTypes");
        switch (type) {
            case "LANGUAGE":
                return new LanguageAction(this.plugin, this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
            case "BACK":
                return new BackAction(this, Arrays.copyOf(clickTypes, clickTypes.length));
            case "CHAT":
                return new ChatAction(this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
            case "CLOSE":
                return new CloseAction(this.player, Arrays.copyOf(clickTypes, clickTypes.length));
            case "COMMAND":
                return new CommandAction(this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
            case "CONSOLE":
                return new ConsoleAction(value, Arrays.copyOf(clickTypes, clickTypes.length));
            case "MESSAGE":
                return new MessageAction(this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
            default:
                return null;
        }
    }

    public String resolveText(String text, TextResolver... resolvers) {
        checkNotNullParameter(text, "text");
        checkNotNullParameter(resolvers, "resolvers");
        String resolvedText = this.menuResolver().resolve(text);
        String result = resolvedText;
        int index = 0;
        for (int i = resolvers.length; index < i; index++) {
            TextResolver textResolver = resolvers[index];
            resolvedText = textResolver.resolve(result);
            result = resolvedText;
        }
        resolvedText = this.plugin.placeholders.replacePlaceholders(this.player, result, "", true);
        result = resolvedText;
        String manager = PlaceholderAPIManager.getManager().handlePlaceHolders(this.player, result);
        CommonUtil.Companion companion = CommonUtil.Companion;
        return companion.translateColors(manager);
    }

    public List<String> resolveLines(List<String> text, TextResolver... resolvers) {
        checkNotNullParameter(text, "text");
        checkNotNullParameter(resolvers, "resolvers");
        ArrayList<String> resolvedLines = new ArrayList<>();
        for (String line : text) {
            resolvedLines.add(this.resolveText(line, Arrays.copyOf(resolvers, resolvers.length)));
        }
        ArrayList<String> formattedLines = new ArrayList<>();
        for (String resolvedLine : resolvedLines) {
            String formattedLine = CommonUtil.Companion.stringDisplayFunc(resolvedLine);
            if (formattedLine != null) {
                formattedLines.add(formattedLine);
            }
        }
        return formattedLines;
    }

    public void onClose() {}

    private static final void deserializeActions(Menu menu) {
        checkNotNullParameter(menu, "this$0");
        menu.open();
    }
}
