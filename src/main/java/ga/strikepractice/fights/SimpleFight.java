package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;

import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

@APIClass
public class SimpleFight extends AbstractFight {
    @Override
    public void start() {}

    @Override
    public boolean allowSpectating() {
        return false;
    }

    @Override
    public boolean hasEnded() {
        return this.ended != 0L;
    }

    @Override
    public boolean canStart() {
        return true;
    }

    @Override
    public void handleDeath(Player player) {
        AbstractFight.setCurrentFight(player, null);
    }

    @Override
    public void forceEnd(String reason) {
        for (Player player : this.getPlayersInFight()) {
            if (reason != null) {
                player.sendMessage(reason);
            }
            AbstractFight.setCurrentFight(player, null);
            StrikePractice.getInstance().clear(player, true, true);
        }
    }

    @Override
    public List<String> getOpponents(Player player) {
        return Collections.emptyList();
    }

    @Override
    public List<String> getTeammates(Player player) {
        return Collections.emptyList();
    }
}
