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

    public DefaultMatchDurationLimit(Fight var1, StrikePractice var2) {
        this.fight = var1;
        this.plugin = var2;
        this.limit = var2.getConfiguration().getInt("fight-duration-limit");
    }

    @Override
    public void onFightStart() {
        if (this.limit < 600) {
            (new BukkitRunnable() {

                        public void run() {
                            if (DefaultMatchDurationLimit.this.fight.hasEnded()) {
                                this.cancel();
                            } else {
                                DefaultMatchDurationLimit.this.minutes++;
                                double var1 =
                                        (double) DefaultMatchDurationLimit.this.minutes
                                                / DefaultMatchDurationLimit.this.limit;
                                if (DefaultMatchDurationLimit.this.minutes
                                        >= DefaultMatchDurationLimit.this.limit) {
                                    for (Player var4 : Bukkit.getOnlinePlayers()) {
                                        if (AbstractFight.getCurrentFight(var4)
                                                        == DefaultMatchDurationLimit.this.fight
                                                || DefaultMatchDurationLimit.this
                                                                .plugin
                                                                .getSpectatorHandler()
                                                                .getSpectatingMap()
                                                                .get(var4.getUniqueId())
                                                        == DefaultMatchDurationLimit.this.fight) {
                                            DefaultMatchDurationLimit.this.plugin.sendMessage(
                                                    var4, "fight-duration-force-end");
                                        }
                                    }
                                    Scheduler.runSync(
                                            () ->
                                                    DefaultMatchDurationLimit.this.fight.forceEnd(
                                                            null));
                                    this.cancel();
                                } else if (var1 >= 0.8) {
                                    DefaultMatchDurationLimit.this.endingSoon = true;
                                    for (Player var6 : Bukkit.getOnlinePlayers()) {
                                        if (AbstractFight.getCurrentFight(var6)
                                                        == DefaultMatchDurationLimit.this.fight
                                                || DefaultMatchDurationLimit.this
                                                                .plugin
                                                                .getSpectatorHandler()
                                                                .getSpectatingMap()
                                                                .get(var6.getUniqueId())
                                                        == DefaultMatchDurationLimit.this.fight) {
                                            DefaultMatchDurationLimit.this.plugin.sendMessage(
                                                    var6,
                                                    "fight-duration-limit",
                                                    MapUtil.mapOf(
                                                            "<limit>",
                                                            DefaultMatchDurationLimit.this.limit,
                                                            "<left>",
                                                            DefaultMatchDurationLimit.this.limit
                                                                    - DefaultMatchDurationLimit.this
                                                                            .minutes));
                                        }
                                    }
                                }
                            }
                        }
                    })
                    .runTaskTimerAsynchronously(this.plugin, 1200L, 1200L);
        }
    }

    @Override
    public boolean isEndingSoon() {
        return this.endingSoon;
    }
}
