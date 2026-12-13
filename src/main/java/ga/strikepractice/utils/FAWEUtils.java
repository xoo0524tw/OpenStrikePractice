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

    public static BukkitRunnable createSlicedPasteTask(final World world, final Clipboard clipboard,
            BlockVector3 origin, int blocksPerTick, final Consumer<FAWEUtils.RegionBounds> consumer) {
        if (world == null) {
            throw new IllegalArgumentException("world cannot be null");
        }
        if (clipboard == null) {
            throw new IllegalArgumentException("clipboard cannot be null");
        }
        if (origin == null) {
            throw new IllegalArgumentException("pasteOrigin cannot be null");
        }
        if (blocksPerTick <= 0) {
            throw new IllegalArgumentException("sparedTicks must be > 0");
        }
        Region region = clipboard.getRegion();
        final BlockVector3 minimumPoint = region.getMinimumPoint();
        final BlockVector3 maximumPoint = region.getMaximumPoint();
        final int minY = minimumPoint.y();
        final int maxY = maximumPoint.y();
        final int height = maxY - minY + 1;
        final List<FAWEUtils.ChunkCoord> layers = splitLayers(minY, maxY, blocksPerTick);
        return new BukkitRunnable() {
            private int layerIndex = 0;

            public void run() {
                if (this.layerIndex >= layers.size()) {
                    if (consumer != null) {
                        consumer.accept(new FAWEUtils.RegionBounds(height, height, 0, minY, maxY, true));
                    }
                    this.cancel();
                } else {
                    FAWEUtils.ChunkCoord chunkCoord = layers.get(this.layerIndex);
                    CuboidRegion cuboidRegion = new CuboidRegion(clipboard.getRegion().getWorld(),
                            BlockVector3.at(minimumPoint.x(), chunkCoord.minY, minimumPoint.z()),
                            BlockVector3.at(maximumPoint.x(), chunkCoord.maxY, maximumPoint.z()));
                    BlockVector3 sliceOrigin = BlockVector3.at(minimumPoint.x(), chunkCoord.minY, minimumPoint.z());
                    try {
                        EditSession editSession = FAWEUtils.createEditSession(world);
                        try {
                            ForwardExtentCopy forwardExtentCopy =
                                    new ForwardExtentCopy(clipboard, cuboidRegion, editSession, sliceOrigin);
                            forwardExtentCopy.setCopyingEntities(false);
                            Operations.complete(forwardExtentCopy);
                        } catch (Throwable failure) {
                            if (editSession != null) {
                                try {
                                    editSession.close();
                                } catch (Throwable throwable) {
                                    if (throwable != failure) {
                                        failure.addSuppressed(throwable);
                                    }
                                }
                            }
                            throw failure;
                        }
                        if (editSession != null) {
                            editSession.close();
                        }
                    } catch (Exception failure) {
                        this.cancel();
                        throw new RuntimeException("Failed to paste slice y="
                                + chunkCoord.minY + ".." + chunkCoord.maxY, failure);
                    }
                    this.layerIndex++;
                    int layerHeight = chunkCoord.maxY - minY + 1;
                    int remaining = Math.max(0, height - layerHeight);
                    boolean size = this.layerIndex >= layers.size();
                    if (consumer != null) {
                        consumer.accept(new FAWEUtils.RegionBounds(height,
                                layerHeight, remaining, chunkCoord.minY, chunkCoord.maxY, size));
                    }
                    if (size) {
                        this.cancel();
                    }
                }
            }
        };
    }

    private static List<FAWEUtils.ChunkCoord> splitLayers(int minY, int maxY, int layersPerBatch) {
        int height = maxY - minY + 1;
        int sliceCount = Math.min(layersPerBatch, height);
        ArrayList<ChunkCoord> slices = new ArrayList<>(sliceCount);
        int processed = 0;
        int currentY = minY;
        for (int index = 0; index < sliceCount; index++) {
            int remainingLayers = sliceCount - index;
            int remainingSlices = height - processed;
            int sliceHeight = (int) Math.ceil((double) remainingSlices / remainingLayers);
            int startY = currentY;
            int endY = currentY + sliceHeight - 1;
            slices.add(new FAWEUtils.ChunkCoord(startY, endY));
            currentY = endY + 1;
            processed += sliceHeight;
        }
        return slices;
    }

    private static EditSession createEditSession(World world) {
        return WorldEdit.getInstance().newEditSessionBuilder().world(world)
                .allowedRegionsEverywhere().fastMode(true).changeSetNull().limitUnlimited().build();
    }

    private static final class ChunkCoord {
        private final int minY;
        private final int maxY;

        private ChunkCoord(int minY, int maxY) {
            this.minY = minY;
            this.maxY = maxY;
        }
    }

    public static final class RegionBounds {
        private final int totalLayers;
        private final int pastedLayers;
        private final int remainingLayers;
        private final int sliceMinY;
        private final int sliceMaxY;
        private final boolean done;

        public RegionBounds(int totalLayers, int pastedLayers, int remainingLayers,
                int sliceMinY, int sliceMaxY, boolean done) {
            this.totalLayers = totalLayers;
            this.pastedLayers = pastedLayers;
            this.remainingLayers = remainingLayers;
            this.sliceMinY = sliceMinY;
            this.sliceMaxY = sliceMaxY;
            this.done = done;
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
