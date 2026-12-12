package ga.strikepractice.utils.world;

import org.bukkit.Chunk;
import org.bukkit.World;

import java.util.Objects;

public class ChunkKey {
    private final World world;
    private final int x;
    private final int z;

    public static ChunkKey of(Chunk chunk) {
        return new ChunkKey(chunk);
    }

    public ChunkKey(World world, int x, int z) {
        this.world = world;
        this.x = x;
        this.z = z;
    }

    public ChunkKey(Chunk chunk) {
        this(chunk.getWorld(), chunk.getX(), chunk.getZ());
    }

    public World getWorld() {
        return this.world;
    }

    public int getX() {
        return this.x;
    }

    public int getZ() {
        return this.z;
    }

    public boolean matches(Chunk chunk) {
        return chunk.getWorld().equals(this.world) && chunk.getX() == this.x && chunk.getZ() == this.z;
    }

    public Chunk getChunk() {
        return this.world.getChunkAt(this.x, this.z);
    }

    public boolean isLoaded() {
        return this.world.isChunkLoaded(this.x, this.z);
    }

    public Chunk getChunkIfLoaded() {
        return this.isLoaded() ? this.world.getChunkAt(this.x, this.z) : null;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other != null && this.getClass() == other.getClass())) {
            return false;
        }

        ChunkKey chunkKey = (ChunkKey) other;
        return this.x == chunkKey.x && this.z == chunkKey.z && Objects.equals(this.world, chunkKey.world);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.world, this.x, this.z);
    }

    @Override
    public String toString() {
        return "ChunkKey{world=" + this.world.getName() + ", x=" + this.x + ", z=" + this.z + "}";
    }
}
