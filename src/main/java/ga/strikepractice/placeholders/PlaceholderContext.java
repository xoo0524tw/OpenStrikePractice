package ga.strikepractice.placeholders;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.stats.PlayerStats;

import org.bukkit.entity.Player;

public class PlaceholderContext {
    private final PvPEvent event;
    private final Fight fight;
    private final Player player;
    private final PlayerStats stats;
    private final Party party;

    public PlaceholderContext(Player player, PvPEvent event, Fight fight, PlayerStats stats, Party party) {
        this.player = player;
        this.event = event;
        this.fight = fight;
        this.stats = stats;
        this.party = party;
    }

    public Party getParty() {
        return this.party;
    }

    public PvPEvent getEvent() {
        return this.event;
    }

    public Fight getFight() {
        return this.fight;
    }

    public Player getPlayer() {
        return this.player;
    }

    public PlayerStats getStats() {
        return this.stats;
    }

    public boolean isInParty() {
        return this.party != null;
    }

    public static PlaceholderContext of(Player player) {
        DefaultPlayerStats stats = DefaultPlayerStats.getStats(player.getUniqueId());
        PvPEvent event = PvPEvent.getEvent(player);
        Fight fight = AbstractFight.getCurrentFight(player);
        Party party = Party.getParty(player);
        if (fight == null) {
            fight = StrikePractice.getInstance().getSpectatorHandler().getSpectatingMap().get(player.getUniqueId());
        }
        return new PlaceholderContext(player, event, fight, stats, party);
    }
}
