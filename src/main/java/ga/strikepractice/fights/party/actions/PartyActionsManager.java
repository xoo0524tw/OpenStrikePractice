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

    public void loadIcons(final StrikePractice plugin) {
        Material ffaMaterial = Material.getMaterial(plugin.getConfiguration().getString("party.ffa-item"));
        final ItemStack ffaIcon = new ItemStack(ffaMaterial == null ? Material.DIAMOND : ffaMaterial);
        ItemMeta ffaMeta = ffaIcon.getItemMeta();
        ffaMeta.setDisplayName(CommonUtil.translateColors(
                plugin.getConfiguration().getString("party.ffa-item-name")));
        ArrayList<String> ffaLore = new ArrayList<>();
        for (String loreLine : plugin.getConfiguration().getStringList("party.ffa-item-lore")) {
            ffaLore.add(CommonUtil.translateColors(loreLine));
        }
        ffaMeta.setLore(ffaLore);
        ffaIcon.setItemMeta(ffaMeta);
        final int partyFfaItemSlot = plugin.getConfiguration().getInt("party.ffa-item-slot");
        this.partyActions.add(new PartyAction("partyffa") {
                    @Override
            public boolean execute(Party party) {
                Player player = Bukkit.getPlayer(party.getOwner());
                if (player != null) {
                    if (party.getMembersNames().size() == 1) {
                        plugin.sendMessage(player, "not-enough-players");
                        return false;
                    }
                    plugin.practiceUtils.openKitSelector(
                            player, new PartyFFAHolder(party), BattleKitType.PARTY_FFA);
                }
                return true;
            }

                    @Override
            public int getSlot() {
                return partyFfaItemSlot;
            }

                    @Override
            public ItemStack getIcon() {
                return plugin.getConfiguration().getBoolean("party.party-ffa-enabled")
                        ? ffaIcon : new ItemStack(Material.AIR);
            }
        });
        Material splitMaterial = Material.getMaterial(plugin.getConfiguration().getString("party.split-item"));
        final ItemStack splitIcon = new ItemStack(splitMaterial == null ? Material.DIAMOND : splitMaterial);
        ItemMeta splitMeta = splitIcon.getItemMeta();
        splitMeta.setDisplayName(CommonUtil.translateColors(
                plugin.getConfiguration().getString("party.split-item-name")));
        ArrayList<String> splitLore = new ArrayList<>();
        for (String loreLine : plugin.getConfiguration().getStringList("party.split-item-lore")) {
            splitLore.add(CommonUtil.translateColors(loreLine));
        }
        splitMeta.setLore(splitLore);
        splitIcon.setItemMeta(splitMeta);
        final int partySplitItemSlot = plugin.getConfiguration().getInt("party.split-item-slot");
        this.partyActions.add(new PartyAction("partysplit") {
                    @Override
            public boolean execute(Party party) {
                Player player = Bukkit.getPlayer(party.getOwner());
                if (player != null) {
                    if (party.getMembersNames().size() == 1) {
                        plugin.sendMessage(player, "not-enough-players");
                        return false;
                    }
                    plugin.practiceUtils.openKitSelector(
                            player, new PartySplitHolder(party), BattleKitType.PARTY_SPLIT);
                }
                return true;
            }

                    @Override
            public int getSlot() {
                return partySplitItemSlot;
            }

                    @Override
            public ItemStack getIcon() {
                return plugin.getConfiguration().getBoolean("party.party-split-enabled")
                        ? splitIcon : new ItemStack(Material.AIR);
            }
        });
        if (!plugin.citizens) {
            return;
        }

        Material playbackMaterial =
                Material.getMaterial(plugin.getConfiguration().getString("party.party-playback-item"));
        final ItemStack playbackIcon =
                new ItemStack(playbackMaterial == null ? Material.DIAMOND : playbackMaterial);
        ItemMeta playbackMeta = playbackIcon.getItemMeta();
        playbackMeta.setDisplayName(CommonUtil.translateColors(
                plugin.getConfiguration().getString("party.party-playback-item-name")));
        ArrayList<String> playbackLore = new ArrayList<>();
        for (String loreLine : plugin.getConfiguration().getStringList("party.party-playback-item-lore")) {
            playbackLore.add(CommonUtil.translateColors(loreLine));
        }
        playbackMeta.setLore(playbackLore);
        playbackIcon.setItemMeta(playbackMeta);
        final int partyPartyPlaybackItemSlot = plugin.getConfiguration().getInt("party.party-playback-item-slot");
        this.partyActions.add(new PartyAction("partyplayback") {
                    @Override
            public boolean execute(Party party) {
                Player player = Bukkit.getPlayer(party.getOwner());
                if (player != null) {
                    if (!PermissionsManager.hasPermission(player, Permission.PARTY_PLAYBACK)) {
                        plugin.sendMessage(player, "no-permission");
                        return true;
                    }
                    ReplayInventoryManager.openInventory(player, 0);
                }
                return true;
            }

                    @Override
            public int getSlot() {
                return partyPartyPlaybackItemSlot;
            }

                    @Override
            public ItemStack getIcon() {
                return plugin.getConfiguration().getBoolean("party.party-playback-enabled")
                        ? playbackIcon : new ItemStack(Material.AIR);
            }
        });
        Material botsMaterial =
                Material.getMaterial(plugin.getConfiguration().getString("party.party-vs-bots-item"));
        final ItemStack botsIcon = new ItemStack(botsMaterial == null ? Material.SKULL_ITEM : botsMaterial);
        ItemMeta botsMeta = botsIcon.getItemMeta();
        botsMeta.setDisplayName(CommonUtil.translateColors(
                plugin.getConfiguration().getString("party.party-vs-bots-item-name")));
        ArrayList<String> botsLore = new ArrayList<>();
        for (String loreLine : plugin.getConfiguration().getStringList("party.party-vs-bots-item-lore")) {
            botsLore.add(CommonUtil.translateColors(loreLine));
        }
        botsMeta.setLore(botsLore);
        botsIcon.setItemMeta(botsMeta);
        final int partyPartyVsBotsItemSlot = plugin.getConfiguration().getInt("party.party-vs-bots-item-slot");
        this.partyActions.add(new PartyAction("partybots") {
                    @Override
            public boolean execute(Party party) {
                Player player = Bukkit.getPlayer(party.getOwner());
                if (player != null) {
                    if (!PermissionsManager.hasPermission(player, Permission.PARTY_BOTS)) {
                        plugin.sendMessage(player, "no-permission");
                        return true;
                    }
                    plugin.practiceUtils.openKitSelector(
                            player, new PartyVsBotsHolder(party), BattleKitType.BOT_FIGHT);
                } else {
                    Bukkit.getLogger().warning(party.getOwner()
                            + " couldn't be found OwO send this message to Toppe");
                }
                return true;
            }

                    @Override
            public int getSlot() {
                return partyPartyVsBotsItemSlot;
            }

                    @Override
            public ItemStack getIcon() {
                return plugin.getConfiguration().getBoolean("party.party-vs-bots-enabled")
                        ? botsIcon : new ItemStack(Material.AIR);
            }
        });
    }

    public PartyAction byName(String name) {
        for (PartyAction partyAction : this.partyActions) {
            if (partyAction.getName().equalsIgnoreCase(name)) {
                return partyAction;
            }
        }
        return null;
    }

    public PartyAction byIcon(ItemStack item) {
        if (!ItemStackUtil.isValid(item)) {
            return null;
        }
        for (PartyAction partyAction : this.partyActions) {
            if (partyAction.getIcon().equals(item)) {
                return partyAction;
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
