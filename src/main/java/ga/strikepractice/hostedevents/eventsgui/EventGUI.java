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

    public EventGUI(StrikePractice var1) {
        this.plugin = var1;
        List var10001 = this.plugin.getConfiguration().getList("events-gui.items");
        Iterable var2 = var10001;
        EventGUI var20 = this;
        Iterable var4 = var2;
        ArrayList var5 = new ArrayList();
        Iterable var7 = var4;
        for (Object var10 : var7) {
            Object var11 = var10;
            Object var13 = var11;
            EventGUIItem var10000;
            if (var13 instanceof EventGUIItem) {
                Object var15 = var13;
                EventGUIItem var16 = (EventGUIItem) var15;
                ItemFlagUtil.hideAllFlags(((EventGUIItem) var13).getItem());
                var10000 = (EventGUIItem) var15;
            } else {
                var10000 = null;
            }
            if (var10000 != null) {
                EventGUIItem var18 = var10000;
                var5.add(var18);
            }
        }
        this.items = var5;
        String var21 = this.plugin.getConfiguration().getString("events-gui.title");
        this.title = CommonUtilKt.translateColors(var21);
    }

    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player) {
            CommandSender var5 = sender;
            Integer var10001 = this.plugin.getConfiguration().getInt("events-gui.size");
            Inventory var6 = Bukkit.createInventory(null, var10001.intValue(), this.title);
            for (EventGUIItem var8 : this.items) {
                ItemStack var10000 = var8.getItem();
                ItemStack var9 = var10000 != null ? var10000.clone() : null;
                if (ItemStackUtil.isValid(var9)) {
                    Intrinsics.checkNotNull(var9);
                    ItemMeta var10 = var9.getItemMeta();
                    var10.setDisplayName(
                            this.plugin
                                    .getPlaceholders()
                                    .replacePlaceholders(
                                            (Player) var5, var10.getDisplayName(), "", true));
                    if (var10.hasLore()) {
                        List var43 = var10.getLore();
                        Iterable var11 = var43;
                        ItemMeta var20 = var10;
                        boolean var12 = false;
                        Iterable var13 = var11;
                        ArrayList var14 =
                                new ArrayList(CollectionsKt.collectionSizeOrDefault(var11, 10));
                        boolean var15 = false;
                        for (Object var17 : var13) {
                            String var18 = (String) var17;
                            ArrayList var21 = var14;
                            var21.add(
                                    this.plugin
                                            .getPlaceholders()
                                            .replacePlaceholders((Player) var5, var18, "", true));
                        }
                        var11 = var14;
                        var20 = var20;
                        var12 = false;
                        var13 = var11;
                        var14 = new ArrayList();
                        var15 = false;
                        for (Object var34 : var13) {
                            String var36 = (String) var34;
                            if (!StringsKt.contains(var36, "[display=false]", false)
                                    && !StringsKt.contains(var36, "[display=!true]", false)) {
                                var14.add(var34);
                            }
                        }
                        var11 = var14;
                        var20 = var20;
                        var12 = false;
                        var13 = var11;
                        var14 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var11, 10));
                        var15 = false;
                        for (Object var35 : var13) {
                            String var37 = (String) var35;
                            ArrayList var42 = var14;
                            var42.add(
                                    StringsKt.replace(
                                            StringsKt.replace(var37, "[display=true]", "", false),
                                            "[display=!false]",
                                            "",
                                            false));
                        }
                        var20.setLore(var14);
                    }
                    var9.setItemMeta(var10);
                    var6.setItem(var8.getSlot(), var9);
                }
            }
            ((Player) var5).openInventory(var6);
        }
        return true;
    }

    @EventHandler
    public final void onClick(InventoryClickEvent e) {
        if (e.getWhoClicked() instanceof Player) {
            String var9;
            label43:
            {
                ItemStack var10000 = e.getCurrentItem();
                if (var10000 != null) {
                    ItemMeta var8 = var10000.getItemMeta();
                    if (var8 != null) {
                        var9 = var8.getDisplayName();
                        break label43;
                    }
                }
                var9 = null;
            }
            if (var9 != null
                    && e.getInventory() != null
                    && Intrinsics.areEqual(e.getView().getTitle(), this.title)) {
                e.setCancelled(true);
                Iterable var2 = this.items;
                for (Object var5 : var2) {
                    EventGUIItem var6;
                    label29:
                    {
                        var6 = (EventGUIItem) var5;
                        ItemStack var10 = var6.getItem();
                        if (var10 != null) {
                            ItemMeta var11 = var10.getItemMeta();
                            if (var11 != null) {
                                var9 = var11.getDisplayName();
                                break label29;
                            }
                        }
                        var9 = null;
                    }
                    if (Intrinsics.areEqual(
                            var9, e.getCurrentItem().getItemMeta().getDisplayName())) {
                        e.getWhoClicked().closeInventory();
                        HumanEntity var10001 = e.getWhoClicked();
                        Intrinsics.checkNotNull(
                                var10001,
                                "null cannot be cast to non-null type org.bukkit.entity.Player");
                        var6.execute((Player) var10001);
                        return;
                    }
                }
            }
        }
    }
}
