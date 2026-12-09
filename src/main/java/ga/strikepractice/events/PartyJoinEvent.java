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

    public PartyJoinEvent(Player var1, Party var2, boolean var3) {
        this.player = var1;
        this.party = var2;
        this.forced = var3;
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

    public void setCancelled(boolean var1) {
        this.cancelled = var1;
    }
}
