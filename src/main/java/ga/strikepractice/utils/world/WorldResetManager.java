package ga.strikepractice.utils.world;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;

public class WorldResetManager {
    private static String world;
    private static boolean goingToRollBack;

    public static boolean resetWorldIfEmpty() {
        World var0 = Bukkit.getWorld(world);
        if (var0 == null) {
            return false;
        } else if (getPlayerCount() > 0) {
            return false;
        } else if (Bukkit.getServer().unloadWorld(var0, false)) {
            Bukkit.getLogger().info("Unloaded the world " + var0.getName());
            Bukkit.getServer().createWorld(new WorldCreator(var0.getName()));
            setGoingToRollBack(false);
            return true;
        } else {
            Bukkit.getLogger().severe("Failed to unload the world " + var0.getName());
            return false;
        }
    }

    public static int getPlayerCount() {
        World var0 = Bukkit.getWorld(world);
        return var0 == null ? 0 : var0.getPlayers().size();
    }

    public static boolean isGoingToRollBack() {
        return goingToRollBack;
    }

    public static String getWorld() {
        return world;
    }

    public static void setGoingToRollBack(boolean var0) {
        goingToRollBack = var0;
    }

    public static void setWorld(String var0) {
        world = var0;
    }
}
