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

    public static void openInventory(Player player, int page) {
        if (playerMatchLists.containsKey(player.getUniqueId())) {
            openInventory(player, page, playerMatchLists.get(player.getUniqueId()));
        } else {
            openInventory(player, page, StrikePractice.getInstance().getRecordedMatchesManager()
                    .getRecordedDuels().getOrDefault(player.getUniqueId(), new ArrayList<>()));
        }
    }

    public static void openInventory(Player player, int page, final List<RecordedMatch> recordedMatches) {
        if (ReplayCommand.disabled) {
            player.sendMessage(ChatColor.RED + "Playback feature has not been published yet!");
        } else {
            StrikePractice plugin = StrikePractice.getInstance();
            if (page < 1) {
                page = 1;
            }
            if (plugin.getRecordedMatchesManager().isLoading()) {
                plugin.sendMessage(player, "data-not-loaded");
            } else {
                final Inventory inventory = Bukkit.createInventory(null, 45, CommonUtil.translateColors(
                        plugin.getConfiguration().getString("playback-gui-title")) + " | Page: " + page);
                populateInventory(inventory, page, recordedMatches);
                player.openInventory(inventory);
                playerMatchLists.put(player.getUniqueId(), recordedMatches);
                final int pageNumber = page;
                (new BukkitRunnable() {
                    public void run() {
                        if (!inventory.getViewers().isEmpty()) {
                            ReplayInventoryManager.populateInventory(inventory, pageNumber, recordedMatches);
                        } else {
                            this.cancel();
                        }
                    }
                }).runTaskTimer(plugin, 50L, 50L);
            }
        }
    }

    private static void populateInventory(Inventory inventory, int page, List<RecordedMatch> recordedMatches) {
        for (int index = 0; index < 9; index++) {
            inventory.setItem(index, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        }
        for (int i = 36; i < 45; i++) {
            inventory.setItem(i, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        }
        inventory.setItem(4, ItemStackUtil.createItem(Material.COMPASS, ChatColor.GOLD + "Search (Click)"));
        inventory.setItem(9, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        inventory.setItem(17, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        inventory.setItem(26, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        inventory.setItem(35, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        inventory.setItem(18, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        inventory.setItem(27, ItemStackUtil.createItem(Material.STAINED_GLASS_PANE, " ", (byte) 15));
        int size = recordedMatches.size();
        if (size > 21 * page) {
            inventory.setItem(26, ItemStackUtil.createItem(Material.ARROW, ChatColor.GREEN + "Next Page"));
        }
        if (page > 1) {
            inventory.setItem(18, ItemStackUtil.createItem(Material.ARROW, ChatColor.GREEN + "Previous Page"));
        }
        int j = 0;
        int offset = 21 * (page - 1);
        for (RecordedMatch recordedMatch : recordedMatches) {
            if (--offset < 0) {
                if (j == 21) {
                    break;
                }
                inventory.setItem(new int[] {
                    10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34
                }
                [j], createMatchItem(recordedMatch));
                j++;
            }
        }
    }

    public static void searchMatches(Player player, String query) {
        HashSet<RecordedMatch> matches = new HashSet<>();
        String searchableText = null;
        query = query.toLowerCase();
        String[] parts = query.toLowerCase().split(" ");
        boolean all = query.contains("all") || query.contains("*");
        for (List<RecordedMatch> playerMatches
                : StrikePractice.getInstance().getRecordedMatchesManager().getRecordedDuels().values()) {
            for (RecordedMatch recordedMatch : (Iterable<RecordedMatch>) (playerMatches)) {
                searchableText = (recordedMatch.getArenaName() + recordedMatch.getKit().getName()
                        + recordedMatch.getKit().getFancyName() + recordedMatch.getKit().getMergedEditor()
                        + recordedMatch.getPlayers().values() + recordedMatch.getDateFormat()
                        + recordedMatch.getUUID()).replace(" ", "").toLowerCase();
                if (all || containsSearchTerm(searchableText, parts)) {
                    matches.add(recordedMatch);
                    break;
                }
            }
        }
        openInventory(player, 0, new ArrayList<>(matches));
    }

    private static boolean containsSearchTerm(String text, String[] terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }

    public static ItemStack createMatchItem(RecordedMatch recordedMatch) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        String playerNames = recordedMatch.getPlayers().values().toString().replace("[", "").replaceAll("]", "");
        if (playerNames.length() > 32) {
            playerNames = playerNames.substring(0, 29) + "...";
        }
        boolean available = recordedMatch.updateArena() && recordedMatch.getArena() != null
                && !recordedMatch.getArena().needsRollback() && !recordedMatch.getArena().isUsing()
                && recordedMatch.getArena().getLoc1() != null && recordedMatch.getArena().getLoc2() != null
                && recordedMatch.getArena().getLoc1().getWorld() != null;
        String availability = available ? ChatColor.GREEN + " (Available) " : ChatColor.RED + " (Unavailable) ";
        meta.setDisplayName(ChatColor.AQUA + "Replay: " + playerNames + availability);
        ArrayList<String> lore = new ArrayList<>();
        lore.add(ChatColor.GOLD + "Date: " + ChatColor.YELLOW + recordedMatch.getDateFormat());
        lore.add(ChatColor.GOLD + "Kit: " + ChatColor.YELLOW + recordedMatch.getKit().getFancyName());
        lore.add(ChatColor.GOLD + "Arena: " + ChatColor.YELLOW + recordedMatch.getArenaName());
        lore.add(ChatColor.GOLD + "Length: " + ChatColor.YELLOW + new SimpleDateFormat("mm:ss")
                .format(new Date(StrikePractice.dateFix + recordedMatch.getEnded() - recordedMatch.getStarted())));
        lore.add(ChatColor.GOLD + "Share this match: " + ChatColor.YELLOW + recordedMatch.getUUID()
                .toString().substring(recordedMatch.getUUID().toString().length() - 4).toUpperCase());
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
