package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.party.Party;

@APIClass
public class PartySplitStartEvent extends FightStartEvent {
    private final Party party;

    public PartySplitStartEvent(PartySplit partySplit, Party party) {
        super(partySplit);
        this.party = party;
    }

    public Party getParty() {
        return this.party;
    }

    public PartySplit getFight() {
        return (PartySplit) super.getFight();
    }
}
