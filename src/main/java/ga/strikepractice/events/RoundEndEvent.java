package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.duel.BestOfFight;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Collection;

@APIClass
public class RoundEndEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final BestOfFight fight;
    private final boolean endingNow;
    private final Collection<Player> winners;
    private final Collection<Player> losers;

    public RoundEndEvent(BestOfFight fight, boolean endingNow, Collection<Player> winners,
            Collection<Player> losers) {
        this.fight = fight;
        this.endingNow = endingNow;
        this.winners = winners;
        this.losers = losers;
    }

    public boolean isEndingNow() {
        return this.endingNow;
    }

    public BestOfFight getFight() {
        return this.fight;
    }

    public Collection<Player> getLosers() {
        return this.losers;
    }

    public Collection<Player> getWinners() {
        return this.winners;
    }

    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
