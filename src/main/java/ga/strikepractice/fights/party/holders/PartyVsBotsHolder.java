package ga.strikepractice.fights.party.holders;

import ga.strikepractice.party.Party;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class PartyVsBotsHolder implements InventoryHolder {
    private final Party party;

    public PartyVsBotsHolder(Party party) {
        this.party = party;
    }

    public Inventory getInventory() {
        return null;
    }

    public Party getParty() {
        return this.party;
    }
}
