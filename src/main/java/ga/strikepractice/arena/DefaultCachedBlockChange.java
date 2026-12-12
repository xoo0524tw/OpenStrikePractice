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

    public DefaultCachedBlockChange(Location location, Block block) {
        this(location, block.getType(), block.getData());
        this.blockData = BlockDataUtil.getBlockData(block);
        this.isResetSupported = !ItemStackUtil.isValid(block) || this.blockData != null;
        if (!this.isResetSupported) {
            SPDebugger.debug("Change not supported for resetting, possibly because it's a new material: " + this);
        } else if (SPDebugger.getTRACE()) {
            SPDebugger.trace("Change supported for resetting: " + this);
        }
    }

    public DefaultCachedBlockChange(Location location, Material oldMaterial, byte oldData) {
        if (oldMaterial == null) {
            oldMaterial = Material.AIR;
        }
        this.oldMaterial = oldMaterial;
        this.oldData = oldData;
        this.location = location;
        this.saveChest(location);
        if (SPDebugger.getTRACE()) {
            SPDebugger.trace("Created block change " + this);
        }
    }

    @Deprecated
    public static CachedBlockChange getByLocation(
            Location location, Collection<DefaultCachedBlockChange> defaultCachedBlockChanges) {
        for (CachedBlockChange cachedBlockChange : defaultCachedBlockChanges) {
            if (location.equals(cachedBlockChange.getLocation())) {
                return cachedBlockChange;
            }
        }
        return null;
    }

    private void saveChest(Location location) {
        try {
            Block block = location.getBlock();
            if (block.getType() == Material.CHEST || block.getType() == Material.TRAPPED_CHEST) {
                Chest chest = (Chest) block.getState();
                InventoryHolder inventoryHolder = chest.getInventory().getHolder();
                this.chestInventory = Arrays.stream(inventoryHolder.getInventory().getContents()).map(item ->
                        item == null ? new ItemStack(Material.AIR) : item.clone()).toArray(ItemStack[]::new);
                for (ItemStack item : this.chestInventory) {
                    if (item != null && item.getAmount() == 0) {
                        item.setAmount(1);
                    }
                }
            }
        } catch (Exception failure) {
            Bukkit.getLogger().info("StrikePractice >> Arena regen failed to save chest contents");
            if (SPDebugger.getDEBUG()) {
                failure.printStackTrace();
            }
        }
    }

    @Override
    public void reset(boolean useBukkit) {
        try {
            if (this.location != null && this.oldMaterial != null) {
                if (this.blockData != null) {
                    if (SPDebugger.getTRACE()) {
                        SPDebugger.trace("Resetting blockdata only: " + this.blockData);
                    }
                    BlockDataUtil.setBlockData(this.location.getBlock(), this.blockData);
                } else {
                    BlockUpdaterProvider.getUpdater(useBukkit).resetBlock(this);
                    if (this.chestInventory != null && (this.oldMaterial == Material.CHEST
                            || this.oldMaterial == Material.TRAPPED_CHEST)) {
                        Block block = this.location.getBlock();
                        Chest chest = (Chest) block.getState();
                        InventoryHolder inventoryHolder = chest.getInventory().getHolder();
                        inventoryHolder.getInventory().setContents(this.chestInventory);
                        for (ItemStack item : inventoryHolder.getInventory().getContents()) {
                            if (item != null && item.getAmount() <= 0) {
                                item.setAmount(1);
                            }
                        }
                    }
                }
            }
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to reset arena block " + this);
            failure.printStackTrace();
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
        return new SerializableLocation(this.getLocation()).toReadableString() + ":" + this.getOldMaterial()
                + ":" + this.getOldData() + ", blockData=" + this.blockData + ", chestInventory="
                + Arrays.toString(this.chestInventory) + ", isResetSupported=" + this.isResetSupported;
    }
}
