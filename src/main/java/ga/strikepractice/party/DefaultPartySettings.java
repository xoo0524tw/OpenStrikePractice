package ga.strikepractice.party;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class DefaultPartySettings implements PartySettings {
    private boolean publicParty;
    private boolean openParty;
    private int maxPlayerLimit;
    private Inventory inv;

    public DefaultPartySettings() {
        this.setMaxPlayerLimit(StrikePractice.getInstance().getConfiguration().getInt("max-party-members"));
    }

    @Override
    public boolean isPublicParty() {
        return this.publicParty;
    }

    @Override
    public void setPublicParty(boolean publicParty) {
        this.publicParty = publicParty;
    }

    @Override
    public int getMaxPlayerLimit() {
        return this.maxPlayerLimit;
    }

    @Override
    public void setMaxPlayerLimit(int maxPlayerLimit) {
        this.maxPlayerLimit = maxPlayerLimit;
    }

    @Override
    public boolean isOpenParty() {
        return this.openParty;
    }

    @Override
    public void setOpenParty(boolean openParty) {
        this.openParty = openParty;
    }

    @Override
    public void updateMenu() {
        StrikePractice plugin = StrikePractice.getInstance();
        this.inv.setItem(11, ItemStackUtil.createItem(Material.SKULL_ITEM,
                CommonUtil.translateColors(plugin.getConfiguration().getString("party.settings.player-limit")
                .replace("<value>", this.getMaxPlayerLimit() + "")), (byte) 3));
        if (!this.publicParty) {
            String partySettingsOpenPartyEnabled = this.isOpenParty() ? plugin.getConfiguration()
                    .getString("party.settings.open-party.enabled") : plugin.getConfiguration()
                    .getString("party.settings.open-party.disabled");
            this.inv.setItem(13,
                    ItemStackUtil.createItem(this.isOpenParty() ? Material.ENDER_CHEST : Material.CHEST,
                    CommonUtil.translateColors(partySettingsOpenPartyEnabled)));
        } else {
            this.inv.setItem(13, new ItemStack(Material.AIR));
        }
        String partySettingsPublicPartyEnabled =
                this.isPublicParty() ? plugin.getConfiguration().getString("party.settings.public-party.enabled")
                : plugin.getConfiguration().getString("party.settings.public-party.disabled");
        this.inv.setItem(15,
                ItemStackUtil.createItem(this.isPublicParty() ? Material.ENCHANTED_BOOK : Material.BOOK,
                CommonUtil.translateColors(partySettingsPublicPartyEnabled)));
    }

    @Override
    public Inventory getSettingsMenu() {
        if (this.inv == null) {
            this.inv = Bukkit.createInventory(null, 27, CommonUtil.translateColors(StrikePractice.getInstance()
                    .getConfiguration().getString("party-settings-title")));
            this.updateMenu();
        }
        return this.inv;
    }
}
