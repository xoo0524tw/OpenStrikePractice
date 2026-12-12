package ga.strikepractice.arena.blockupdater;

import net.minecraft.server.v1_8_R3.Block;
import net.minecraft.server.v1_8_R3.BlockPosition;
import net.minecraft.server.v1_8_R3.Chunk;
import net.minecraft.server.v1_8_R3.IBlockData;
import net.minecraft.server.v1_8_R3.WorldServer;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;

public class NMS18R3BlockUpdater implements BlockUpdater {
    private int chunksLoadedCount = 0;

    @Override
    public void setBlock(Location location, Material material, byte data) {
        if (!location.getChunk().isLoaded()) {
            this.chunksLoadedCount++;
            location.getChunk().load(false);
            if (this.chunksLoadedCount % 250 == 0 && this.chunksLoadedCount > 5000) {
                Bukkit.getLogger().warning(
                        "StrikePractice needs to do a lot of chunk loading when resetting arenas. Consider changing chunk gc/unload settings or trying 'experimental-chunk-updater: false'");
            }
        }
        World world = location.getWorld();
        int blockX = location.getBlockX();
        int blockY = location.getBlockY();
        int blockZ = location.getBlockZ();
        WorldServer worldServer = ((CraftWorld) world).getHandle();
        Chunk chunk = worldServer.getChunkAt(blockX >> 4, blockZ >> 4);
        BlockPosition blockPosition = new BlockPosition(blockX, blockY, blockZ);
        IBlockData iBlockData = Block.getByCombinedId(material.getId() + (data << 12));
        chunk.a(blockPosition, iBlockData);
    }
}
