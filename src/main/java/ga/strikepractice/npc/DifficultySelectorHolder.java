package ga.strikepractice.npc;

import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.fights.BotFight;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

class DifficultySelectorHolder implements InventoryHolder {

    private final BotFight botFight;

    private final UUID playerUuid;

    public DifficultySelectorHolder(BotFight var1, Player var2) {
        this.botFight = var1;
        this.playerUuid = var2.getUniqueId();
    }

    public void startWithDifficulty(CitizensNPC.Difficulty var1) {
        this.botFight.setDifficulty(var1.name());
        if (this.botFight instanceof BotDuel) {
            if (this.botFight.canStart()) {
                this.botFight.start();
            } else {
                Player var2 = Bukkit.getPlayer(this.playerUuid);
                if (var2 != null) {
                    DefaultArena.sendNoArenasMessage(var2);
                }
            }
        } else if (this.botFight instanceof PartyVsBots) {
            if (this.botFight.canStart()) {
                this.botFight.start();
            } else {
                Player var3 = Bukkit.getPlayer(this.playerUuid);
                if (var3 != null) {
                    DefaultArena.sendNoArenasMessage(var3);
                }
            }
        }
    }

    public Inventory getInventory() {
        return null;
    }
}
