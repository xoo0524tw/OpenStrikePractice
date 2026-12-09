package ga.strikepractice.utils;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.world.World;

import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class FAWEUtils {
    private FAWEUtils() {}

    public static BukkitRunnable createSlicedPasteTask(
            final World var0,
            final Clipboard var1,
            BlockVector3 var2,
            int var3,
            final Consumer<FAWEUtils.RegionBounds> var4) {
        if (var0 == null) {
            throw new IllegalArgumentException("world cannot be null");
        }
        if (var1 == null) {
            throw new IllegalArgumentException("clipboard cannot be null");
        }
        if (var2 == null) {
            throw new IllegalArgumentException("pasteOrigin cannot be null");
        }
        if (var3 <= 0) {
            throw new IllegalArgumentException("sparedTicks must be > 0");
        }
        Region var5 = var1.getRegion();
        final BlockVector3 var6 = var5.getMinimumPoint();
        final BlockVector3 var7 = var5.getMaximumPoint();
        final int var8 = var6.y();
        final int var9 = var7.y();
        final int var10 = var9 - var8 + 1;
        final List var11 = splitLayers(var8, var9, var3);
        return new BukkitRunnable() {
            private int layerIndex = 0;

            public void run() {
                if (this.layerIndex >= var11.size()) {
                    if (var4 != null) {
                        var4.accept(new FAWEUtils.RegionBounds(var10, var10, 0, var8, var9, true));
                    }
                    this.cancel();
                } else {
                    FAWEUtils.ChunkCoord var1x = (FAWEUtils.ChunkCoord) var11.get(this.layerIndex);
                    CuboidRegion var2x =
                            new CuboidRegion(
                                    var1.getRegion().getWorld(),
                                    BlockVector3.at(var6.x(), var1x.minY, var6.z()),
                                    BlockVector3.at(var7.x(), var1x.maxY, var7.z()));
                    BlockVector3 var3x = BlockVector3.at(var6.x(), var1x.minY, var6.z());
                    try {
                        EditSession var4x = FAWEUtils.createEditSession(var0);
                        try {
                            ForwardExtentCopy var5x =
                                    new ForwardExtentCopy(var1, var2x, var4x, var3x);
                            var5x.setCopyingEntities(false);
                            Operations.complete(var5x);
                        } catch (Throwable var8x) {
                            if (var4x != null) {
                                try {
                                    var4x.close();
                                } catch (Throwable var7x) {
                                    var8x.addSuppressed(var7x);
                                }
                            }
                            throw var8x;
                        }
                        if (var4x != null) {
                            var4x.close();
                        }
                    } catch (Exception var9x) {
                        this.cancel();
                        throw new RuntimeException(
                                "Failed to paste slice y=" + var1x.minY + ".." + var1x.maxY, var9x);
                    }
                    this.layerIndex++;
                    int var10x = var1x.maxY - var8 + 1;
                    int var11x = Math.max(0, var10 - var10x);
                    boolean var6x = this.layerIndex >= var11.size();
                    if (var4 != null) {
                        var4.accept(
                                new FAWEUtils.RegionBounds(
                                        var10, var10x, var11x, var1x.minY, var1x.maxY, var6x));
                    }
                    if (var6x) {
                        this.cancel();
                    }
                }
            }
        };
    }

    private static List<FAWEUtils.ChunkCoord> splitLayers(int var0, int var1, int var2) {
        int var3 = var1 - var0 + 1;
        int var4 = Math.min(var2, var3);
        ArrayList var5 = new ArrayList(var4);
        int var6 = 0;
        int var7 = var0;
        for (int var8 = 0; var8 < var4; var8++) {
            int var9 = var4 - var8;
            int var10 = var3 - var6;
            int var11 = (int) Math.ceil((double) var10 / var9);
            int var12 = var7;
            int var13 = var7 + var11 - 1;
            var5.add(new FAWEUtils.ChunkCoord(var12, var13));
            var7 = var13 + 1;
            var6 += var11;
        }
        return var5;
    }

    private static EditSession createEditSession(World var0) {
        return WorldEdit.getInstance()
                .newEditSessionBuilder()
                .world(var0)
                .allowedRegionsEverywhere()
                .fastMode(true)
                .changeSetNull()
                .limitUnlimited()
                .build();
    }

    private static final class ChunkCoord {
        private final int minY;
        private final int maxY;

        private ChunkCoord(int var1, int var2) {
            this.minY = var1;
            this.maxY = var2;
        }
    }

    public static final class RegionBounds {
        private final int totalLayers;
        private final int pastedLayers;
        private final int remainingLayers;
        private final int sliceMinY;
        private final int sliceMaxY;
        private final boolean done;

        public RegionBounds(int var1, int var2, int var3, int var4, int var5, boolean var6) {
            this.totalLayers = var1;
            this.pastedLayers = var2;
            this.remainingLayers = var3;
            this.sliceMinY = var4;
            this.sliceMaxY = var5;
            this.done = var6;
        }

        public int getTotalLayers() {
            return this.totalLayers;
        }

        public int getPastedLayers() {
            return this.pastedLayers;
        }

        public int getRemainingLayers() {
            return this.remainingLayers;
        }

        public int getSliceMinY() {
            return this.sliceMinY;
        }

        public int getSliceMaxY() {
            return this.sliceMaxY;
        }

        public boolean isDone() {
            return this.done;
        }
    }
}
