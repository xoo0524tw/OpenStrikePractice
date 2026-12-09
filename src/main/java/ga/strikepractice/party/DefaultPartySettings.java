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
        this.setMaxPlayerLimit(
                StrikePractice.getInstance().getConfiguration().getInt("max-party-members"));
    }

    @Override
    public boolean isPublicParty() {
        return this.publicParty;
    }

    @Override
    public void setPublicParty(boolean var1) {
        this.publicParty = var1;
    }

    @Override
    public int getMaxPlayerLimit() {
        return this.maxPlayerLimit;
    }

    @Override
    public void setMaxPlayerLimit(int var1) {
        this.maxPlayerLimit = var1;
    }

    @Override
    public boolean isOpenParty() {
        return this.openParty;
    }

    @Override
    public void setOpenParty(boolean var1) {
        this.openParty = var1;
    }

    @Override
    public void updateMenu() {
        StrikePractice var1 = StrikePractice.getInstance();
        this.inv.setItem(
                11,
                ItemStackUtil.createItem(
                        Material.SKULL_ITEM,
                        CommonUtil.translateColors(
                                var1.getConfiguration()
                                        .getString("party.settings.player-limit")
                                        .replace("<value>", this.getMaxPlayerLimit() + "")),
                        (byte) 3));
        if (!this.publicParty) {
            String var2 =
                    this.isOpenParty()
                            ? var1.getConfiguration().getString("party.settings.open-party.enabled")
                            : var1.getConfiguration()
                                    .getString("party.settings.open-party.disabled");
            this.inv.setItem(
                    13,
                    ItemStackUtil.createItem(
                            this.isOpenParty() ? Material.ENDER_CHEST : Material.CHEST,
                            CommonUtil.translateColors(var2)));
        } else {
            this.inv.setItem(13, new ItemStack(Material.AIR));
        }
        String var3 =
                this.isPublicParty()
                        ? var1.getConfiguration().getString("party.settings.public-party.enabled")
                        : var1.getConfiguration().getString("party.settings.public-party.disabled");
        this.inv.setItem(
                15,
                ItemStackUtil.createItem(
                        this.isPublicParty() ? Material.ENCHANTED_BOOK : Material.BOOK,
                        CommonUtil.translateColors(var3)));
    }

    @Override
    public Inventory getSettingsMenu() {
        if (this.inv == null) {
            this.inv =
                    Bukkit.createInventory(
                            null,
                            27,
                            CommonUtil.translateColors(
                                    StrikePractice.getInstance()
                                            .getConfiguration()
                                            .getString("party-settings-title")));
            this.updateMenu();
        }
        return this.inv;
    }
}
