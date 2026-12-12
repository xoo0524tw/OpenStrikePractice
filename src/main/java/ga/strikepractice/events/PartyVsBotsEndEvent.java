package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.party.Party;

@APIClass
public class PartyVsBotsEndEvent extends FightEndEvent {
    private final Party party;
    private final PartyVsBotsEndEvent.Winners winners;

    public PartyVsBotsEndEvent(PartyVsBots partyVsBots, Party party, PartyVsBotsEndEvent.Winners winners) {
        super(partyVsBots);
        this.winners = winners;
        this.party = party;
    }

    public Party getParty() {
        return this.party;
    }

    public PartyVsBotsEndEvent.Winners getWinners() {
        return this.winners;
    }

    public PartyVsBots getFight() {
        return (PartyVsBots) super.getFight();
    }

    public enum Winners {
        tY, tZ, ua
    }
}
