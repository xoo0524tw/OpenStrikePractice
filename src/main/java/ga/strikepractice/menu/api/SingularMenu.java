package ga.strikepractice.menu.api;

import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;

import java.util.HashMap;
import java.util.Map;

public abstract class SingularMenu extends Menu {

    private final Inventory inventory;

    protected final Map<StrikeButton, int[]> buttonSlots = new HashMap<>();

    private final Map<Integer, StrikeButton> slotButtons = new HashMap<>();

    public SingularMenu(String var1, Player var2, MenuSize var3) {
        super(var2, var3, CommonUtil.translateColors(var1));
        this.inventory =
                this.getPlugin().getServer().createInventory(this, var3.getSize(), this.getTitle());
    }

    public Inventory getInventory() {
        return this.inventory;
    }

    @Override
    public void open() {
        this.setPreviousMenu(this.getManager().as(this.getPlayer()));
        this.refresh();
        Scheduler.runSync(() -> this.getPlayer().openInventory(this.inventory));
    }

    @Override
    public void refresh() {
        this.buttonSlots.forEach(
                (var1, var2) -> {
                    String var3 = this.resolveText(var1.getEnabled());
                    if ("true".equalsIgnoreCase(var3)) {
                        for (int var7 : var2) {
                            this.inventory.setItem(var7, this.resolveItem(var1.getItem()));
                            this.slotButtons.put(var7, var1);
                        }
                    }
                });
        this.getPlayer().updateInventory();
    }

    @Override
    public boolean refreshable() {
        return false;
    }

    @Override
    public boolean handleClick(int var1, ClickType var2) {
        StrikeButton var3 = this.slotButtons.get(var1);
        if (var3 != null) {
            var3.execute(var2);
        }
        return true;
    }

    @Override
    public void addButton(StrikeButton var1, int... var2) {
        this.buttonSlots.put(var1, var2);
    }
}
