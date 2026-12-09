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

    public Menu(Player var1, MenuSize var2, String var3) {
        this.player = var1;
        this.size = var2;
        this.title = var3;
        StrikePractice var10001 = StrikePractice.getInstance();
        this.plugin = var10001;
        MenuManager var4 = this.plugin.getMenuManager();
        this.manager = var4;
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

    public final void setPreviousMenu(Menu var1) {
        this.previousMenu = var1;
    }

    public abstract void open();

    public abstract void refresh();

    public abstract boolean refreshable();

    public abstract boolean handleClick(int var1, ClickType var2);

    public abstract void addButton(StrikeButton var1, int... var2);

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
        String var3 = section.getString("enabled");
        String var10001 = var3.toLowerCase(Locale.ROOT);
        if (!Intrinsics.areEqual("false", var10001)) {
            ItemStack var4 = section.getItemStack("item");
            List var5 = section.getIntegerList("slots");
            ConfigurationSection var10005 = section.getConfigurationSection("actions");
            StrikeButton var7 = new StrikeButton(var4, this.deserializeActions(var10005), var3);
            int[] var6 = CollectionsKt.toIntArray(var5);
            this.addButton(var7, Arrays.copyOf(var6, var6.length));
        }
    }

    public final ItemStack resolveItem(ItemStack item, TextResolver... resolvers) {
        ItemStack var10000 = item.clone();
        ItemStack var3 = var10000;
        ItemMeta var7 = var3.getItemMeta();
        if (var7 == null) {
            return var3;
        }
        ItemMeta var4 = var7;
        String var5 = var4.getDisplayName();
        if (var5 != null) {
            var4.setDisplayName(this.resolveText(var5, Arrays.copyOf(resolvers, resolvers.length)));
        }
        List var6 = var4.getLore();
        if (var6 != null) {
            var4.setLore(this.resolveLines(var6, Arrays.copyOf(resolvers, resolvers.length)));
        }
        var3.setItemMeta(var4);
        return var3;
    }

    public TextResolver menuResolver() {
        TextResolver var10000;
        String var10002;
        label11:
        {
            var10000 = new TextResolver().replaceObject("<has_back>", this.canGoBack());
            if (this.previousMenu != null) {
                var10002 = this.previousMenu.title;
                if (this.previousMenu.title != null) {
                    break label11;
                }
            }
            var10002 = "";
        }
        var10000 = var10000.replace("<previous_title>", var10002);
        return var10000;
    }

    public final TextResolver kitResolver(BattleKit kit) {
        TextResolver var10000 =
                new TextResolver()
                        .replace("<kit_name>", kit.getName())
                        .replace("<kit_fancyname>", kit.getFancyName())
                        .replaceObject("<kit_is_ranked>", kit.isElo())
                        .replaceObject("<kit_is_unranked>", !kit.isElo())
                        .replaceObject("<kit_is_build>", kit.isBuild())
                        .replaceObject("<kit_is_combo>", kit.isCombo())
                        .replaceObject("<kit_is_damage>", !kit.isNoDamage())
                        .replaceObject("<kit_is_nodamage>", kit.isNoDamage())
                        .replaceObject("<kit_is_falldamage>", !kit.isNoFallDamage())
                        .replaceObject("<kit_is_nofalldamage>", kit.isNoFallDamage())
                        .replace("<kit_in_queue>", "<in_queue_count_" + kit.getName() + 62)
                        .replace("<kit_in_fight>", "<in_fight_count_" + kit.getName() + 62);
        TextResolver var2 = var10000;
        for (int var3 = 1; var3 < 11; var3++) {
            var2.replace("<kit_top" + var3 + "_elo>", "<top_elo_" + kit.getName() + var3 + 62);
            var2.replace("<kit_top" + var3 + "_wins>", "<top_wins_" + kit.getName() + var3 + 62);
            var2.replace(
                    "<kit_top" + var3 + "_elo_value>",
                    "<top_elo_" + kit.getName() + var3 + "_value>");
            var2.replace(
                    "<kit_top" + var3 + "_wins_value>",
                    "<top_wins_" + kit.getName() + var3 + "_value>");
        }
        return var2;
    }

    public List<StrikeAction> deserializeActions(
            ConfigurationSection section, TextResolver... resolvers) {
        ArrayList var3 = new ArrayList();
        for (String var5 : section.getKeys(false)) {
            ConfigurationSection var10001 = section.getConfigurationSection(var5);
            StrikeAction var6 =
                    this.deserializeAction(var10001, Arrays.copyOf(resolvers, resolvers.length));
            if (var6 != null) {
                var3.add(var6);
            }
        }
        return var3;
    }

    public StrikeAction deserializeAction(ConfigurationSection section, TextResolver... resolvers) {
        String var3 = section.getString("type");
        String var10001 = section.getString("value", "");
        String var4 = this.resolveText(var10001, Arrays.copyOf(resolvers, resolvers.length));
        List var10000 = section.getStringList("click-types");
        List var6 = var10000;
        Collection var8 = var6;
        ArrayList var9 = new ArrayList();
        Iterable var11 = var8;
        for (Object var14 : var11) {
            Object var15 = var14;
            String var17 = (String) var15;
            ClickType var30;
            try {
                var30 = ClickType.valueOf(var17);
            } catch (Throwable var24) {
                var30 = null;
            }
            if (var30 != null) {
                ClickType var22 = var30;
                var9.add(var22);
            }
        }
        ClickType[] var5 = (ClickType[]) var9.toArray(new ClickType[0]);
        return this.deserializeAction(var3, var4, Arrays.copyOf(var5, var5.length));
    }

    public StrikeAction deserializeAction(String type, String value, ClickType... clickTypes) {
        String var4 = type;
        switch (var4.hashCode()) {
            case -830962856:
                if (var4.equals("LANGUAGE")) {
                    return new LanguageAction(
                            this.plugin,
                            this.player,
                            value,
                            Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 2030823:
                if (var4.equals("BACK")) {
                    return new BackAction(this, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 2067288:
                if (var4.equals("CHAT")) {
                    return new ChatAction(
                            this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 64218584:
                if (var4.equals("CLOSE")) {
                    return new CloseAction(
                            this.player, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 1668377387:
                if (var4.equals("COMMAND")) {
                    return new CommandAction(
                            this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 1669493047:
                if (var4.equals("CONSOLE")) {
                    return new ConsoleAction(value, Arrays.copyOf(clickTypes, clickTypes.length));
                }
                break;
            case 1672907751:
                if (var4.equals("MESSAGE")) {
                    return new MessageAction(
                            this.player, value, Arrays.copyOf(clickTypes, clickTypes.length));
                }
        }
        return null;
    }

    public String resolveText(String text, TextResolver... resolvers) {
        String var10000 = this.menuResolver().resolve(text);
        String var3 = var10000;
        int var4 = 0;
        for (int var5 = resolvers.length; var4 < var5; var4++) {
            TextResolver var6 = resolvers[var4];
            var10000 = var6.resolve(var3);
            var3 = var10000;
        }
        var10000 = this.plugin.placeholders.replacePlaceholders(this.player, var3, "", true);
        var3 = var10000;
        String var8 = PlaceholderAPIManager.getManager().handlePlaceHolders(this.player, var3);
        CommonUtil.Companion var11 = CommonUtil.Companion;
        return var11.translateColors(var8);
    }

    public List<String> resolveLines(List<String> text, TextResolver... resolvers) {
        ArrayList var3 = new ArrayList();
        for (String var5 : text) {
            var3.add(this.resolveText(var5, Arrays.copyOf(resolvers, resolvers.length)));
        }
        Iterable var19 = var3;
        Iterable var6 = var19;
        ArrayList var7 = new ArrayList();
        Iterable var9 = var6;
        for (Object var12 : var9) {
            Object var13 = var12;
            String var15 = (String) var13;
            String var10000 = CommonUtil.Companion.stringDisplayFunc(var15);
            if (var10000 != null) {
                String var17 = var10000;
                var7.add(var17);
            }
        }
        return var7;
    }

    public void onClose() {}

    private static final void deserializeActions(Menu this$0) {
        this$0.open();
    }
}
