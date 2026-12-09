package ga.strikepractice.utils.world;

import org.bukkit.Chunk;
import org.bukkit.World;

import java.util.Objects;

public class ChunkKey {
    private final World world;
    private final int x;
    private final int z;

    public static ChunkKey of(Chunk var0) {
        return new ChunkKey(var0);
    }

    public ChunkKey(World var1, int var2, int var3) {
        this.world = var1;
        this.x = var2;
        this.z = var3;
    }

    public ChunkKey(Chunk var1) {
        this(var1.getWorld(), var1.getX(), var1.getZ());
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

    public boolean matches(Chunk var1) {
        return var1.getWorld().equals(this.world) && var1.getX() == this.x && var1.getZ() == this.z;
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
    public boolean equals(Object var1) {
        if (this == var1) {
            return true;
        } else if (var1 != null && this.getClass() == var1.getClass()) {
            ChunkKey var2 = (ChunkKey) var1;
            return this.x == var2.x && this.z == var2.z && Objects.equals(this.world, var2.world);
        } else {
            return false;
        }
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
