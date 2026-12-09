package ga.strikepractice.tools;

import kotlin.Pair;

import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Bed.Part;
import org.bukkit.block.data.type.RespawnAnchor;

public class BlockTools {
    public static boolean isAnchorExploding(Block var0) {
        if (var0.getBlockData() instanceof RespawnAnchor) {
            RespawnAnchor var1 = (RespawnAnchor) var0.getBlockData();
            return var1.getCharges() == var1.getMaximumCharges();
        } else {
            return false;
        }
    }

    public static Pair<Block, Block> getBedParts(Block var0) {
        if (var0.getBlockData() instanceof Bed) {
            Bed var1 = (Bed) var0.getBlockData();
            boolean var2 = var1.getPart() == Part.HEAD;
            Block var3 = var2 ? var0 : var0.getRelative(var1.getFacing());
            Block var4 = var2 ? var0.getRelative(var1.getFacing().getOppositeFace()) : var0;
            return new Pair(var3, var4);
        } else {
            return null;
        }
    }
}
