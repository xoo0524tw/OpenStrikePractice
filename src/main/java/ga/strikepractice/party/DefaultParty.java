package ga.strikepractice.party;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.events.PartyCreatedEvent;
import ga.strikepractice.events.PartyDisbandEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.scoreboard.ScoreboardUpdater;
import ga.strikepractice.utils.PlayerUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.Metadatable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DefaultParty implements Party {
    private String owner;
    private Party opponent;
    private final StrikePractice plugin;

    private Set<String> invitedNames = new HashSet<>(2);

    private Set<String> membersNames = new HashSet<>(4);

    private Fight fight;

    private final PartySettings settings = new DefaultPartySettings();

    private BukkitTask broadcastTask;

    public static void onEnable() {}

    public DefaultParty(Player player, StrikePractice plugin) {
        this.plugin = plugin;
        this.owner = player.getName();
        this.membersNames.add(player.getName());
        PartyCreatedEvent event = new PartyCreatedEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        this.saveParty(player);
        plugin.practiceUtils.giveSpawnItems(player);
        ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
    }

    @Override
    public Party getOpponent() {
        return this.opponent;
    }

    @Override
    public void setOpponent(Party opponent) {
        this.opponent = opponent;
    }

    @Override
    public HashSet<String> getInvited() {
        return (HashSet<String>) this.invitedNames;
    }

    @Override
    public Set<String> getInvitedNames() {
        return this.invitedNames;
    }

    @Override
    public void setInvited(HashSet<String> invitedPlayers) {
        this.invitedNames = invitedPlayers;
    }

    @Override
    public boolean isInFight() {
        return this.fight != null;
    }

    @Override
    public void setFight(Fight fight) {
        this.fight = fight;
    }

    @Override
    public Fight getFight() {
        return this.fight;
    }

    @Override
    public String getOwner() {
        return this.owner;
    }

    @Deprecated
    @Override
    public HashSet<String> getMembers() {
        return (HashSet<String>) this.membersNames;
    }

    @Override
    public Set<String> getMembersNames() {
        return this.membersNames;
    }

    @Override
    public void setMembers(Set<String> memberNames) {
        this.membersNames = memberNames;
    }

    @Override
    public BattleKit getKit() {
        return this.fight != null ? this.fight.getKit() : null;
    }

    @Override
    public Arena getArena() {
        return this.fight != null ? this.fight.getArena() : null;
    }

    @Override
    public PartySettings getSettings() {
        return this.settings;
    }

    @Override
    public BukkitTask getBroadcastTask() {
        return this.broadcastTask;
    }

    @Override
    public void setBroadcastTask(BukkitTask broadcastTask) {
        this.broadcastTask = broadcastTask;
    }

    @Override
    public void setOwner(String owner) {
        Player player = Bukkit.getPlayer(owner);
        this.getMembersNames().add(player.getName());
        if (this.broadcastTask != null) {
            this.broadcastTask.cancel();
            this.broadcastTask = null;
        }
        this.owner = owner;
    }

    @Override
    public void disbandParty() {
        PartyDisbandEvent event = new PartyDisbandEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        for (String playerName : this.membersNames) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                if (this.isInFight()) {
                    Fight fight = AbstractFight.getCurrentFight(player);
                    if (fight != null && !StrikePractice.disabling) {
                        if (fight instanceof PartyVsParty) {
                            ((PartyVsParty) fight).forceEnd(this);
                        } else {
                            fight.forceEnd(ChatColor.RED
                                    + "The fight was forced to end because the party has been disbanded!");
                        }
                    }
                }
                player.removeMetadata("StrikePracticeParty", this.plugin);
                if (!AbstractFight.isInFight(player)) {
                    this.plugin.practiceUtils.giveSpawnItems(player);
                }
                ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
            }
            if (this.plugin.getPlayerHider() != null) {
                this.plugin.getPlayerHider().updateVisibility(player);
            }
        }
        this.membersNames.clear();
        if (this.broadcastTask != null) {
            this.broadcastTask.cancel();
        }
    }

    @Override
    public void saveParty(Metadatable metadatable) {
        metadatable.setMetadata("StrikePracticeParty", new FixedMetadataValue(this.plugin, this));
    }

    @Override
    public List<Player> getPlayers() {
        ArrayList<Player> players = new ArrayList<>(this.membersNames.size());
        for (String playerName : this.membersNames) {
            Player player = Bukkit.getPlayer(playerName);
            if (player != null) {
                players.add(player);
            }
        }
        return players;
    }

    @Override
    public void partyMessage(String message) {
        for (String playerName : this.getMembersNames()) {
            Player player = Bukkit.getPlayer(playerName);
            if (player != null) {
                player.sendMessage(message);
            }
        }
    }
}
