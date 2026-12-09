package ga.strikepractice.fights.duel;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

class DuelArenaHolder implements InventoryHolder {

    private final Duel duel;

    private final UUID playerUuid;

    public DuelArenaHolder(Player var1, Duel var2) {
        this.duel = var2;
        this.playerUuid = var1.getUniqueId();
    }

    public Inventory getInventory() {
        return null;
    }

    public Duel getDuel() {
        return this.duel;
    }

    public UUID getPlayerUuid() {
        return this.playerUuid;
    }
}
