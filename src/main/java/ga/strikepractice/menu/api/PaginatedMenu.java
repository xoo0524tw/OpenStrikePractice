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

    public PaginatedMenu(Player var1, String var2, MenuSize var3) {
        super(var1, var3, CommonUtil.translateColors(var2));
        this.templateInventory =
                this.getPlugin().getServer().createInventory(this, var3.getSize(), this.getTitle());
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

    public void openPage(int var1) {
        int var2 = var1 < 1 ? 1 : Math.min(this.totalPages, var1);
        PaginatedMenu.MenuPage var3 = this.pages.get(var2);
        if (var3 != null) {
            this.currentPage = var2;
            var3.open();
        }
    }

    public Inventory getInventory() {
        return this.getCurrentPage().inventory;
    }

    public PaginatedMenu.MenuPage getCurrentPage() {
        return this.pages.get(this.currentPage);
    }

    @Override
    public void addButton(StrikeButton var1, int... var2) {
        for (int var6 : var2) {
            this.staticButtons.put(var6, var1);
            this.templateInventory.setItem(var6, var1.getItem());
        }
    }

    protected void addButton(StrikeButton var1) {
        if (var1 != null) {
            PaginatedMenu.MenuPage var2 = this.pages.get(this.totalPages);
            if (var2 == null) {
                var2 = new PaginatedMenu.MenuPage(this.createPageInventory());
                this.pages.put(this.totalPages, var2);
            }
            if (!var2.addButton(var1)) {
                this.totalPages++;
                this.addButton(var1);
            }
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
    public boolean handleClick(int var1, ClickType var2) {
        StrikeButton var3 = this.staticButtons.get(var1);
        if (var3 != null) {
            var3.execute(var2);
        } else {
            this.getCurrentPage().handleClick(var1, var2);
        }
        return true;
    }

    @Override
    public TextResolver menuResolver() {
        return super.menuResolver()
                .replaceObject("<page>", this.currentPage)
                .replaceObject("<maxpages>", this.totalPages)
                .replaceObject("<has_next>", this.hasNext())
                .replaceObject("<has_previous>", this.hasPrevious());
    }

    public Inventory createPageInventory() {
        Inventory var1 =
                this.getPlugin()
                        .getServer()
                        .createInventory(
                                this,
                                this.templateInventory.getSize(),
                                this.getTitle().replace("<page>", String.valueOf(this.totalPages)));
        ItemStack[] var2 = this.templateInventory.getContents();
        for (int var3 = 0; var3 < var2.length; var3++) {
            if (var2[var3] != null) {
                var1.setItem(var3, var2[var3].clone());
            }
        }
        return var1;
    }

    @Override
    public StrikeAction deserializeAction(String var1, String var2, ClickType... var3) {
        return "PAGE".equals(var1)
                ? new PageAction(this, var2)
                : super.deserializeAction(var1, var2, var3);
    }

    public class MenuPage {

        private final Inventory inventory;

        private final Map<Integer, StrikeButton> buttons = new HashMap<>();

        private MenuPage(Inventory var2) {
            this.inventory = var2;
        }

        private boolean addButton(StrikeButton var1) {
            int var2 = this.inventory.firstEmpty();
            if (var2 != -1) {
                this.inventory.setItem(var2, var1.getItem());
                this.buttons.put(var2, var1);
                return true;
            } else {
                return false;
            }
        }

        public void handleClick(int var1, ClickType var2) {
            StrikeButton var3 = this.buttons.get(var1);
            if (var3 != null) {
                var3.execute(var2);
            }
        }

        private void open() {
            this.refresh();
            Scheduler.runSync(() -> PaginatedMenu.this.getPlayer().openInventory(this.inventory));
        }

        private void refresh() {
            this.buttons.forEach(
                    (var1, var2) -> {
                        String var3 = PaginatedMenu.this.resolveText(var2.getEnabled());
                        if ("true".equalsIgnoreCase(var3)) {
                            this.inventory.setItem(
                                    var1, PaginatedMenu.this.resolveItem(var2.getItem()));
                        }
                    });
        }
    }
}
