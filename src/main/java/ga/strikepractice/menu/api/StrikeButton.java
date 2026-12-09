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
        Iterable var2 = this.actions;
        for (Object var5 : var2) {
            StrikeAction var6 = (StrikeAction) var5;
            var6.execute(clickType);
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

    public final StrikeButton copy(
            ItemStack item, List<? extends StrikeAction> actions, String enabled) {
        return new StrikeButton(item, actions, enabled);
    }

    @Override
    public String toString() {
        return "StrikeButton(item="
                + this.item
                + ", actions="
                + this.actions
                + ", enabled="
                + this.enabled
                + 41;
    }

    @Override
    public int hashCode() {
        int var1 = this.item.hashCode();
        var1 = var1 * 31 + this.actions.hashCode();
        return var1 * 31 + this.enabled.hashCode();
    }

    @Override
    public boolean equals(Object var1) {
        if (this == var1) {
            return true;
        } else if (!(var1 instanceof StrikeButton)) {
            return false;
        } else {
            StrikeButton var2 = (StrikeButton) var1;
            if (!Intrinsics.areEqual(this.item, var2.item)) {
                return false;
            } else {
                return !Intrinsics.areEqual(this.actions, var2.actions)
                        ? false
                        : Intrinsics.areEqual(this.enabled, var2.enabled);
            }
        }
    }
}
