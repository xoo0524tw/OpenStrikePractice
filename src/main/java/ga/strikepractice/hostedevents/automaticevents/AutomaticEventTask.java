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
    public static final Map<AutomaticEvent, String> runningEvents = Collections.synchronizedMap(new HashMap<>());

    private final StrikePractice plugin;

    public AutomaticEventTask(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public void run() {
        Calendar calendar = TimeUtil.getCurrentCalendarTime();
        int hour = calendar.get(11);
        int minute = calendar.get(12);
        for (Entry<String, AutomaticEventType> entry : getScheduledEvents().entrySet()) {
            String[] parts = (entry.getKey()).split(":");
            try {
                int scheduledHour = Integer.parseInt(parts[0]);
                int scheduledMinute = Integer.parseInt(parts[1]);
                if (scheduledHour == hour && scheduledMinute == minute) {
                    if (runningEvents.containsValue(entry.getValue().toString())) {
                        return;
                    }
                    runningEvents.put(new AutomaticEvent(this.plugin,
                            entry.getValue().toString()),
                            entry.getValue().toString());
                }
            } catch (NumberFormatException | IndexOutOfBoundsException ignored) {
                Bukkit.getLogger().warning("Could not start automatic event! The format:" + entry
                        + " is invalid! Format should be: hours:minutes:event(for example: 15:30:lms)");
            }
        }
    }

    public static Map<String, AutomaticEventType> getScheduledEvents() {
        HashMap<String, AutomaticEventType> scheduledEvents = new HashMap<>();
        for (String schedule : StrikePractice.getInstance().getConfiguration()
                .getStringList("automatic-events.times")) {
            String[] parts = schedule.split(":");
            try {
                int hour = Integer.parseInt(parts[0]);
                int minute = Integer.parseInt(parts[1]);
                AutomaticEventType automaticEventType = AutomaticEventType.fromString(parts[2]);
                if (automaticEventType != null) {
                    scheduledEvents.put((hour == 0 ? "00" : hour) + ":" + (minute == 0 ? "00" : minute),
                            automaticEventType);
                }
            } catch (NumberFormatException | IndexOutOfBoundsException ignored) {
                Bukkit.getLogger().warning("Could not start automatic event! The format:" + schedule
                        + " is invalid! Format should be: hours:minutes:event(for example: 15:30:lms)");
            }
        }
        return scheduledEvents;
    }

    public static void startTask(StrikePractice plugin) {
        new AutomaticEventTask(plugin)
                .runTaskTimerAsynchronously(plugin, 600L, StrikePractice.performanceMode ? 900L : 400L);
    }
}
