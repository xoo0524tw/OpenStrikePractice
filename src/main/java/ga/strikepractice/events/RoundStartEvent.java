package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;

import org.bukkit.entity.Player;

import java.util.List;

@APIClass
public class RoundStartEvent extends FightStartEvent {
    public RoundStartEvent(BestOfFight bestOfFight) {
        super(bestOfFight);
    }

    @Deprecated
    public Player getPlayer1() {
        return this.getFight().getPlayersInFight().get(0);
    }

    @Deprecated
    public Player getPlayer2() {
        List participants = this.getFight().getPlayersInFight();
        return participants.size() > 1 ? (Player) participants.get(1) : null;
    }

    public List<Player> getPlayers() {
        return this.getFight().getPlayersInFight();
    }

    @Deprecated
    public BattleKit getKit() {
        return this.getFight().getKit();
    }

    @Deprecated
    public void setKit(BattleKit kit) {}

    public BestOf getBestOf() {
        return this.getFight().getBestOf();
    }

    public BestOfFight getFight() {
        return (BestOfFight) super.getFight();
    }
}
