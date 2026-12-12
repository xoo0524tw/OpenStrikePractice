package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.party.Party;

@APIClass
public class PartyVsPartyEndEvent extends FightEndEvent {
    private final Party winner;
    private final Party loser;

    public PartyVsPartyEndEvent(PartyVsParty partyVsParty, Party winner, Party loser) {
        super(partyVsParty);
        this.winner = winner;
        this.loser = loser;
    }

    public Party getLoser() {
        return this.loser;
    }

    public Party getWinner() {
        return this.winner;
    }

    public PartyVsParty getFight() {
        return (PartyVsParty) super.getFight();
    }
}
