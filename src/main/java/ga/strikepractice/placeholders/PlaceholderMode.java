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
    DEFAULT, DUEL, PARTY_FFA, PARTY_SPLIT, PARTY_VS_PARTY, PARTY_VS_BOTS,
            BRACKETS, SUMO, JUGGERNAUT, LMS, QUEUE, KOTH, SPECTATOR,
    FFA;

    @Override
    public String toString() {
        return super.toString().toLowerCase().replace("_", "-");
    }

    public static PlaceholderMode resolve(Player player) {
        PlaceholderMode placeholderMode = DEFAULT;
        if (!(!player.hasMetadata("StrikePracticeWaitingQueue")
                && (!player.hasMetadata("StrikePracticeWaiting2v2Queue") || Party.getParty(player) == null))) {
            return QUEUE;
        }

        PvPEvent event = PvPEvent.getEvent(player);
        if (event != null) {
            if (event instanceof Sumo) {
                placeholderMode = SUMO;
            } else if (event instanceof Brackets) {
                placeholderMode = BRACKETS;
            } else if (event instanceof Juggernaut) {
                placeholderMode = JUGGERNAUT;
            } else if (event instanceof LMS) {
                placeholderMode = LMS;
            } else if (event instanceof KOTH) {
                placeholderMode = KOTH;
            }
        } else {
            Fight fight = AbstractFight.getCurrentFight(player);
            if (fight != null) {
                if (fight instanceof Duel || fight instanceof BotDuel) {
                    placeholderMode = DUEL;
                } else if (fight instanceof PartyFFA) {
                    placeholderMode = PARTY_FFA;
                } else if (fight instanceof PartySplit) {
                    placeholderMode = PARTY_SPLIT;
                } else if (fight instanceof PartyVsParty) {
                    placeholderMode = PARTY_VS_PARTY;
                } else if (fight instanceof PartyVsBots) {
                    placeholderMode = PARTY_VS_BOTS;
                } else if (fight instanceof FFAFight) {
                }
            } else if (StrikePractice.getInstance().getSpectatorHandler().isSpectator(player)
                    && StrikePractice.getInstance().getSpectatorHandler()
                    .getSpectatingMap().get(player.getUniqueId()) != null) {
                placeholderMode = SPECTATOR;
            }
        }
        return placeholderMode;
    }
}
