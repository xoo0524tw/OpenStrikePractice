package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.party.Party;

@APIClass
public class PartyVsPartyStartEvent extends FightStartEvent {
    private final Party challangerParty;
    private final Party enemyParty;

    public PartyVsPartyStartEvent(PartyVsParty partyVsParty, Party challangerParty, Party enemyParty) {
        super(partyVsParty);
        this.challangerParty = challangerParty;
        this.enemyParty = enemyParty;
    }

    public Party getChallangerParty() {
        return this.challangerParty;
    }

    public Party getEnemyParty() {
        return this.enemyParty;
    }

    public PartyVsParty getFight() {
        return (PartyVsParty) super.getFight();
    }
}
