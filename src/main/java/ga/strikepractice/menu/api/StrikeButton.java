package ga.strikepractice.menu.api;

import kotlin.collections.ArraysKt;
import kotlin.jvm.internal.Intrinsics;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class StrikeButton {
    private final ItemStack item;
    private final List<StrikeAction> actions;
    private final String enabled;

    public StrikeButton(ItemStack item, List<? extends StrikeAction> actions, String enabled) {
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
        this(item, ArraysKt.toList(action));
    }

    public final void execute(ClickType clickType) {
        Iterable actions = this.actions;
        for (Object rawStrikeAction : actions) {
            StrikeAction strikeAction = (StrikeAction) rawStrikeAction;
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
        return new StrikeButton(item, actions, enabled);
    }

    @Override
    public String toString() {
        return "StrikeButton(item=" + this.item + ", actions=" + this.actions + ", enabled=" + this.enabled + 41;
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
        if (!Intrinsics.areEqual(this.item, strikeButton.item)) {
            return false;
        }
        return !Intrinsics.areEqual(this.actions, strikeButton.actions) ? false
                : Intrinsics.areEqual(this.enabled, strikeButton.enabled);
    }
}
