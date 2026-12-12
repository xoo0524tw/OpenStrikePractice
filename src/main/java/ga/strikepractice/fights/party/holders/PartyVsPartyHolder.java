package ga.strikepractice.fights.party.holders;

import ga.strikepractice.party.Party;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class PartyVsPartyHolder implements InventoryHolder {
    private final Party party;
    private final Party party2;

    public PartyVsPartyHolder(Party party, Party opposingParty) {
        this.party = party;
        this.party2 = opposingParty;
    }

    public Inventory getInventory() {
        return null;
    }

    public Party getParty() {
        return this.party;
    }

    public Party getParty2() {
        return this.party2;
    }
}
