package ga.strikepractice.arena;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.blockupdater.BlockUpdaterProvider;
import ga.strikepractice.utils.BlockDataUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collection;

@APIClass
public class DefaultCachedBlockChange implements CachedBlockChange {

    private final Material oldMaterial;

    private final byte oldData;

    private final Location location;

    private Object blockData;

    private ItemStack[] chestInventory;

    private boolean isResetSupported = true;

    public DefaultCachedBlockChange(Location var1, Block var2) {
        this(var1, var2.getType(), var2.getData());
        this.blockData = BlockDataUtil.getBlockData(var2);
        this.isResetSupported = !ItemStackUtil.isValid(var2) || this.blockData != null;
        if (!this.isResetSupported) {
            SPDebugger.debug(
                    "Change not supported for resetting, possibly because it's a new material: "
                            + this);
        } else if (SPDebugger.getTRACE()) {
            SPDebugger.trace("Change supported for resetting: " + this);
        }
    }

    public DefaultCachedBlockChange(Location var1, Material var2, byte var3) {
        if (var2 == null) {
            var2 = Material.AIR;
        }
        this.oldMaterial = var2;
        this.oldData = var3;
        this.location = var1;
        this.saveChest(var1);
        if (SPDebugger.getTRACE()) {
            SPDebugger.trace("Created block change " + this);
        }
    }

    @Deprecated
    public static CachedBlockChange getByLocation(
            Location var0, Collection<DefaultCachedBlockChange> var1) {
        for (CachedBlockChange var3 : var1) {
            if (var0.equals(var3.getLocation())) {
                return var3;
            }
        }
        return null;
    }

    private void saveChest(Location var1) {
        try {
            Block var2 = var1.getBlock();
            if (var2.getType() == Material.CHEST || var2.getType() == Material.TRAPPED_CHEST) {
                Chest var3 = (Chest) var2.getState();
                InventoryHolder var4 = var3.getInventory().getHolder();
                this.chestInventory =
                        Arrays.stream(var4.getInventory().getContents())
                                .map(
                                        var0 ->
                                                var0 == null
                                                        ? new ItemStack(Material.AIR)
                                                        : var0.clone())
                                .toArray(ItemStack[]::new);
                for (ItemStack var8 : this.chestInventory) {
                    if (var8 != null && var8.getAmount() == 0) {
                        var8.setAmount(1);
                    }
                }
            }
        } catch (Exception var9) {
            Bukkit.getLogger().info("StrikePractice >> Arena regen failed to save chest contents");
            if (SPDebugger.getDEBUG()) {
                var9.printStackTrace();
            }
        }
    }

    @Override
    public void reset(boolean var1) {
        try {
            if (this.location != null && this.oldMaterial != null) {
                if (this.blockData != null) {
                    if (SPDebugger.getTRACE()) {
                        SPDebugger.trace("Resetting blockdata only: " + this.blockData);
                    }
                    BlockDataUtil.setBlockData(this.location.getBlock(), this.blockData);
                } else {
                    BlockUpdaterProvider.getUpdater(var1).resetBlock(this);
                    if (this.chestInventory != null
                            && (this.oldMaterial == Material.CHEST
                                    || this.oldMaterial == Material.TRAPPED_CHEST)) {
                        Block var2 = this.location.getBlock();
                        Chest var3 = (Chest) var2.getState();
                        InventoryHolder var4 = var3.getInventory().getHolder();
                        var4.getInventory().setContents(this.chestInventory);
                        for (ItemStack var8 : var4.getInventory().getContents()) {
                            if (var8 != null && var8.getAmount() <= 0) {
                                var8.setAmount(1);
                            }
                        }
                    }
                }
            }
        } catch (Exception var9) {
            Bukkit.getLogger().warning("Failed to reset arena block " + this);
            var9.printStackTrace();
        }
    }

    @Override
    public Location getLocation() {
        return this.location;
    }

    @Override
    public Material getOldMaterial() {
        return this.oldMaterial;
    }

    @Override
    public short getOldData() {
        return this.oldData;
    }

    @Override
    public int getX() {
        return this.location.getBlockX();
    }

    @Override
    public int getY() {
        return this.location.getBlockY();
    }

    @Override
    public int getZ() {
        return this.location.getBlockZ();
    }

    @Override
    public boolean isResetSupported() {
        return this.isResetSupported;
    }

    @Override
    public String toString() {
        return new SerializableLocation(this.getLocation()).toReadableString()
                + ":"
                + this.getOldMaterial()
                + ":"
                + this.getOldData()
                + ", blockData="
                + this.blockData
                + ", chestInventory="
                + Arrays.toString(this.chestInventory)
                + ", isResetSupported="
                + this.isResetSupported;
    }
}
