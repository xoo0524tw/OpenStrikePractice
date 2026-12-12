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

    void setOpponent(Party party);

    @Deprecated
    HashSet<String> getInvited();

    Set<String> getInvitedNames();

    default Player getOwnerPlayer() {
        return Bukkit.getPlayer(this.getOwner());
    }

    void setInvited(HashSet<String> invitedPlayers);

    boolean isInFight();

    void setFight(Fight fight);

    Fight getFight();

    String getOwner();

    @Deprecated
    HashSet<String> getMembers();

    Set<String> getMembersNames();

    void setMembers(Set<String> memberNames);

    BattleKit getKit();

    Arena getArena();

    PartySettings getSettings();

    BukkitTask getBroadcastTask();

    void setBroadcastTask(BukkitTask bukkitTask);

    void setOwner(String owner);

    void disbandParty();

    void saveParty(Metadatable metadatable);

    List<Player> getPlayers();

    void partyMessage(String message);

    static Party getParty(Player player) {
        if (player == null) {
            return null;
        }
        StrikePractice plugin = StrikePractice.getInstance();
        if (player.hasMetadata("StrikePracticeParty")) {
            MetadataValue metadataValue = plugin.getMetadata(player, "StrikePracticeParty");
            if (metadataValue != null && metadataValue.value() != null && metadataValue.value() instanceof Party) {
                return (Party) metadataValue.value();
            }
        }
        return null;
    }
}
