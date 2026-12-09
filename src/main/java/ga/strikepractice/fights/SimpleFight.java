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
    public void handleDeath(Player var1) {
        AbstractFight.setCurrentFight(var1, null);
    }

    @Override
    public void forceEnd(String var1) {
        for (Player var3 : this.getPlayersInFight()) {
            if (var1 != null) {
                var3.sendMessage(var1);
            }
            AbstractFight.setCurrentFight(var3, null);
            StrikePractice.getInstance().clear(var3, true, true);
        }
    }

    @Override
    public List<String> getOpponents(Player var1) {
        return Collections.emptyList();
    }

    @Override
    public List<String> getTeammates(Player var1) {
        return Collections.emptyList();
    }
}
