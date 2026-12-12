package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

@APIClass
public class KitSelectEvent extends Event implements Cancellable {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private BattleKit kit;
    private BattleKit editedKit;
    private boolean cancelled;

    public KitSelectEvent(Player player, BattleKit kit) {
        this(player, kit, kit);
    }

    public KitSelectEvent(Player player, BattleKit kit, BattleKit editedKit) {
        this.player = player;
        this.kit = kit;
        this.editedKit = editedKit;
    }

    public boolean hasEditedKit() {
        return this.kit != this.editedKit && this.editedKit != null;
    }

    public BattleKit getEditedKit() {
        return this.editedKit;
    }

    public void setEditedKit(BattleKit editedKit) {
        this.editedKit = editedKit;
    }

    public BattleKit getKit() {
        return this.kit;
    }

    public Player getPlayer() {
        return this.player;
    }

    public void setKit(BattleKit kit) {
        this.kit = kit;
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
