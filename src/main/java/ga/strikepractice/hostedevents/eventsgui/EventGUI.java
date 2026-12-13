package ga.strikepractice.hostedevents.eventsgui;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CommonUtilKt;
import ga.strikepractice.utils.ItemFlagUtil;
import ga.strikepractice.utils.ItemStackUtil;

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
import java.util.Objects;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class EventGUI implements CommandExecutor, Listener {
    private final StrikePractice plugin;
    private final List<EventGUIItem> items;
    private final String title;

    public EventGUI(StrikePractice plugin) {
        checkNotNullParameter(plugin, "plugin");
        this.plugin = plugin;
        List<?> configuredItems = this.plugin.getConfiguration().getList("events-gui.items");
        List<EventGUIItem> items = new ArrayList<>();
        for (Object configuredItem : configuredItems) {
            if (configuredItem instanceof EventGUIItem) {
                EventGUIItem item = (EventGUIItem) configuredItem;
                ItemFlagUtil.hideAllFlags(item.getItem());
                items.add(item);
            }
        }
        this.items = items;
        String eventsGuiTitle = this.plugin.getConfiguration().getString("events-gui.title");
        this.title = CommonUtilKt.translateColors(eventsGuiTitle);
    }

    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        checkNotNullParameter(sender, "sender");
        checkNotNullParameter(cmd, "cmd");
        checkNotNullParameter(label, "label");
        checkNotNullParameter(args, "args");
        if (sender instanceof Player) {
            Integer eventsGuiSize = this.plugin.getConfiguration().getInt("events-gui.size");
            Inventory inventory = Bukkit.createInventory(null, eventsGuiSize.intValue(), this.title);
            for (EventGUIItem eventGUIItem : this.items) {
                ItemStack item = eventGUIItem.getItem();
                ItemStack otherItem = item != null ? item.clone() : null;
                if (ItemStackUtil.isValid(otherItem)) {
                    Objects.requireNonNull(otherItem);
                    ItemMeta meta = otherItem.getItemMeta();
                    meta.setDisplayName(this.plugin.getPlaceholders().replacePlaceholders((Player) sender,
                            meta.getDisplayName(), "", true));
                    if (meta.hasLore()) {
                        List<String> lore = meta.getLore();
                        List<String> expanded = new ArrayList<>(lore.size());
                        for (String line : lore) {
                            expanded.add(this.plugin.getPlaceholders()
                                    .replacePlaceholders((Player) sender, line, "", true));
                        }

                        List<String> visible = new ArrayList<>();
                        for (String line : expanded) {
                            if (!line.contains("[display=false]") && !line.contains("[display=!true]")) {
                                visible.add(line);
                            }
                        }

                        List<String> resolvedLore = new ArrayList<>(visible.size());
                        for (String line : visible) {
                            resolvedLore.add(line.replace("[display=true]", "").replace("[display=!false]", ""));
                        }
                        meta.setLore(resolvedLore);
                    }
                    otherItem.setItemMeta(meta);
                    inventory.setItem(eventGUIItem.getSlot(), otherItem);
                }
            }
            ((Player) sender).openInventory(inventory);
        }
        return true;
    }

    @EventHandler
    public final void onClick(InventoryClickEvent event) {
        checkNotNullParameter(event, "e");
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        ItemMeta clickedMeta = clicked == null ? null : clicked.getItemMeta();
        String displayName = clickedMeta == null ? null : clickedMeta.getDisplayName();
        if (!(displayName != null && event.getInventory() != null
                && Objects.equals(event.getView().getTitle(), this.title))) {
            return;
        }

        event.setCancelled(true);
        for (EventGUIItem eventGUIItem : this.items) {
            ItemStack item = eventGUIItem.getItem();
            ItemMeta meta = item == null ? null : item.getItemMeta();
            displayName = meta == null ? null : meta.getDisplayName();
            if (Objects.equals(displayName, event.getCurrentItem().getItemMeta().getDisplayName())) {
                event.getWhoClicked().closeInventory();
                HumanEntity humanEntity = event.getWhoClicked();
                Objects.requireNonNull(humanEntity,
                        "null cannot be cast to non-null type org.bukkit.entity.Player");
                eventGUIItem.execute((Player) humanEntity);
                return;
            }
        }
    }
}
