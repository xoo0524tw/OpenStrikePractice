package ga.strikepractice.fights.botduel;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class BotDuelHolder implements InventoryHolder {
    private final int rounds;

    public BotDuelHolder(int var1) {
        this.rounds = var1;
    }

    public final int getRounds() {
        return this.rounds;
    }

    public Inventory getInventory() {
        return null;
    }
}
