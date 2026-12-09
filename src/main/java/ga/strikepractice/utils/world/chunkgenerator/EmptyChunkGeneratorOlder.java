package ga.strikepractice.utils.world.chunkgenerator;

import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;

import java.util.Random;

public class EmptyChunkGeneratorOlder extends ChunkGenerator {
    private final byte[] buf = new byte[65536];

    public byte[] generate(World var1, Random var2, int var3, int var4) {
        return this.buf;
    }
}
