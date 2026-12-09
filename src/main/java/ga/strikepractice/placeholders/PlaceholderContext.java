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

    public PlaceholderContext(
            Player var1, PvPEvent var2, Fight var3, PlayerStats var4, Party var5) {
        this.player = var1;
        this.event = var2;
        this.fight = var3;
        this.stats = var4;
        this.party = var5;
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

    public static PlaceholderContext of(Player var0) {
        DefaultPlayerStats var1 = DefaultPlayerStats.getStats(var0.getUniqueId());
        PvPEvent var2 = PvPEvent.getEvent(var0);
        Fight var3 = AbstractFight.getCurrentFight(var0);
        Party var4 = Party.getParty(var0);
        if (var3 == null) {
            var3 =
                    StrikePractice.getInstance()
                            .getSpectatorHandler()
                            .getSpectatingMap()
                            .get(var0.getUniqueId());
        }
        return new PlaceholderContext(var0, var2, var3, var1, var4);
    }
}
