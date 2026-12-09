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

    public static void open(Player var0, String[] var1, Callback<String[]> var2) {
        if (!StrikePractice.getInstance().getConfiguration().getBoolean("enable-sign-search")) {
            StringBuilder var3 = new StringBuilder();
            for (String var7 : var1) {
                var3.append(var7.trim());
                var3.append(' ');
            }
            var0.sendMessage(
                    CommonUtil.translateColors(
                            StrikePractice.getInstance().getPrefix() + " " + var3));
            var0.closeInventory();
        } else {
            Location var8 =
                    new Location(
                            var0.getWorld(),
                            var0.getLocation().getBlockX(),
                            var0.getLocation().getBlockY(),
                            var0.getLocation().getBlockZ());
            if (var1.length == 0) {
                var1 = new String[] {"", "", "", ""};
            } else if (var1.length == 1) {
                var1 = new String[] {var1[0], "", "", ""};
            } else if (var1.length == 2) {
                var1 = new String[] {var1[0], var1[1], "", ""};
            } else if (var1.length == 3) {
                var1 = new String[] {var1[0], var1[1], var1[2], ""};
            } else if (var1.length > 4) {
                var1 = new String[] {var1[0], var1[1], var1[2], var1[3]};
            }
            var0.sendBlockChange(var8, Material.SIGN_POST, (byte) 0);
            var0.sendSignChange(var8, var1);
            StrikePractice.getInstance()
                    .getNMSProvider()
                    .getAccess()
                    .openSignEditor(var0, var0.getLocation());
            var0.sendBlockChange(var8, var8.getBlock().getType(), var8.getBlock().getData());
            openSigns.put(var0.getUniqueId(), var8);
        }
        callbacks.put(var0.getUniqueId(), var2);
    }

    @EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent var1) {
        UUID var2 = var1.getPlayer().getUniqueId();
        Callback var3 = callbacks.get(var2);
        if (var3 != null) {
            var1.setCancelled(true);
            Scheduler.runSync(
                    () ->
                            var3.run(
                                    new String[] {
                                        var1.getMessage(),
                                        var1.getMessage(),
                                        var1.getMessage(),
                                        var1.getMessage()
                                    }));
        }
        callbacks.remove(var2);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        UUID var2 = var1.getPlayer().getUniqueId();
        callbacks.remove(var2);
        openSigns.remove(var2);
    }

    public static boolean handleSignUpdate(Player var0, SignUpdate var1) {
        if (var0 != null) {
            UUID var2 = var0.getUniqueId();
            if (openSigns.containsKey(var2)) {
                Location var3 = openSigns.get(var2);
                if (var3.getBlockX() == var1.getLocation().getBlockX()
                        && var3.getBlockY() == var1.getLocation().getBlockY()
                        && var3.getBlockZ() == var1.getLocation().getBlockZ()
                        && callbacks.containsKey(var2)) {
                    Scheduler.runSync(
                            () -> {
                                if (callbacks.containsKey(var2) && var1.getText() != null) {
                                    callbacks.get(var2).run(var1.getText());
                                    callbacks.remove(var2);
                                }
                            });
                    return true;
                }
                openSigns.remove(var2);
            }
        }
        return false;
    }

    public static Map<UUID, Location> getOpenSigns() {
        return openSigns;
    }
}
