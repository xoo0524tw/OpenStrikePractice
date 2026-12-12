package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.duel.Duel;

import org.bukkit.entity.Player;

@APIClass
public class DuelEndEvent extends FightEndEvent {
    private final Player winner;
    private final Player loser;

    public DuelEndEvent(Duel duel, Player winner, Player loser) {
        super(duel);
        this.winner = winner;
        this.loser = loser;
    }

    public Player getLoser() {
        return this.loser;
    }

    public Player getWinner() {
        return this.winner;
    }

    public Duel getFight() {
        return (Duel) super.getFight();
    }
}
