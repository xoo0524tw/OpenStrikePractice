package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.party.Party;

import java.util.HashSet;

@APIClass
public class PartySplitEndEvent extends FightEndEvent {
    private final Party party;
    private final HashSet<String> losers;
    private final HashSet<String> winners;

    public PartySplitEndEvent(PartySplit partySplit, Party party, HashSet<String> winners, HashSet<String> losers) {
        super(partySplit);
        this.party = party;
        this.losers = losers;
        this.winners = winners;
    }

    public Party getParty() {
        return this.party;
    }

    public HashSet<String> getWinners() {
        return this.winners;
    }

    public HashSet<String> getLosers() {
        return this.losers;
    }

    public PartySplit getFight() {
        return (PartySplit) super.getFight();
    }
}
