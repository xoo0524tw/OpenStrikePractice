package ga.strikepractice.events;

import ga.strikepractice.party.Party;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class PartyJoinEvent extends Event implements Cancellable {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final Party party;
    private final boolean forced;
    private boolean cancelled;

    public PartyJoinEvent(Player player, Party party, boolean forced) {
        this.player = player;
        this.party = party;
        this.forced = forced;
    }

    public Player getPlayer() {
        return this.player;
    }

    public Party getParty() {
        return this.party;
    }

    public boolean isForced() {
        return this.forced;
    }

    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
