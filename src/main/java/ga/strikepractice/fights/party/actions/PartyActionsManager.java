package ga.strikepractice.fights.party.actions;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.fights.party.holders.PartyFFAHolder;
import ga.strikepractice.fights.party.holders.PartySplitHolder;
import ga.strikepractice.fights.party.holders.PartyVsBotsHolder;
import ga.strikepractice.matchrecorder.replay.ReplayInventoryManager;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;

public class PartyActionsManager {

    private static final PartyActionsManager partyActionsManager = new PartyActionsManager();

    private final HashSet<PartyAction> partyActions = new HashSet<>();

    public void loadIcons(final StrikePractice var1) {
        Material var2 = Material.getMaterial(var1.getConfiguration().getString("party.ffa-item"));
        final ItemStack var3 = new ItemStack(var2 == null ? Material.DIAMOND : var2);
        ItemMeta var4 = var3.getItemMeta();
        var4.setDisplayName(
                CommonUtil.translateColors(
                        var1.getConfiguration().getString("party.ffa-item-name")));
        ArrayList var5 = new ArrayList();
        for (String var7 : var1.getConfiguration().getStringList("party.ffa-item-lore")) {
            var5.add(CommonUtil.translateColors(var7));
        }
        var4.setLore(var5);
        var3.setItemMeta(var4);
        final int var23 = var1.getConfiguration().getInt("party.ffa-item-slot");
        this.partyActions.add(
                new PartyAction("partyffa") {

                    @Override
                    public boolean execute(Party var1x) {
                        Player var2x = Bukkit.getPlayer(var1x.getOwner());
                        if (var2x != null) {
                            if (var1x.getMembersNames().size() == 1) {
                                var1.sendMessage(var2x, "not-enough-players");
                                return false;
                            }
                            var1.practiceUtils.openKitSelector(
                                    var2x, new PartyFFAHolder(var1x), BattleKitType.PARTY_FFA);
                        }
                        return true;
                    }

                    @Override
                    public int getSlot() {
                        return var23;
                    }

                    @Override
                    public ItemStack getIcon() {
                        return var1.getConfiguration().getBoolean("party.party-ffa-enabled")
                                ? var3
                                : new ItemStack(Material.AIR);
                    }
                });
        Material var24 =
                Material.getMaterial(var1.getConfiguration().getString("party.split-item"));
        final ItemStack var8 = new ItemStack(var24 == null ? Material.DIAMOND : var24);
        ItemMeta var9 = var8.getItemMeta();
        var9.setDisplayName(
                CommonUtil.translateColors(
                        var1.getConfiguration().getString("party.split-item-name")));
        ArrayList var10 = new ArrayList();
        for (String var12 : var1.getConfiguration().getStringList("party.split-item-lore")) {
            var10.add(CommonUtil.translateColors(var12));
        }
        var9.setLore(var10);
        var8.setItemMeta(var9);
        final int var25 = var1.getConfiguration().getInt("party.split-item-slot");
        this.partyActions.add(
                new PartyAction("partysplit") {

                    @Override
                    public boolean execute(Party var1x) {
                        Player var2 = Bukkit.getPlayer(var1x.getOwner());
                        if (var2 != null) {
                            if (var1x.getMembersNames().size() == 1) {
                                var1.sendMessage(var2, "not-enough-players");
                                return false;
                            }
                            var1.practiceUtils.openKitSelector(
                                    var2, new PartySplitHolder(var1x), BattleKitType.PARTY_SPLIT);
                        }
                        return true;
                    }

                    @Override
                    public int getSlot() {
                        return var25;
                    }

                    @Override
                    public ItemStack getIcon() {
                        return var1.getConfiguration().getBoolean("party.party-split-enabled")
                                ? var8
                                : new ItemStack(Material.AIR);
                    }
                });
        if (var1.citizens) {
            Material var26 =
                    Material.getMaterial(
                            var1.getConfiguration().getString("party.party-playback-item"));
            final ItemStack var13 = new ItemStack(var26 == null ? Material.DIAMOND : var26);
            ItemMeta var14 = var13.getItemMeta();
            var14.setDisplayName(
                    CommonUtil.translateColors(
                            var1.getConfiguration().getString("party.party-playback-item-name")));
            ArrayList var15 = new ArrayList();
            for (String var17 :
                    var1.getConfiguration().getStringList("party.party-playback-item-lore")) {
                var15.add(CommonUtil.translateColors(var17));
            }
            var14.setLore(var15);
            var13.setItemMeta(var14);
            final int var27 = var1.getConfiguration().getInt("party.party-playback-item-slot");
            this.partyActions.add(
                    new PartyAction("partyplayback") {

                        @Override
                        public boolean execute(Party var1x) {
                            Player var2 = Bukkit.getPlayer(var1x.getOwner());
                            if (var2 != null) {
                                if (!PermissionsManager.hasPermission(
                                        var2, Permission.PARTY_PLAYBACK)) {
                                    var1.sendMessage(var2, "no-permission");
                                    return true;
                                }
                                ReplayInventoryManager.openInventory(var2, 0);
                            }
                            return true;
                        }

                        @Override
                        public int getSlot() {
                            return var27;
                        }

                        @Override
                        public ItemStack getIcon() {
                            return var1.getConfiguration()
                                            .getBoolean("party.party-playback-enabled")
                                    ? var13
                                    : new ItemStack(Material.AIR);
                        }
                    });
            Material var28 =
                    Material.getMaterial(
                            var1.getConfiguration().getString("party.party-vs-bots-item"));
            final ItemStack var18 = new ItemStack(var28 == null ? Material.SKULL_ITEM : var28);
            ItemMeta var19 = var18.getItemMeta();
            var19.setDisplayName(
                    CommonUtil.translateColors(
                            var1.getConfiguration().getString("party.party-vs-bots-item-name")));
            ArrayList var20 = new ArrayList();
            for (String var22 :
                    var1.getConfiguration().getStringList("party.party-vs-bots-item-lore")) {
                var20.add(CommonUtil.translateColors(var22));
            }
            var19.setLore(var20);
            var18.setItemMeta(var19);
            final int var29 = var1.getConfiguration().getInt("party.party-vs-bots-item-slot");
            this.partyActions.add(
                    new PartyAction("partybots") {

                        @Override
                        public boolean execute(Party var1x) {
                            Player var2 = Bukkit.getPlayer(var1x.getOwner());
                            if (var2 != null) {
                                if (!PermissionsManager.hasPermission(
                                        var2, Permission.PARTY_BOTS)) {
                                    var1.sendMessage(var2, "no-permission");
                                    return true;
                                }
                                var1.practiceUtils.openKitSelector(
                                        var2,
                                        new PartyVsBotsHolder(var1x),
                                        BattleKitType.BOT_FIGHT);
                            } else {
                                Bukkit.getLogger()
                                        .warning(
                                                var1x.getOwner()
                                                        + " couldn't be found OwO send this message to Toppe");
                            }
                            return true;
                        }

                        @Override
                        public int getSlot() {
                            return var29;
                        }

                        @Override
                        public ItemStack getIcon() {
                            return var1.getConfiguration().getBoolean("party.party-vs-bots-enabled")
                                    ? var18
                                    : new ItemStack(Material.AIR);
                        }
                    });
        }
    }

    public PartyAction byName(String var1) {
        for (PartyAction var3 : this.partyActions) {
            if (var3.getName().equalsIgnoreCase(var1)) {
                return var3;
            }
        }
        return null;
    }

    public PartyAction byIcon(ItemStack var1) {
        if (!ItemStackUtil.isValid(var1)) {
            return null;
        }
        for (PartyAction var3 : this.partyActions) {
            if (var3.getIcon().equals(var1)) {
                return var3;
            }
        }
        return null;
    }

    public Collection<PartyAction> getPartyActions() {
        return this.partyActions;
    }

    public static PartyActionsManager getPartyActionsManager() {
        return partyActionsManager;
    }
}
