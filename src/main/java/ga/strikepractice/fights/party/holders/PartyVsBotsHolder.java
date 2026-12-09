package ga.strikepractice.fights.party.holders;

import ga.strikepractice.party.Party;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class PartyVsBotsHolder implements InventoryHolder {
    private final Party party;

    public PartyVsBotsHolder(Party var1) {
        this.party = var1;
    }

    public Inventory getInventory() {
        return null;
    }

    public Party getParty() {
        return this.party;
    }
}
