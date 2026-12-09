package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.Fight;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

@APIClass
public class FightDeathEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final Player killer;
    private final Fight fight;
    private final boolean finalRound;

    public FightDeathEvent(Player var1, Player var2, Fight var3, boolean var4) {
        this.player = var1;
        this.killer = var2;
        this.fight = var3;
        this.finalRound = var4;
    }

    public Player getPlayer() {
        return this.player;
    }

    public Player getKiller() {
        return this.killer;
    }

    public Fight getFight() {
        return this.fight;
    }

    public boolean isFinalRound() {
        return this.finalRound;
    }

    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
