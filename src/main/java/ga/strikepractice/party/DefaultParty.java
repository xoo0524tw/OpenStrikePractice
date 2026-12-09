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

    public DefaultParty(Player var1, StrikePractice var2) {
        this.plugin = var2;
        this.owner = var1.getName();
        this.membersNames.add(var1.getName());
        PartyCreatedEvent var3 = new PartyCreatedEvent(this);
        Bukkit.getPluginManager().callEvent(var3);
        this.saveParty(var1);
        var2.practiceUtils.giveSpawnItems(var1);
        ScoreboardUpdater.addUpdateNextTick(var1.getUniqueId());
    }

    @Override
    public Party getOpponent() {
        return this.opponent;
    }

    @Override
    public void setOpponent(Party var1) {
        this.opponent = var1;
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
    public void setInvited(HashSet<String> var1) {
        this.invitedNames = var1;
    }

    @Override
    public boolean isInFight() {
        return this.fight != null;
    }

    @Override
    public void setFight(Fight var1) {
        this.fight = var1;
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
    public void setMembers(Set<String> var1) {
        this.membersNames = var1;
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
    public void setBroadcastTask(BukkitTask var1) {
        this.broadcastTask = var1;
    }

    @Override
    public void setOwner(String var1) {
        Player var2 = Bukkit.getPlayer(var1);
        this.getMembersNames().add(var2.getName());
        if (this.broadcastTask != null) {
            this.broadcastTask.cancel();
            this.broadcastTask = null;
        }
        this.owner = var1;
    }

    @Override
    public void disbandParty() {
        PartyDisbandEvent var1 = new PartyDisbandEvent(this);
        Bukkit.getPluginManager().callEvent(var1);
        for (String var3 : this.membersNames) {
            Player var4 = PlayerUtil.getPlayer(var3);
            if (var4 != null) {
                if (this.isInFight()) {
                    Fight var5 = AbstractFight.getCurrentFight(var4);
                    if (var5 != null && !StrikePractice.disabling) {
                        if (var5 instanceof PartyVsParty) {
                            ((PartyVsParty) var5).forceEnd(this);
                        } else {
                            var5.forceEnd(
                                    ChatColor.RED
                                            + "The fight was forced to end because the party has been disbanded!");
                        }
                    }
                }
                var4.removeMetadata("StrikePracticeParty", this.plugin);
                if (!AbstractFight.isInFight(var4)) {
                    this.plugin.practiceUtils.giveSpawnItems(var4);
                }
                ScoreboardUpdater.addUpdateNextTick(var4.getUniqueId());
            }
            if (this.plugin.getPlayerHider() != null) {
                this.plugin.getPlayerHider().updateVisibility(var4);
            }
        }
        this.membersNames.clear();
        if (this.broadcastTask != null) {
            this.broadcastTask.cancel();
        }
    }

    @Override
    public void saveParty(Metadatable var1) {
        var1.setMetadata("StrikePracticeParty", new FixedMetadataValue(this.plugin, this));
    }

    @Override
    public List<Player> getPlayers() {
        ArrayList var1 = new ArrayList(this.membersNames.size());
        for (String var3 : this.membersNames) {
            Player var4 = Bukkit.getPlayer(var3);
            if (var4 != null) {
                var1.add(var4);
            }
        }
        return var1;
    }

    @Override
    public void partyMessage(String var1) {
        for (String var4 : this.getMembersNames()) {
            Player var5 = Bukkit.getPlayer(var4);
            if (var5 != null) {
                var5.sendMessage(var1);
            }
        }
    }
}
