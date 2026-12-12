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

    public SingularMenu(String title, Player player, MenuSize menuSize) {
        super(player, menuSize, CommonUtil.translateColors(title));
        this.inventory = this.getPlugin().getServer().createInventory(this, menuSize.getSize(), this.getTitle());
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
        this.buttonSlots.forEach((strikeButton, indices) -> {
            String enabledText = this.resolveText(strikeButton.getEnabled());
            if ("true".equalsIgnoreCase(enabledText)) {
                for (int slot : indices) {
                    this.inventory.setItem(slot, this.resolveItem(strikeButton.getItem()));
                    this.slotButtons.put(slot, strikeButton);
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
    public boolean handleClick(int slot, ClickType clickType) {
        StrikeButton strikeButton = this.slotButtons.get(slot);
        if (strikeButton != null) {
            strikeButton.execute(clickType);
        }
        return true;
    }

    @Override
    public void addButton(StrikeButton strikeButton, int... indices) {
        this.buttonSlots.put(strikeButton, indices);
    }
}
