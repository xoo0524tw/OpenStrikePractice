package ga.strikepractice.menu.api;

import java.util.Arrays;

import org.bukkit.event.inventory.ClickType;

public class StrikeAction {
    private final Runnable action;
    private final ClickType[] clickTypes;

    public StrikeAction(Runnable action, ClickType... clickTypes) {
        this.action = action;
        this.clickTypes = clickTypes;
    }

    public final void execute(ClickType clickType) {
        if (this.clickTypes.length == 0 || Arrays.asList(this.clickTypes).contains(clickType)) {
            this.action.run();
        }
    }
}
