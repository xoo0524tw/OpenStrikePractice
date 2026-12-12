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
            for (String command : (String[]) Bukkit.getCommandAliases().get("report")) {
                reportAliases.add(command.toLowerCase());
            }
        }
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent sender) {
        String lowerCase = sender.getMessage().toLowerCase();
        for (String alias : reportAliases) {
            if (lowerCase.startsWith("/" + alias)) {
                String[] parts = sender.getMessage().split(" ");
                if (parts.length > 1) {
                    Player player = Bukkit.getPlayer(parts[1]);
                    if (player != null) {
                        lastReport = player.getName();
                        reportListeners.forEach(consumer -> consumer.accept(player));
                    }
                }
                return;
            }
        }
    }
}
