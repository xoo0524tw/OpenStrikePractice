package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.Fight;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

@APIClass
public class FightStartEvent extends Event implements Cancellable {
    private static final HandlerList handlers = new HandlerList();
    private final Fight fight;
    private boolean cancelled;

    public FightStartEvent(Fight fight) {
        this.fight = fight;
    }

    public Fight getFight() {
        return this.fight;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
