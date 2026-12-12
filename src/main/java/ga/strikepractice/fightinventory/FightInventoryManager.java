package ga.strikepractice.fightinventory;

import ga.strikepractice.StrikePractice;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class FightInventoryManager implements CommandExecutor {
    private static final Map<UUID, FightInventory> inventories = new HashMap<>();

    private static final Map<String, UUID> lastInventoryByName = new HashMap<>();

    private final StrikePractice plugin;

    public FightInventoryManager(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public void saveInventory(FightInventory fightInventory) {
        if (fightInventory != null && fightInventory.getUUID() != null) {
            inventories.put(fightInventory.getUUID(), fightInventory);
            if (inventories.size() > 100) {
                Iterator<FightInventory> inventoryIterator = inventories.values().iterator();
                while (inventoryIterator.hasNext()) {
                    FightInventory savedInventory = inventoryIterator.next();
                    if (savedInventory.createdLongTimeAgo()) {
                        lastInventoryByName.remove(fightInventory.getOwner(), fightInventory.getUUID());
                        inventoryIterator.remove();
                    }
                }
            }
        }
        if (fightInventory != null && fightInventory.getOwner() != null) {
            lastInventoryByName.put(fightInventory.getOwner(), fightInventory.getUUID());
        }
    }

    public UUID getInventoryUUIDByName(String playerName) {
        return lastInventoryByName.get(playerName);
    }

    public UUID getInventoryUUID(Player player) {
        return this.getInventoryUUIDByName(player.getName());
    }

    public FightInventory getFightInventory(UUID playerId) {
        return inventories.getOrDefault(playerId, null);
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (args.length >= 1) {
                try {
                    UUID playerId = UUID.fromString(args[0]);
                    FightInventory fightInventory = this.getFightInventory(playerId);
                    if (fightInventory == null) {
                        this.plugin.sendMessage(player, "invalid-inventory");
                        return true;
                    }
                    player.openInventory(fightInventory.build(player));
                    return true;
                } catch (IllegalArgumentException ignored) {
                    UUID inventoryUUIDByName = this.getInventoryUUIDByName(args[0]);
                    if (inventoryUUIDByName == null) {
                        this.plugin.sendMessage(player, "invalid-inventory");
                        return true;
                    }
                    FightInventory fightInventory = this.getFightInventory(inventoryUUIDByName);
                    if (fightInventory == null) {
                        this.plugin.sendMessage(player, "invalid-inventory");
                    } else {
                        player.openInventory(fightInventory.build(player));
                    }
                    return true;
                }
            }
        }
        return true;
    }
}
