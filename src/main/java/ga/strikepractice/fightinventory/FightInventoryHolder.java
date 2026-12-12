package ga.strikepractice.fightinventory;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

class FightInventoryHolder implements InventoryHolder {
    private final FightInventory fightInventory;

    public FightInventoryHolder(FightInventory fightInventory) {
        this.fightInventory = fightInventory;
    }

    public FightInventory getFightInventory() {
        return this.fightInventory;
    }

    public Inventory getInventory() {
        return null;
    }
}
