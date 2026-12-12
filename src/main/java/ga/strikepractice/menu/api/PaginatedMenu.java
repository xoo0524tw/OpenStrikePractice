package ga.strikepractice.menu.api;

import ga.strikepractice.menu.api.actions.page.PageAction;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public abstract class PaginatedMenu extends Menu {
    private final Inventory templateInventory;
    private int currentPage = 1;
    private int totalPages = 1;

    private final Map<Integer, PaginatedMenu.MenuPage> pages = new HashMap<>();

    private final Map<Integer, StrikeButton> staticButtons = new HashMap<>();

    public PaginatedMenu(Player player, String title, MenuSize menuSize) {
        super(player, menuSize, CommonUtil.translateColors(title));
        this.templateInventory = this.getPlugin().getServer()
                .createInventory(this, menuSize.getSize(), this.getTitle());
    }

    @Override
    public void open() {
        this.setPreviousMenu(this.getManager().as(this.getPlayer()));
        this.openPage(1);
    }

    @Override
    public void refresh() {
        this.getCurrentPage().refresh();
        this.getPlayer().updateInventory();
    }

    @Override
    public boolean refreshable() {
        return false;
    }

    public void openPage(int page) {
        int currentPage = page < 1 ? 1 : Math.min(this.totalPages, page);
        PaginatedMenu.MenuPage menuPage = this.pages.get(currentPage);
        if (menuPage != null) {
            this.currentPage = currentPage;
            menuPage.open();
        }
    }

    public Inventory getInventory() {
        return this.getCurrentPage().inventory;
    }

    public PaginatedMenu.MenuPage getCurrentPage() {
        return this.pages.get(this.currentPage);
    }

    @Override
    public void addButton(StrikeButton strikeButton, int... indices) {
        for (int slot : indices) {
            this.staticButtons.put(slot, strikeButton);
            this.templateInventory.setItem(slot, strikeButton.getItem());
        }
    }

    protected void addButton(StrikeButton strikeButton) {
        if (strikeButton == null) {
            return;
        }

        PaginatedMenu.MenuPage menuPage = this.pages.get(this.totalPages);
        if (menuPage == null) {
            menuPage = new PaginatedMenu.MenuPage(this.createPageInventory());
            this.pages.put(this.totalPages, menuPage);
        }
        if (!menuPage.addButton(strikeButton)) {
            this.totalPages++;
            this.addButton(strikeButton);
        }
    }

    private boolean hasNext() {
        return this.currentPage < this.totalPages;
    }

    private boolean hasPrevious() {
        return this.currentPage > 1;
    }

    public void nextPage() {
        if (this.hasNext()) {
            this.currentPage++;
            this.openPage(this.currentPage);
        }
    }

    public void previousPage() {
        if (this.hasPrevious()) {
            this.currentPage--;
            this.openPage(this.currentPage);
        }
    }

    @Override
    public boolean handleClick(int slot, ClickType clickType) {
        StrikeButton strikeButton = this.staticButtons.get(slot);
        if (strikeButton != null) {
            strikeButton.execute(clickType);
        } else {
            this.getCurrentPage().handleClick(slot, clickType);
        }
        return true;
    }

    @Override
    public TextResolver menuResolver() {
        return super.menuResolver().replaceObject("<page>", this.currentPage)
                .replaceObject("<maxpages>", this.totalPages).replaceObject("<has_next>", this.hasNext())
                .replaceObject("<has_previous>", this.hasPrevious());
    }

    public Inventory createPageInventory() {
        Inventory inventory = this.getPlugin().getServer().createInventory(this, this.templateInventory.getSize(),
                this.getTitle().replace("<page>", String.valueOf(this.totalPages)));
        ItemStack[] items = this.templateInventory.getContents();
        for (int index = 0; index < items.length; index++) {
            if (items[index] != null) {
                inventory.setItem(index, items[index].clone());
            }
        }
        return inventory;
    }

    @Override
    public StrikeAction deserializeAction(String actionName, String actionData, ClickType... clickType) {
        return "PAGE".equals(actionName) ? new PageAction(this, actionData)
                : super.deserializeAction(actionName, actionData, clickType);
    }

    public class MenuPage {
        private final Inventory inventory;

        private final Map<Integer, StrikeButton> buttons = new HashMap<>();

        private MenuPage(Inventory inventory) {
            this.inventory = inventory;
        }

        private boolean addButton(StrikeButton strikeButton) {
            int slot = this.inventory.firstEmpty();
            if (slot == -1) {
                return false;
            }

            this.inventory.setItem(slot, strikeButton.getItem());
            this.buttons.put(slot, strikeButton);
            return true;
        }

        public void handleClick(int slot, ClickType clickType) {
            StrikeButton strikeButton = this.buttons.get(slot);
            if (strikeButton != null) {
                strikeButton.execute(clickType);
            }
        }

        private void open() {
            this.refresh();
            Scheduler.runSync(() -> PaginatedMenu.this.getPlayer().openInventory(this.inventory));
        }

        private void refresh() {
            this.buttons.forEach((slot, strikeButton) -> {
                String enabledText = PaginatedMenu.this.resolveText(strikeButton.getEnabled());
                if ("true".equalsIgnoreCase(enabledText)) {
                    this.inventory.setItem(slot, PaginatedMenu.this.resolveItem(strikeButton.getItem()));
                }
            });
        }
    }
}
