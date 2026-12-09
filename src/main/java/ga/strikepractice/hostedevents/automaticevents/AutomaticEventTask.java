package ga.strikepractice.hostedevents.automaticevents;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.TimeUtil;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

public class AutomaticEventTask extends BukkitRunnable {

    public static final Map<AutomaticEvent, String> runningEvents =
            Collections.synchronizedMap(new HashMap<>());

    private final StrikePractice plugin;

    public AutomaticEventTask(StrikePractice var1) {
        this.plugin = var1;
    }

    public void run() {
        Calendar var1 = TimeUtil.getCurrentCalendarTime();
        int var2 = var1.get(11);
        int var3 = var1.get(12);
        for (Entry var5 : getScheduledEvents().entrySet()) {
            String[] var6 = ((String) var5.getKey()).split(":");
            try {
                int var7 = Integer.parseInt(var6[0]);
                int var8 = Integer.parseInt(var6[1]);
                if (var7 == var2 && var8 == var3) {
                    if (runningEvents.containsValue(
                            ((AutomaticEventType) var5.getValue()).toString())) {
                        return;
                    }
                    runningEvents.put(
                            new AutomaticEvent(
                                    this.plugin, ((AutomaticEventType) var5.getValue()).toString()),
                            ((AutomaticEventType) var5.getValue()).toString());
                }
            } catch (NumberFormatException | IndexOutOfBoundsException var9) {
                Bukkit.getLogger()
                        .warning(
                                "Could not start automatic event! The format:"
                                        + var5
                                        + " is invalid! Format should be: hours:minutes:event(for example: 15:30:lms)");
            }
        }
    }

    public static Map<String, AutomaticEventType> getScheduledEvents() {
        HashMap var0 = new HashMap();
        for (String var2 :
                StrikePractice.getInstance()
                        .getConfiguration()
                        .getStringList("automatic-events.times")) {
            String[] var3 = var2.split(":");
            try {
                int var4 = Integer.parseInt(var3[0]);
                int var5 = Integer.parseInt(var3[1]);
                AutomaticEventType var6 = AutomaticEventType.fromString(var3[2]);
                if (var6 != null) {
                    var0.put((var4 == 0 ? "00" : var4) + ":" + (var5 == 0 ? "00" : var5), var6);
                }
            } catch (NumberFormatException | IndexOutOfBoundsException var7) {
                Bukkit.getLogger()
                        .warning(
                                "Could not start automatic event! The format:"
                                        + var2
                                        + " is invalid! Format should be: hours:minutes:event(for example: 15:30:lms)");
            }
        }
        return var0;
    }

    public static void startTask(StrikePractice var0) {
        new AutomaticEventTask(var0)
                .runTaskTimerAsynchronously(
                        var0, 600L, StrikePractice.performanceMode ? 900L : 400L);
    }
}
