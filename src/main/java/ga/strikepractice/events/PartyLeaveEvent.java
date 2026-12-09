package ga.strikepractice.events;

import ga.strikepractice.party.Party;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class PartyLeaveEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final Party party;

    public PartyLeaveEvent(Player var1, Party var2) {
        this.player = var1;
        this.party = var2;
    }

    public Player getPlayer() {
        return this.player;
    }

    public Party getParty() {
        return this.party;
    }

    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
