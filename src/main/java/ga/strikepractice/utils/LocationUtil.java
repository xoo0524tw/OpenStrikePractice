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
    public static boolean isInsideArena(Arena arena, Player player) {
        return isInsideArena(arena, player.getLocation());
    }

    public static boolean isInsideArena(Arena arena, Location location) {
        if (StrikePractice.performanceMode && arena instanceof DefaultArena) {
            return ((DefaultArena) arena).containsChunk(location.getChunk());
        }
        if (arena.hasCornersSet()) {
            return isInsideRegion(location, arena.getCorner1(), arena.getCorner2());
        }
        return arena.getCenter() != null ? location.distanceSquared(arena.getCenter()) < 40000.0 : false;
    }

    public static boolean isInsideRegion(Location location, Location firstCorner, Location secondCorner) {
        if (!(location != null && firstCorner != null && secondCorner != null)) {
            return false;
        }

        if (!(location.getWorld() == firstCorner.getWorld() && firstCorner.getWorld() == secondCorner.getWorld())) {
            return false;
        }

        int blockX = location.getBlockX();
        int blockZ = location.getBlockZ();
        int blockY = location.getBlockY();
        int minX = Math.min(firstCorner.getBlockX(), secondCorner.getBlockX());
        int minY = Math.min(firstCorner.getBlockY(), secondCorner.getBlockY());
        int minZ = Math.min(firstCorner.getBlockZ(), secondCorner.getBlockZ());
        int maxX = Math.max(firstCorner.getBlockX(), secondCorner.getBlockX());
        int maxY = Math.max(firstCorner.getBlockY(), secondCorner.getBlockY());
        int maxZ = Math.max(firstCorner.getBlockZ(), secondCorner.getBlockZ());
        return blockX >= minX && blockX <= maxX && blockY >= minY && blockY <= maxY
                && blockZ >= minZ && blockZ <= maxZ;
    }

    public static Location subtractCoordinates(Location origin, Location offset) {
        return origin.subtract(offset.getX(), offset.getY(), offset.getZ());
    }

    public static Location addRandomOffset(Location location, int radius, boolean includeY) {
        return location.add(StrikePractice.random.nextInt(radius + radius) - radius,
                includeY ? StrikePractice.random.nextInt(radius + radius) - radius : 0.0,
                StrikePractice.random.nextInt(radius + radius) - radius);
    }

    public static List<Location> getCircleLocations(Location location, float radius, int points) {
        ArrayList<Location> locations = new ArrayList<>(points);
        double angleStep = (Math.PI * 2) / points;
        for (int index = 0; index < points; index++) {
            double angle = angleStep * index;
            double offsetX = Math.cos(angle) * radius;
            double offsetZ = Math.sin(angle) * radius;
            locations.add(location.clone().add(offsetX, 0.0, offsetZ));
        }
        return locations;
    }

    public static Set<ChunkKey> getChunksInRegion(World world, int minX, int minZ, int maxX, int maxZ) {
        HashSet<ChunkKey> chunks = new HashSet<>();
        int firstChunkX = minX >> 4;
        int firstChunkZ = minZ >> 4;
        int secondChunkX = maxX >> 4;
        int secondChunkZ = maxZ >> 4;
        int minChunkX = Math.min(firstChunkX, secondChunkX);
        int maxChunkX = Math.max(firstChunkX, secondChunkX);
        int minChunkZ = Math.min(firstChunkZ, secondChunkZ);
        int maxChunkZ = Math.max(firstChunkZ, secondChunkZ);
        for (int index = minChunkX; index <= maxChunkX; index++) {
            for (int i = minChunkZ; i <= maxChunkZ; i++) {
                chunks.add(new ChunkKey(world, index, i));
            }
        }
        return chunks;
    }
}
