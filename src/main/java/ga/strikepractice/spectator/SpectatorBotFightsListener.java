package ga.strikepractice.spectator;

import ga.strikepractice.events.BotDuelEndEvent;
import ga.strikepractice.events.PartyVsBotsEndEvent;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class SpectatorBotFightsListener implements Listener {

    private final SpectatorFightsListener fightsListener;

    public SpectatorBotFightsListener(SpectatorFightsListener var1) {
        this.fightsListener = var1;
    }

    @EventHandler
    public void onBotEnd(BotDuelEndEvent var1) {
        this.fightsListener.onFightEnd(var1);
    }

    @EventHandler
    public void onPartyVsBotsEnd(PartyVsBotsEndEvent var1) {
        this.fightsListener.onFightEnd(var1);
    }
}
