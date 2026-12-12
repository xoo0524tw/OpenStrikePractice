package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.party.Party;

@APIClass
public class PartyFFAStartEvent extends FightStartEvent {
    private final Party party;

    public PartyFFAStartEvent(PartyFFA partyFFA, Party party) {
        super(partyFFA);
        this.party = party;
    }

    public Party getParty() {
        return this.party;
    }

    public PartyFFA getFight() {
        return (PartyFFA) super.getFight();
    }
}
