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

    public FightInventoryManager(StrikePractice var1) {
        this.plugin = var1;
    }

    public void saveInventory(FightInventory var1) {
        if (var1 != null && var1.getUUID() != null) {
            inventories.put(var1.getUUID(), var1);
            if (inventories.size() > 100) {
                Iterator var2 = inventories.values().iterator();
                while (var2.hasNext()) {
                    FightInventory var3 = (FightInventory) var2.next();
                    if (var3.createdLongTimeAgo()) {
                        lastInventoryByName.remove(var1.getOwner(), var1.getUUID());
                        var2.remove();
                    }
                }
            }
        }
        if (var1 != null && var1.getOwner() != null) {
            lastInventoryByName.put(var1.getOwner(), var1.getUUID());
        }
    }

    public UUID getInventoryUUIDByName(String var1) {
        return lastInventoryByName.get(var1);
    }

    public UUID getInventoryUUID(Player var1) {
        return this.getInventoryUUIDByName(var1.getName());
    }

    public FightInventory getFightInventory(UUID var1) {
        return inventories.getOrDefault(var1, null);
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4.length >= 1) {
                try {
                    UUID var6 = UUID.fromString(var4[0]);
                    FightInventory var10 = this.getFightInventory(var6);
                    if (var10 == null) {
                        this.plugin.sendMessage(var5, "invalid-inventory");
                        return true;
                    }
                    var5.openInventory(var10.build(var5));
                    return true;
                } catch (IllegalArgumentException var9) {
                    UUID var7 = this.getInventoryUUIDByName(var4[0]);
                    if (var7 == null) {
                        this.plugin.sendMessage(var5, "invalid-inventory");
                        return true;
                    }
                    FightInventory var8 = this.getFightInventory(var7);
                    if (var8 == null) {
                        this.plugin.sendMessage(var5, "invalid-inventory");
                    } else {
                        var5.openInventory(var8.build(var5));
                    }
                    return true;
                }
            }
        }
        return true;
    }
}
