package ga.strikepractice.utils.signgui;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.Callback;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SignGUI implements Listener {
    private static final Map<UUID, Location> openSigns = new HashMap<>();
    private static final Map<UUID, Callback<String[]>> callbacks = new ConcurrentHashMap<>();

    public static void open(Player player, String[] lines, Callback<String[]> callback) {
        if (!StrikePractice.getInstance().getConfiguration().getBoolean("enable-sign-search")) {
            StringBuilder builder = new StringBuilder();
            for (String name : lines) {
                builder.append(name.trim());
                builder.append(' ');
            }
            player.sendMessage(CommonUtil.translateColors(
                    StrikePractice.getInstance().getPrefix() + " " + builder));
            player.closeInventory();
        } else {
            Location location = new Location(player.getWorld(), player.getLocation().getBlockX(),
                    player.getLocation().getBlockY(), player.getLocation().getBlockZ());
            if (lines.length == 0) {
                lines = new String[] {"", "", "", ""};
            } else if (lines.length == 1) {
                lines = new String[] {lines[0], "", "", ""};
            } else if (lines.length == 2) {
                lines = new String[] {lines[0], lines[1], "", ""};
            } else if (lines.length == 3) {
                lines = new String[] {lines[0], lines[1], lines[2], ""};
            } else if (lines.length > 4) {
                lines = new String[] {lines[0], lines[1], lines[2], lines[3]};
            }
            player.sendBlockChange(location, Material.SIGN_POST, (byte) 0);
            player.sendSignChange(location, lines);
            StrikePractice.getInstance().getNMSProvider().getAccess().openSignEditor(player, player.getLocation());
            player.sendBlockChange(location, location.getBlock().getType(), location.getBlock().getData());
            openSigns.put(player.getUniqueId(), location);
        }
        callbacks.put(player.getUniqueId(), callback);
    }

    @EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        Callback<String[]> callback = callbacks.get(playerId);
        if (callback != null) {
            event.setCancelled(true);
            Scheduler.runSync(() -> callback.run(new String[] {
                event.getMessage(), event.getMessage(), event.getMessage(), event.getMessage()
            }));
        }
        callbacks.remove(playerId);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        callbacks.remove(playerId);
        openSigns.remove(playerId);
    }

    public static boolean handleSignUpdate(Player player, SignUpdate signUpdate) {
        if (player != null) {
            UUID playerId = player.getUniqueId();
            if (openSigns.containsKey(playerId)) {
                Location location = openSigns.get(playerId);
                if (location.getBlockX() == signUpdate.getLocation().getBlockX()
                        && location.getBlockY() == signUpdate.getLocation().getBlockY()
                        && location.getBlockZ() == signUpdate.getLocation().getBlockZ()
                        && callbacks.containsKey(playerId)) {
                    Scheduler.runSync(() -> {
                        if (callbacks.containsKey(playerId) && signUpdate.getText() != null) {
                            callbacks.get(playerId).run(signUpdate.getText());
                            callbacks.remove(playerId);
                        }
                    });
                    return true;
                }
                openSigns.remove(playerId);
            }
        }
        return false;
    }

    public static Map<UUID, Location> getOpenSigns() {
        return openSigns;
    }
}
