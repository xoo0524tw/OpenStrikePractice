package ga.strikepractice.party;

import ga.strikepractice.api.APIClass;

import org.bukkit.inventory.Inventory;

@APIClass
public interface PartySettings {
    boolean isPublicParty();

    void setPublicParty(boolean publicParty);

    int getMaxPlayerLimit();

    void setMaxPlayerLimit(int maxPlayerLimit);

    boolean isOpenParty();

    void setOpenParty(boolean openParty);

    void updateMenu();

    Inventory getSettingsMenu();
}
