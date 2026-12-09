package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;

import org.bukkit.entity.Player;

import java.util.List;

@APIClass
public class RoundStartEvent extends FightStartEvent {
    public RoundStartEvent(BestOfFight var1) {
        super(var1);
    }

    @Deprecated
    public Player getPlayer1() {
        return this.getFight().getPlayersInFight().get(0);
    }

    @Deprecated
    public Player getPlayer2() {
        List var1 = this.getFight().getPlayersInFight();
        return var1.size() > 1 ? (Player) var1.get(1) : null;
    }

    public List<Player> getPlayers() {
        return this.getFight().getPlayersInFight();
    }

    @Deprecated
    public BattleKit getKit() {
        return this.getFight().getKit();
    }

    @Deprecated
    public void setKit(BattleKit var1) {}

    public BestOf getBestOf() {
        return this.getFight().getBestOf();
    }

    public BestOfFight getFight() {
        return (BestOfFight) super.getFight();
    }
}
