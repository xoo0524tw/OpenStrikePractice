package ga.strikepractice.fights.party.actions;

import ga.strikepractice.party.Party;

import org.bukkit.inventory.ItemStack;

public abstract class PartyAction {

    private final String name;

    public PartyAction(String var1) {
        this.name = var1;
    }

    public String getName() {
        return this.name;
    }

    public abstract boolean execute(Party var1);

    public abstract ItemStack getIcon();

    public abstract int getSlot();
}
