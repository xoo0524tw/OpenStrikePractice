package ga.strikepractice.utils.world.chunkgenerator;

import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;

import java.util.Random;

public class EmptyChunkGeneratorOlder extends ChunkGenerator {
    private final byte[] buf = new byte[65536];

    public byte[] generate(World world, Random random, int chunkX, int chunkZ) {
        return this.buf;
    }
}
