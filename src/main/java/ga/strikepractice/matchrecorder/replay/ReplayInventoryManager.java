package ga.strikepractice.matchrecorder.replay;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ReplayInventoryManager {

    public static Map<UUID, List<RecordedMatch>> playerMatchLists = new HashMap<>();

    public static void openInventory(Player var0, int var1) {
        if (playerMatchLists.containsKey(var0.getUniqueId())) {
            openInventory(var0, var1, playerMatchLists.get(var0.getUniqueId()));
        } else {
            openInventory(
                    var0,
                    var1,
                    StrikePractice.getInstance()
                            .getRecordedMatchesManager()
                            .getRecordedDuels()
                            .getOrDefault(var0.getUniqueId(), new ArrayList<>()));
        }
    }

    public static void openInventory(Player var0, int var1, final List<RecordedMatch> var2) {
        if (ReplayCommand.disabled) {
            var0.sendMessage(ChatColor.RED + "Playback feature has not been published yet!");
        } else {
            StrikePractice var3 = StrikePractice.getInstance();
            if (var1 < 1) {
                var1 = 1;
            }
            if (var3.getRecordedMatchesManager().isLoading()) {
                var3.sendMessage(var0, "data-not-loaded");
            } else {
                final Inventory var4 =
                        Bukkit.createInventory(
                                null,
                                45,
                                CommonUtil.translateColors(
                                                var3.getConfiguration()
                                                        .getString("playback-gui-title"))
                                        + " | Page: "
                                        + var1);
                populateInventory(var4, var1, var2);
                var0.openInventory(var4);
                playerMatchLists.put(var0.getUniqueId(), var2);
                final int var5 = var1;
                (new BukkitRunnable() {

                            public void run() {
                                if (!var4.getViewers().isEmpty()) {
                                    ReplayInventoryManager.populateInventory(var4, var5, var2);
                                } else {
                                    this.cancel();
                                }
                            }
                        })
                        .runTaskTimer(var3, 50L, 50L);
            }
        }
    }

    private static void populateInventory(Inventory var0, int var1, List<RecordedMatch> var2) {
        for (int var3 = 0; var3 < 9; var3++) {
            var0.setItem(
                    var3, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        }
        for (int var8 = 36; var8 < 45; var8++) {
            var0.setItem(
                    var8, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        }
        var0.setItem(
                4, ItemStackUtil.createItem(Material.COMPASS, ChatColor.GOLD + "Search (Click)"));
        var0.setItem(9, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        var0.setItem(17, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        var0.setItem(26, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        var0.setItem(35, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        var0.setItem(18, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        var0.setItem(27, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        int var9 = var2.size();
        if (var9 > 21 * var1) {
            var0.setItem(
                    26, ItemStackUtil.createItem(Material.ARROW, ChatColor.GREEN + "Next Page"));
        }
        if (var1 > 1) {
            var0.setItem(
                    18,
                    ItemStackUtil.createItem(Material.ARROW, ChatColor.GREEN + "Previous Page"));
        }
        int var4 = 0;
        int var5 = 21 * (var1 - 1);
        for (RecordedMatch var7 : var2) {
            if (--var5 < 0) {
                if (var4 == 21) {
                    break;
                }
                var0.setItem(
                        new int[] {
                                    10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29,
                                    30, 31, 32, 33, 34
                                }
                                [var4],
                        createMatchItem(var7));
                var4++;
            }
        }
    }

    public static void searchMatches(Player var0, String var1) {
        HashSet var2 = new HashSet();
        String var3 = null;
        var1 = var1.toLowerCase();
        String[] var4 = var1.toLowerCase().split(" ");
        boolean var5 = var1.contains("all") || var1.contains("*");
        label41:
        for (List var7 :
                StrikePractice.getInstance()
                        .getRecordedMatchesManager()
                        .getRecordedDuels()
                        .values()) {
            for (RecordedMatch var9 : (Iterable<RecordedMatch>) (var7)) {
                var3 =
                        (var9.getArenaName()
                                        + var9.getKit().getName()
                                        + var9.getKit().getFancyName()
                                        + var9.getKit().getMergedEditor()
                                        + var9.getPlayers().values()
                                        + var9.getDateFormat()
                                        + var9.getUUID())
                                .replace(" ", "")
                                .toLowerCase();
                if (var5) {
                    var2.add(var9);
                    break;
                }
                for (String var13 : var4) {
                    if (var3.contains(var13)) {
                        var2.add(var9);
                        continue label41;
                    }
                }
            }
        }
        openInventory(var0, 0, new ArrayList<>(var2));
    }

    public static ItemStack createMatchItem(RecordedMatch var0) {
        ItemStack var1 = new ItemStack(Material.PAPER);
        ItemMeta var2 = var1.getItemMeta();
        String var3 = var0.getPlayers().values().toString().replace("[", "").replaceAll("]", "");
        if (var3.length() > 32) {
            var3 = var3.substring(0, 29) + "...";
        }
        boolean var4 =
                var0.updateArena()
                        && var0.getArena() != null
                        && !var0.getArena().needsRollback()
                        && !var0.getArena().isUsing()
                        && var0.getArena().getLoc1() != null
                        && var0.getArena().getLoc2() != null
                        && var0.getArena().getLoc1().getWorld() != null;
        String var5 = var4 ? ChatColor.GREEN + " (Available) " : ChatColor.RED + " (Unavailable) ";
        var2.setDisplayName(ChatColor.AQUA + "Replay: " + var3 + var5);
        ArrayList var6 = new ArrayList();
        var6.add(ChatColor.GOLD + "Date: " + ChatColor.YELLOW + var0.getDateFormat());
        var6.add(ChatColor.GOLD + "Kit: " + ChatColor.YELLOW + var0.getKit().getFancyName());
        var6.add(ChatColor.GOLD + "Arena: " + ChatColor.YELLOW + var0.getArenaName());
        var6.add(
                ChatColor.GOLD
                        + "Length: "
                        + ChatColor.YELLOW
                        + new SimpleDateFormat("mm:ss")
                                .format(
                                        new Date(
                                                StrikePractice.dateFix
                                                        + var0.getEnded()
                                                        - var0.getStarted())));
        var6.add(
                ChatColor.GOLD
                        + "Share this match: "
                        + ChatColor.YELLOW
                        + var0.getUUID()
                                .toString()
                                .substring(var0.getUUID().toString().length() - 4)
                                .toUpperCase());
        var2.setLore(var6);
        var1.setItemMeta(var2);
        return var1;
    }
}
