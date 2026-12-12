package ga.strikepractice.utils.world;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;

public class WorldResetManager {
    private static String world;
    private static boolean goingToRollBack;

    public static boolean resetWorldIfEmpty() {
        World loadedWorld = Bukkit.getWorld(world);
        if (loadedWorld == null) {
            return false;
        }
        if (getPlayerCount() > 0) {
            return false;
        }
        if (Bukkit.getServer().unloadWorld(loadedWorld, false)) {
            Bukkit.getLogger().info("Unloaded the world " + loadedWorld.getName());
            Bukkit.getServer().createWorld(new WorldCreator(loadedWorld.getName()));
            setGoingToRollBack(false);
            return true;
        }
        Bukkit.getLogger().severe("Failed to unload the world " + loadedWorld.getName());
        return false;
    }

    public static int getPlayerCount() {
        World loadedWorld = Bukkit.getWorld(world);
        return loadedWorld == null ? 0 : loadedWorld.getPlayers().size();
    }

    public static boolean isGoingToRollBack() {
        return goingToRollBack;
    }

    public static String getWorld() {
        return world;
    }

    public static void setGoingToRollBack(boolean rollbackPending) {
        goingToRollBack = rollbackPending;
    }

    public static void setWorld(String newWorld) {
        world = newWorld;
    }
}
