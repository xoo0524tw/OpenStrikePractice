package ga.strikepractice.tools;

import kotlin.Pair;

import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Bed.Part;
import org.bukkit.block.data.type.RespawnAnchor;

public class BlockTools {
    public static boolean isAnchorExploding(Block block) {
        if (!(block.getBlockData() instanceof RespawnAnchor)) {
            return false;
        }

        RespawnAnchor respawnAnchor = (RespawnAnchor) block.getBlockData();
        return respawnAnchor.getCharges() == respawnAnchor.getMaximumCharges();
    }

    public static Pair<Block, Block> getBedParts(Block block) {
        if (!(block.getBlockData() instanceof Bed)) {
            return null;
        }

        Bed bed = (Bed) block.getBlockData();
        boolean head = bed.getPart() == Part.HEAD;
        Block headBlock = head ? block : block.getRelative(bed.getFacing());
        Block footBlock = head ? block.getRelative(bed.getFacing().getOppositeFace()) : block;
        return new Pair(headBlock, footBlock);
    }
}
