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

    public SpectatorFightsListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent event) {
        this.onFightEnd(event);
    }

    @EventHandler
    public void onPartyFFAEnd(PartyFFAEndEvent event) {
        this.onFightEnd((FightEndEvent) event);
    }

    @EventHandler
    public void onPartySplitEnd(PartySplitEndEvent event) {
        this.onFightEnd((FightEndEvent) event);
    }

    @EventHandler
    public void onPartyVsPartyEnd(PartyVsPartyEndEvent event) {
        this.onFightEnd((FightEndEvent) event);
    }

    void onFightEnd(FightEndEvent event) {
        Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (this.plugin.getSpectatorHandler().isSpectator(onlinePlayer) && this.plugin.getSpectatorHandler()
                        .getSpectatingMap().containsKey(onlinePlayer.getUniqueId()) && event.getFight().equals(
                        this.plugin.getSpectatorHandler().getSpectatingMap().get(onlinePlayer.getUniqueId()))) {
                    this.plugin.getSpectatorHandler().removeSpectator(onlinePlayer, true);
                }
            }
        },
        20L * Math.max(this.plugin.getConfiguration().getInt("wait-before-teleport"), 2) + 1L);
    }
}
