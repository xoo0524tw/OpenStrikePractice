package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.party.Party;

import org.bukkit.entity.Player;

@APIClass
public class PartyFFAEndEvent extends FightEndEvent {
    private final Player winner;
    private final Party party;

    public PartyFFAEndEvent(PartyFFA partyFFA, Party party, Player winner) {
        super(partyFFA);
        this.party = party;
        this.winner = winner;
    }

    public Party getParty() {
        return this.party;
    }

    public Player getWinner() {
        return this.winner;
    }

    public PartyFFA getFight() {
        return (PartyFFA) super.getFight();
    }
}
