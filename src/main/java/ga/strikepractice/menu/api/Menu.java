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

import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public abstract class Menu implements InventoryHolder {
    private final Player player;
    private final MenuSize size;
    private final String title;
    private final StrikePractice plugin;
    private final MenuManager manager;
    private Menu previousMenu;

    public Menu(Player player, MenuSize size, String title) {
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
        String enabled = section.getString("enabled");
        String lowerCase = enabled.toLowerCase(Locale.ROOT);
        if (Intrinsics.areEqual("false", lowerCase)) {
            return;
        }

        ItemStack itemStack = section.getItemStack("item");
        List integerList = section.getIntegerList("slots");
        ConfigurationSection actions = section.getConfigurationSection("actions");
        StrikeButton strikeButton = new StrikeButton(itemStack, this.deserializeActions(actions), enabled);
        int[] indices = CollectionsKt.toIntArray(integerList);
        this.addButton(strikeButton, Arrays.copyOf(indices, indices.length));
    }

    public final ItemStack resolveItem(ItemStack item, TextResolver... resolvers) {
        ItemStack otherItem = item.clone();
        ItemStack currentItem = otherItem;
        ItemMeta meta = currentItem.getItemMeta();
        if (meta == null) {
            return currentItem;
        }
        ItemMeta iconMeta = meta;
        String displayName = iconMeta.getDisplayName();
        if (displayName != null) {
            iconMeta.setDisplayName(this.resolveText(displayName, Arrays.copyOf(resolvers, resolvers.length)));
        }
        List lore = iconMeta.getLore();
        if (lore != null) {
            iconMeta.setLore(this.resolveLines(lore, Arrays.copyOf(resolvers, resolvers.length)));
        }
        currentItem.setItemMeta(iconMeta);
        return currentItem;
    }

    public TextResolver menuResolver() {
        TextResolver textResolver;
        String title;
        label11: {
            textResolver = new TextResolver().replaceObject("<has_back>", this.canGoBack());
            if (this.previousMenu != null) {
                title = this.previousMenu.title;
                if (this.previousMenu.title != null) {
                    break label11;
                }
            }
            title = "";
        }
        textResolver = textResolver.replace("<previous_title>", title);
        return textResolver;
    }

    public final TextResolver kitResolver(BattleKit kit) {
        TextResolver textResolver = new TextResolver().replace("<kit_name>", kit.getName())
                .replace("<kit_fancyname>", kit.getFancyName()).replaceObject("<kit_is_ranked>", kit.isElo())
                .replaceObject("<kit_is_unranked>", !kit.isElo()).replaceObject("<kit_is_build>", kit.isBuild())
                .replaceObject("<kit_is_combo>", kit.isCombo()).replaceObject("<kit_is_damage>", !kit.isNoDamage())
                .replaceObject("<kit_is_nodamage>", kit.isNoDamage())
                .replaceObject("<kit_is_falldamage>", !kit.isNoFallDamage())
                .replaceObject("<kit_is_nofalldamage>", kit.isNoFallDamage())
                .replace("<kit_in_queue>", "<in_queue_count_" + kit.getName() + 62)
                .replace("<kit_in_fight>", "<in_fight_count_" + kit.getName() + 62);
        TextResolver kitTextResolver = textResolver;
        for (int index = 1; index < 11; index++) {
            kitTextResolver.replace("<kit_top" + index + "_elo>", "<top_elo_" + kit.getName() + index + 62);
            kitTextResolver.replace("<kit_top" + index + "_wins>", "<top_wins_" + kit.getName() + index + 62);
            kitTextResolver.replace("<kit_top" + index + "_elo_value>",
                    "<top_elo_" + kit.getName() + index + "_value>");
            kitTextResolver.replace("<kit_top" + index + "_wins_value>",
                    "<top_wins_" + kit.getName() + index + "_value>");
        }
        return kitTextResolver;
    }

    public List<StrikeAction> deserializeActions(ConfigurationSection section, TextResolver... resolvers) {
        ArrayList actions = new ArrayList();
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
        String type = section.getString("type");
        String value = section.getString("value", "");
        String resolvedText = this.resolveText(value, Arrays.copyOf(resolvers, resolvers.length));
        List clickTypes = section.getStringList("click-types");
        List entries = clickTypes;
        Collection elements = entries;
        ArrayList arguments = new ArrayList();
        Iterable source = elements;
        for (Object element : source) {
            Object rawString = element;
            String actionText = (String) rawString;
            ClickType clickType;
            try {
                clickType = ClickType.valueOf(actionText);
            } catch (Throwable ignored) {
                clickType = null;
            }
            if (clickType != null) {
                ClickType resolvedClick = clickType;
                arguments.add(resolvedClick);
            }
        }
        ClickType[] resolvedClicks = (ClickType[]) arguments.toArray(new ClickType[0]);
        return this.deserializeAction(type, resolvedText, Arrays.copyOf(resolvedClicks, resolvedClicks.length));
    }

    public StrikeAction deserializeAction(String type, String value, ClickType... clickTypes) {
        String actionType = type;
        switch (actionType.hashCode()) {
            case -830962856:
                if (actionType.equals("LANGUAGE")) {
                    return new LanguageAction(this.plugin, this.player, value,
                            Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 2030823:
                if (actionType.equals("BACK")) {
                    return new BackAction(this, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 2067288:
                if (actionType.equals("CHAT")) {
                    return new ChatAction(this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 64218584:
                if (actionType.equals("CLOSE")) {
                    return new CloseAction(this.player, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 1668377387:
                if (actionType.equals("COMMAND")) {
                    return new CommandAction(this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 1669493047:
                if (actionType.equals("CONSOLE")) {
                    return new ConsoleAction(value, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 1672907751:
                if (actionType.equals("MESSAGE")) {
                    return new MessageAction(this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
                }
        }
        return null;
    }

    public String resolveText(String text, TextResolver... resolvers) {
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
        ArrayList resolvedLines = new ArrayList();
        for (String line : text) {
            resolvedLines.add(this.resolveText(line, Arrays.copyOf(resolvers, resolvers.length)));
        }
        Iterable source = resolvedLines;
        Iterable lineSource = source;
        ArrayList formattedLines = new ArrayList();
        Iterable inputLines = lineSource;
        for (Object element : inputLines) {
            Object rawString = element;
            String rawLine = (String) rawString;
            String formattedLine = CommonUtil.Companion.stringDisplayFunc(rawLine);
            if (formattedLine != null) {
                String resolvedLine = formattedLine;
                formattedLines.add(resolvedLine);
            }
        }
        return formattedLines;
    }

    public void onClose() {}

    private static final void deserializeActions(Menu this$0) {
        this$0.open();
    }
}
