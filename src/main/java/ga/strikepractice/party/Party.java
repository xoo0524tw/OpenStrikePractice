package ga.strikepractice.party;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.Fight;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.metadata.Metadatable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@APIClass
public interface Party {

    Party getOpponent();

    void setOpponent(Party var1);

    @Deprecated
    HashSet<String> getInvited();

    Set<String> getInvitedNames();

    default Player getOwnerPlayer() {
        return Bukkit.getPlayer(this.getOwner());
    }

    void setInvited(HashSet<String> var1);

    boolean isInFight();

    void setFight(Fight var1);

    Fight getFight();

    String getOwner();

    @Deprecated
    HashSet<String> getMembers();

    Set<String> getMembersNames();

    void setMembers(Set<String> var1);

    BattleKit getKit();

    Arena getArena();

    PartySettings getSettings();

    BukkitTask getBroadcastTask();

    void setBroadcastTask(BukkitTask var1);

    void setOwner(String var1);

    void disbandParty();

    void saveParty(Metadatable var1);

    List<Player> getPlayers();

    void partyMessage(String var1);

    static Party getParty(Player var0) {
        if (var0 == null) {
            return null;
        }
        StrikePractice var1 = StrikePractice.getInstance();
        if (var0.hasMetadata("StrikePracticeParty")) {
            MetadataValue var2 = var1.getMetadata(var0, "StrikePracticeParty");
            if (var2 != null && var2.value() != null && var2.value() instanceof Party) {
                return (Party) var2.value();
            }
        }
        return null;
    }
}
