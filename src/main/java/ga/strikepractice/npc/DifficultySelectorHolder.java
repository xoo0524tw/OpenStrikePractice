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

    public DifficultySelectorHolder(BotFight botFight, Player player) {
        this.botFight = botFight;
        this.playerUuid = player.getUniqueId();
    }

    public void startWithDifficulty(CitizensNPC.Difficulty difficulty) {
        this.botFight.setDifficulty(difficulty.name());
        if (this.botFight instanceof BotDuel) {
            if (this.botFight.canStart()) {
                this.botFight.start();
            } else {
                Player player = Bukkit.getPlayer(this.playerUuid);
                if (player != null) {
                    DefaultArena.sendNoArenasMessage(player);
                }
            }
        } else if (this.botFight instanceof PartyVsBots) {
            if (this.botFight.canStart()) {
                this.botFight.start();
            } else {
                Player player = Bukkit.getPlayer(this.playerUuid);
                if (player != null) {
                    DefaultArena.sendNoArenasMessage(player);
                }
            }
        }
    }

    public Inventory getInventory() {
        return null;
    }
}
