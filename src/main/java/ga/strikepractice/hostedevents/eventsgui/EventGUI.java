package ga.strikepractice.hostedevents.eventsgui;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CommonUtilKt;
import ga.strikepractice.utils.ItemFlagUtil;
import ga.strikepractice.utils.ItemStackUtil;

import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class EventGUI implements CommandExecutor, Listener {
    private final StrikePractice plugin;
    private final List<EventGUIItem> items;
    private final String title;

    public EventGUI(StrikePractice plugin) {
        this.plugin = plugin;
        List eventsGuiItems = this.plugin.getConfiguration().getList("events-gui.items");
        Iterable source = eventsGuiItems;
        EventGUI eventGUI = this;
        Iterable itemSource = source;
        ArrayList items = new ArrayList();
        Iterable configuredItems = itemSource;
        for (Object element : configuredItems) {
            Object eventName = element;
            Object rawEventGUIItem = eventName;
            EventGUIItem eventGUIItem;
            if (rawEventGUIItem instanceof EventGUIItem) {
                Object rawCandidate = rawEventGUIItem;
                EventGUIItem candidateItem = (EventGUIItem) rawCandidate;
                ItemFlagUtil.hideAllFlags(((EventGUIItem) rawEventGUIItem).getItem());
                eventGUIItem = (EventGUIItem) rawCandidate;
            } else {
                eventGUIItem = null;
            }
            if (eventGUIItem != null) {
                EventGUIItem selectedItem = eventGUIItem;
                items.add(selectedItem);
            }
        }
        this.items = items;
        String eventsGuiTitle = this.plugin.getConfiguration().getString("events-gui.title");
        this.title = CommonUtilKt.translateColors(eventsGuiTitle);
    }

    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player) {
            CommandSender commandSender = sender;
            Integer eventsGuiSize = this.plugin.getConfiguration().getInt("events-gui.size");
            Inventory inventory = Bukkit.createInventory(null, eventsGuiSize.intValue(), this.title);
            for (EventGUIItem eventGUIItem : this.items) {
                ItemStack item = eventGUIItem.getItem();
                ItemStack otherItem = item != null ? item.clone() : null;
                if (ItemStackUtil.isValid(otherItem)) {
                    Intrinsics.checkNotNull(otherItem);
                    ItemMeta meta = otherItem.getItemMeta();
                    meta.setDisplayName(this.plugin.getPlaceholders().replacePlaceholders((Player) commandSender,
                            meta.getDisplayName(), "", true));
                    if (meta.hasLore()) {
                        List lore = meta.getLore();
                        Iterable source = lore;
                        ItemMeta displayMeta = meta;
                        boolean loopFlag = false;
                        Iterable loreSource = source;
                        ArrayList resolvedLore = new ArrayList(CollectionsKt.collectionSizeOrDefault(source, 10));
                        boolean filterFlag = false;
                        for (Object rawString : loreSource) {
                            String option = (String) rawString;
                            ArrayList results = resolvedLore;
                            results.add(this.plugin.getPlaceholders()
                                    .replacePlaceholders((Player) commandSender, option, "", true));
                        }
                        source = resolvedLore;
                        displayMeta = displayMeta;
                        loopFlag = false;
                        loreSource = source;
                        resolvedLore = new ArrayList();
                        filterFlag = false;
                        for (Object rawString : loreSource) {
                            String name = (String) rawString;
                            if (!StringsKt.contains(name, "[display=false]", false)
                                    && !StringsKt.contains(name, "[display=!true]", false)) {
                                resolvedLore.add(rawString);
                            }
                        }
                        source = resolvedLore;
                        displayMeta = displayMeta;
                        loopFlag = false;
                        loreSource = source;
                        resolvedLore = new ArrayList(CollectionsKt.collectionSizeOrDefault(source, 10));
                        filterFlag = false;
                        for (Object rawString : loreSource) {
                            String text = (String) rawString;
                            ArrayList results = resolvedLore;
                            results.add(StringsKt.replace(StringsKt.replace(text, "[display=true]", "", false),
                                    "[display=!false]", "", false));
                        }
                        displayMeta.setLore(resolvedLore);
                    }
                    otherItem.setItemMeta(meta);
                    inventory.setItem(eventGUIItem.getSlot(), otherItem);
                }
            }
            ((Player) commandSender).openInventory(inventory);
        }
        return true;
    }

    @EventHandler
    public final void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) {
            return;
        }

        String displayName;
        label43: {
            ItemStack clickedItem = e.getCurrentItem();
            if (clickedItem != null) {
                ItemMeta meta = clickedItem.getItemMeta();
                if (meta != null) {
                    displayName = meta.getDisplayName();
                    break label43;
                }
            }
            displayName = null;
        }
        if (!(displayName != null && e.getInventory() != null
                && Intrinsics.areEqual(e.getView().getTitle(), this.title))) {
            return;
        }

        e.setCancelled(true);
        Iterable items = this.items;
        for (Object rawEventGUIItem : items) {
            EventGUIItem eventGUIItem;
            label29: {
                eventGUIItem = (EventGUIItem) rawEventGUIItem;
                ItemStack item = eventGUIItem.getItem();
                if (item != null) {
                    ItemMeta meta = item.getItemMeta();
                    if (meta != null) {
                        displayName = meta.getDisplayName();
                        break label29;
                    }
                }
                displayName = null;
            }
            if (Intrinsics.areEqual(displayName, e.getCurrentItem().getItemMeta().getDisplayName())) {
                e.getWhoClicked().closeInventory();
                HumanEntity humanEntity = e.getWhoClicked();
                Intrinsics.checkNotNull(humanEntity,
                        "null cannot be cast to non-null type org.bukkit.entity.Player");
                eventGUIItem.execute((Player) humanEntity);
                return;
            }
        }
    }
}
