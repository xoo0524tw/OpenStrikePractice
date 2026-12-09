package ga.strikepractice.utils.world.chunkgenerator;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.ChunkGenerator.BiomeGrid;
import org.bukkit.generator.ChunkGenerator.ChunkData;

import java.util.Random;

public class EmptyChunkGeneratorNewer extends ChunkGenerator {
    private static final EmptyChunkGeneratorNewer emptyChunkGenerator =
            new EmptyChunkGeneratorNewer();
    private final byte[] buf = new byte[65536];

    public ChunkData generateChunkData(
            World var1, Random var2, int var3, int var4, BiomeGrid var5) {
        return Bukkit.createChunkData(var1);
    }

    public static EmptyChunkGeneratorNewer getEmptychunkgenerator() {
        return emptyChunkGenerator;
    }
}
