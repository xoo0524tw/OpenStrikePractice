package ga.strikepractice.party;

import ga.strikepractice.api.APIClass;

import org.bukkit.inventory.Inventory;

@APIClass
public interface PartySettings {

    boolean isPublicParty();

    void setPublicParty(boolean var1);

    int getMaxPlayerLimit();

    void setMaxPlayerLimit(int var1);

    boolean isOpenParty();

    void setOpenParty(boolean var1);

    void updateMenu();

    Inventory getSettingsMenu();
}
