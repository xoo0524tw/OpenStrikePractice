package ga.strikepractice.fights.duel;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

class DuelArenaHolder implements InventoryHolder {
    private final Duel duel;
    private final UUID playerUuid;

    public DuelArenaHolder(Player player, Duel duel) {
        this.duel = duel;
        this.playerUuid = player.getUniqueId();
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
