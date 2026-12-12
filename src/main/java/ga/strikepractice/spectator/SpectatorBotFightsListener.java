package ga.strikepractice.spectator;

import ga.strikepractice.events.BotDuelEndEvent;
import ga.strikepractice.events.PartyVsBotsEndEvent;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class SpectatorBotFightsListener implements Listener {
    private final SpectatorFightsListener fightsListener;

    public SpectatorBotFightsListener(SpectatorFightsListener fightsListener) {
        this.fightsListener = fightsListener;
    }

    @EventHandler
    public void onBotEnd(BotDuelEndEvent event) {
        this.fightsListener.onFightEnd(event);
    }

    @EventHandler
    public void onPartyVsBotsEnd(PartyVsBotsEndEvent event) {
        this.fightsListener.onFightEnd(event);
    }
}
