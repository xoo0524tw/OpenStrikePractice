package ga.strikepractice.placeholders;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.other.FFAFight;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.hostedevents.brackets.Brackets;
import ga.strikepractice.hostedevents.juggernaut.Juggernaut;
import ga.strikepractice.hostedevents.koth.KOTH;
import ga.strikepractice.hostedevents.lms.LMS;
import ga.strikepractice.hostedevents.sumo.Sumo;
import ga.strikepractice.party.Party;

import org.bukkit.entity.Player;

public enum PlaceholderMode {
    DEFAULT,
    DUEL,
    PARTY_FFA,
    PARTY_SPLIT,
    PARTY_VS_PARTY,
    PARTY_VS_BOTS,
    BRACKETS,
    SUMO,
    JUGGERNAUT,
    LMS,
    QUEUE,
    KOTH,
    SPECTATOR,
    FFA;

    @Override
    public String toString() {
        return super.toString().toLowerCase().replace("_", "-");
    }

    public static PlaceholderMode resolve(Player var0) {
        PlaceholderMode var1 = DEFAULT;
        if (!var0.hasMetadata("StrikePracticeWaitingQueue")
                && (!var0.hasMetadata("StrikePracticeWaiting2v2Queue")
                        || Party.getParty(var0) == null)) {
            PvPEvent var2 = PvPEvent.getEvent(var0);
            if (var2 != null) {
                if (var2 instanceof Sumo) {
                    var1 = SUMO;
                } else if (var2 instanceof Brackets) {
                    var1 = BRACKETS;
                } else if (var2 instanceof Juggernaut) {
                    var1 = JUGGERNAUT;
                } else if (var2 instanceof LMS) {
                    var1 = LMS;
                } else if (var2 instanceof KOTH) {
                    var1 = KOTH;
                }
            } else {
                Fight var3 = AbstractFight.getCurrentFight(var0);
                if (var3 != null) {
                    if (var3 instanceof Duel || var3 instanceof BotDuel) {
                        var1 = DUEL;
                    } else if (var3 instanceof PartyFFA) {
                        var1 = PARTY_FFA;
                    } else if (var3 instanceof PartySplit) {
                        var1 = PARTY_SPLIT;
                    } else if (var3 instanceof PartyVsParty) {
                        var1 = PARTY_VS_PARTY;
                    } else if (var3 instanceof PartyVsBots) {
                        var1 = PARTY_VS_BOTS;
                    } else if (var3 instanceof FFAFight) {
                    }
                } else if (StrikePractice.getInstance().getSpectatorHandler().isSpectator(var0)
                        && StrikePractice.getInstance()
                                        .getSpectatorHandler()
                                        .getSpectatingMap()
                                        .get(var0.getUniqueId())
                                != null) {
                    var1 = SPECTATOR;
                }
            }
            return var1;
        } else {
            return QUEUE;
        }
    }
}
