package ga.strikepractice.menu.api.actions.page;

import ga.strikepractice.menu.api.PaginatedMenu;
import ga.strikepractice.menu.api.StrikeAction;

import org.bukkit.event.inventory.ClickType;

public class PageAction extends StrikeAction {
    public PageAction(PaginatedMenu var1, String var2, ClickType... var3) {
        super(
                () -> {
                    switch (var2.toUpperCase()) {
                        case "NEXT":
                            var1.nextPage();
                            break;
                        case "PREVIOUS":
                            var1.previousPage();
                            break;
                        default:
                            try {
                                int var4 = Integer.parseInt(var2);
                                var1.openPage(var4);
                            } catch (Exception var5) {
                            }
                    }
                },
                var3);
    }
}
