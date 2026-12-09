package ga.strikepractice.menu.api;

import kotlin.collections.ArraysKt;

import org.bukkit.event.inventory.ClickType;

public class StrikeAction {

    private final Runnable action;

    private final ClickType[] clickTypes;

    public StrikeAction(Runnable action, ClickType... clickTypes) {
        this.action = action;
        this.clickTypes = clickTypes;
    }

    public final void execute(ClickType clickType) {
        if (this.clickTypes.length == 0 || ArraysKt.contains(this.clickTypes, clickType)) {
            this.action.run();
        }
    }
}
