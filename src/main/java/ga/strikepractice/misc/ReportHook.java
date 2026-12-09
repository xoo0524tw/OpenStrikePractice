package ga.strikepractice.misc;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

public class ReportHook implements Listener {

    public static String lastReport;

    private static final Collection<String> reportAliases = new HashSet<>();

    public static final Set<Consumer<Player>> reportListeners = new HashSet<>();

    public ReportHook() {
        reportAliases.add("report");
        if (Bukkit.getCommandAliases().containsKey("report")) {
            for (String var4 : (String[]) Bukkit.getCommandAliases().get("report")) {
                reportAliases.add(var4.toLowerCase());
            }
        }
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent var1) {
        String var2 = var1.getMessage().toLowerCase();
        for (String var4 : reportAliases) {
            if (var2.startsWith("/" + var4)) {
                String[] var5 = var1.getMessage().split(" ");
                if (var5.length > 1) {
                    Player var6 = Bukkit.getPlayer(var5[1]);
                    if (var6 != null) {
                        lastReport = var6.getName();
                        reportListeners.forEach(var1x -> var1x.accept(var6));
                    }
                }
                return;
            }
        }
    }
}
