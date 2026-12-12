package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class DefaultMatchDurationLimit implements MatchDurationLimit {
    private final StrikePractice plugin;
    private final Fight fight;
    private int minutes = 0;
    private final int limit;
    private boolean endingSoon;

    public DefaultMatchDurationLimit(Fight fight, StrikePractice plugin) {
        this.fight = fight;
        this.plugin = plugin;
        this.limit = plugin.getConfiguration().getInt("fight-duration-limit");
    }

    @Override
    public void onFightStart() {
        if (!(this.limit < 600)) {
            return;
        }

        (new BukkitRunnable() {
            public void run() {
                if (DefaultMatchDurationLimit.this.fight.hasEnded()) {
                    this.cancel();
                } else {
                    DefaultMatchDurationLimit.this.minutes++;
                    double duration =
                            (double) DefaultMatchDurationLimit.this.minutes / DefaultMatchDurationLimit.this.limit;
                    if (DefaultMatchDurationLimit.this.minutes >= DefaultMatchDurationLimit.this.limit) {
                        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                            if (AbstractFight.getCurrentFight(onlinePlayer) == DefaultMatchDurationLimit.this.fight
                                    || DefaultMatchDurationLimit.this.plugin.getSpectatorHandler()
                                    .getSpectatingMap()
                                    .get(onlinePlayer.getUniqueId()) == DefaultMatchDurationLimit.this.fight) {
                                DefaultMatchDurationLimit.this.plugin.sendMessage(
                                        onlinePlayer, "fight-duration-force-end");
                            }
                        }
                        Scheduler.runSync(() -> DefaultMatchDurationLimit.this.fight.forceEnd(null));
                        this.cancel();
                    } else if (duration >= 0.8) {
                        DefaultMatchDurationLimit.this.endingSoon = true;
                        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                            if (AbstractFight.getCurrentFight(onlinePlayer) == DefaultMatchDurationLimit.this.fight
                                    || DefaultMatchDurationLimit.this.plugin.getSpectatorHandler()
                                    .getSpectatingMap()
                                    .get(onlinePlayer.getUniqueId()) == DefaultMatchDurationLimit.this.fight) {
                                DefaultMatchDurationLimit.this.plugin.sendMessage(onlinePlayer,
                                        "fight-duration-limit", MapUtil.mapOf("<limit>",
                                        DefaultMatchDurationLimit.this.limit, "<left>",
                                        DefaultMatchDurationLimit.this.limit - DefaultMatchDurationLimit.this
                                        .minutes));
                            }
                        }
                    }
                }
            }
        }).runTaskTimerAsynchronously(this.plugin, 1200L, 1200L);
    }

    @Override
    public boolean isEndingSoon() {
        return this.endingSoon;
    }
}
