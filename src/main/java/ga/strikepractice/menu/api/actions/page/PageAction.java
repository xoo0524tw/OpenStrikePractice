package ga.strikepractice.menu.api.actions.page;

import ga.strikepractice.menu.api.PaginatedMenu;
import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.event.inventory.ClickType;

public class PageAction extends StrikeAction {
    public PageAction(PaginatedMenu paginatedMenu, String page, ClickType... clickTypes) {
        super(() -> {
            switch (page.toUpperCase()) {
                case "NEXT":
                    paginatedMenu.nextPage();
                    break;
                case "PREVIOUS":
                    paginatedMenu.previousPage();
                    break;
                default:
                    try {
                        int pageNumber = Integer.parseInt(page);
                        paginatedMenu.openPage(pageNumber);
                    } catch (Exception ignored) {
                    }
            }
        },
        clickTypes);
    }
}
