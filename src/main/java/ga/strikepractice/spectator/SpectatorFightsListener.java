package ga.strikepractice.spectator;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.events.FightEndEvent;
import ga.strikepractice.events.PartyFFAEndEvent;
import ga.strikepractice.events.PartySplitEndEvent;
import ga.strikepractice.events.PartyVsPartyEndEvent;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class SpectatorFightsListener implements Listener {

    private final StrikePractice plugin;

    public SpectatorFightsListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent var1) {
        this.onFightEnd(var1);
    }

    @EventHandler
    public void onPartyFFAEnd(PartyFFAEndEvent var1) {
        this.onFightEnd((FightEndEvent) var1);
    }

    @EventHandler
    public void onPartySplitEnd(PartySplitEndEvent var1) {
        this.onFightEnd((FightEndEvent) var1);
    }

    @EventHandler
    public void onPartyVsPartyEnd(PartyVsPartyEndEvent var1) {
        this.onFightEnd((FightEndEvent) var1);
    }

    void onFightEnd(FightEndEvent var1) {
        Bukkit.getScheduler()
                .scheduleSyncDelayedTask(
                        this.plugin,
                        () -> {
                            for (Player var3 : Bukkit.getOnlinePlayers()) {
                                if (this.plugin.getSpectatorHandler().isSpectator(var3)
                                        && this.plugin
                                                .getSpectatorHandler()
                                                .getSpectatingMap()
                                                .containsKey(var3.getUniqueId())
                                        && var1.getFight()
                                                .equals(
                                                        this.plugin
                                                                .getSpectatorHandler()
                                                                .getSpectatingMap()
                                                                .get(var3.getUniqueId()))) {
                                    this.plugin.getSpectatorHandler().removeSpectator(var3, true);
                                }
                            }
                        },
                        20L
                                        * Math.max(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getInt("wait-before-teleport"),
                                                2)
                                + 1L);
    }
}
