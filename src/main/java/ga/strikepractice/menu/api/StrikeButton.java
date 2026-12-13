package ga.strikepractice.menu.api;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class StrikeButton {
    private final ItemStack item;
    private final List<StrikeAction> actions;
    private final String enabled;

    public StrikeButton(ItemStack item, List<? extends StrikeAction> actions, String enabled) {
        checkNotNullParameter(item, "item");
        checkNotNullParameter(actions, "actions");
        checkNotNullParameter(enabled, "enabled");
        this.item = item;
        this.actions = (List<StrikeAction>) actions;
        this.enabled = enabled;
    }

    public final ItemStack getItem() {
        return this.item;
    }

    public final List<StrikeAction> getActions() {
        return this.actions;
    }

    public final String getEnabled() {
        return this.enabled;
    }

    public StrikeButton(ItemStack item, List<? extends StrikeAction> actions) {
        this(item, actions, "true");
    }

    public StrikeButton(ItemStack item, StrikeAction... action) {
        this(item, copyActions(item, action));
    }

    private static List<StrikeAction> copyActions(ItemStack item, StrikeAction[] actions) {
        checkNotNullParameter(item, "item");
        checkNotNullParameter(actions, "action");
        if (actions.length == 0) {
            return Collections.unmodifiableList(Collections.emptyList());
        }
        if (actions.length == 1) {
            return Collections.singletonList(actions[0]);
        }
        return new ArrayList<>(Arrays.asList(actions));
    }

    public final void execute(ClickType clickType) {
        checkNotNullParameter(clickType, "clickType");
        for (StrikeAction strikeAction : this.actions) {
            strikeAction.execute(clickType);
        }
    }

    public final ItemStack component1() {
        return this.item;
    }

    public final List<StrikeAction> component2() {
        return this.actions;
    }

    public final String component3() {
        return this.enabled;
    }

    public final StrikeButton copy(ItemStack item, List<? extends StrikeAction> actions, String enabled) {
        checkNotNullParameter(item, "item");
        checkNotNullParameter(actions, "actions");
        checkNotNullParameter(enabled, "enabled");
        return new StrikeButton(item, actions, enabled);
    }

    @Override
    public String toString() {
        return "StrikeButton(item=" + this.item + ", actions=" + this.actions + ", enabled=" + this.enabled + ')';
    }

    @Override
    public int hashCode() {
        int hash = this.item.hashCode();
        hash = hash * 31 + this.actions.hashCode();
        return hash * 31 + this.enabled.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StrikeButton)) {
            return false;
        }
        StrikeButton strikeButton = (StrikeButton) other;
        if (!Objects.equals(this.item, strikeButton.item)) {
            return false;
        }
        return !Objects.equals(this.actions, strikeButton.actions) ? false
                : Objects.equals(this.enabled, strikeButton.enabled);
    }
}
