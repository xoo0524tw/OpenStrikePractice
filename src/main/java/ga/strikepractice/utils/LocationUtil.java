package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.utils.world.ChunkKey;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class LocationUtil {
    public static boolean isInsideArena(Arena var0, Player var1) {
        return isInsideArena(var0, var1.getLocation());
    }

    public static boolean isInsideArena(Arena var0, Location var1) {
        if (StrikePractice.performanceMode && var0 instanceof DefaultArena) {
            return ((DefaultArena) var0).containsChunk(var1.getChunk());
        } else if (var0.hasCornersSet()) {
            return isInsideRegion(var1, var0.getCorner1(), var0.getCorner2());
        } else {
            return var0.getCenter() != null
                    ? var1.distanceSquared(var0.getCenter()) < 40000.0
                    : false;
        }
    }

    public static boolean isInsideRegion(Location var0, Location var1, Location var2) {
        if (var0 != null && var1 != null && var2 != null) {
            if (var0.getWorld() == var1.getWorld() && var1.getWorld() == var2.getWorld()) {
                int var3 = var0.getBlockX();
                int var4 = var0.getBlockZ();
                int var5 = var0.getBlockY();
                int var6 = Math.min(var1.getBlockX(), var2.getBlockX());
                int var7 = Math.min(var1.getBlockY(), var2.getBlockY());
                int var8 = Math.min(var1.getBlockZ(), var2.getBlockZ());
                int var9 = Math.max(var1.getBlockX(), var2.getBlockX());
                int var10 = Math.max(var1.getBlockY(), var2.getBlockY());
                int var11 = Math.max(var1.getBlockZ(), var2.getBlockZ());
                return var3 >= var6
                        && var3 <= var9
                        && var5 >= var7
                        && var5 <= var10
                        && var4 >= var8
                        && var4 <= var11;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static Location subtractCoordinates(Location var0, Location var1) {
        return var0.subtract(var1.getX(), var1.getY(), var1.getZ());
    }

    public static Location addRandomOffset(Location var0, int var1, boolean var2) {
        return var0.add(
                StrikePractice.random.nextInt(var1 + var1) - var1,
                var2 ? StrikePractice.random.nextInt(var1 + var1) - var1 : 0.0,
                StrikePractice.random.nextInt(var1 + var1) - var1);
    }

    public static List<Location> getCircleLocations(Location var0, float var1, int var2) {
        ArrayList var3 = new ArrayList(var2);
        double var4 = (Math.PI * 2) / var2;
        for (int var6 = 0; var6 < var2; var6++) {
            double var7 = var4 * var6;
            double var9 = Math.cos(var7) * var1;
            double var11 = Math.sin(var7) * var1;
            var3.add(var0.clone().add(var9, 0.0, var11));
        }
        return var3;
    }

    public static Set<ChunkKey> getChunksInRegion(
            World var0, int var1, int var2, int var3, int var4) {
        HashSet var5 = new HashSet();
        int var6 = var1 >> 4;
        int var7 = var2 >> 4;
        int var8 = var3 >> 4;
        int var9 = var4 >> 4;
        int var10 = Math.min(var6, var8);
        int var11 = Math.max(var6, var8);
        int var12 = Math.min(var7, var9);
        int var13 = Math.max(var7, var9);
        for (int var14 = var10; var14 <= var11; var14++) {
            for (int var15 = var12; var15 <= var13; var15++) {
                var5.add(new ChunkKey(var0, var14, var15));
            }
        }
        return var5;
    }
}
