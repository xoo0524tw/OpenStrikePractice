package ga.strikepractice.hostedevents;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.hostedevents.brackets.BracketsCommand;
import ga.strikepractice.hostedevents.juggernaut.JuggernautCommand;
import ga.strikepractice.hostedevents.koth.KOTHCommand;
import ga.strikepractice.hostedevents.lms.LMSCommand;
import ga.strikepractice.hostedevents.sumo.SumoCommand;

import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

@APIClass
public interface PvPEvent {

    void start();

    void stop();

    boolean hasStarted();

    BattleKit getKit();

    static boolean isInEvent(Player var0) {
        if (LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers().contains(var0.getName())) {
            return true;
        } else if (var0.hasMetadata("ToppeBattlesLmsWaiting")) {
            return true;
        } else if (var0.hasMetadata("StrikePracticeJuggernaut")) {
            return true;
        } else if (JuggernautCommand.juggernaut != null
                && JuggernautCommand.juggernaut.getJuggernautName() != null
                && JuggernautCommand.juggernaut
                        .getJuggernautName()
                        .equalsIgnoreCase(var0.getName())) {
            return true;
        } else if (BracketsCommand.brackets != null
                && BracketsCommand.brackets.getPlayers().containsKey(var0.getName())) {
            return true;
        } else if (SumoCommand.sumo != null
                && SumoCommand.sumo.getPlayers().containsKey(var0.getName())) {
            return true;
        } else {
            return KOTHCommand.joined.contains(var0.getUniqueId())
                    ? true
                    : KOTHCommand.koth != null
                            && (KOTHCommand.koth
                                            .getTeam1()
                                            .getMembers()
                                            .contains(var0.getUniqueId())
                                    || KOTHCommand.koth
                                            .getTeam2()
                                            .getMembers()
                                            .contains(var0.getUniqueId()));
        }
    }

    static String getEventString(Player var0) {
        if (LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers().contains(var0.getName())) {
            return "lms (alive)";
        } else if (var0.hasMetadata("ToppeBattlesLmsWaiting")) {
            return "lms (waiting)";
        } else if (var0.hasMetadata("StrikePracticeJuggernaut")) {
            return "juggernaut (joined)";
        } else if (JuggernautCommand.juggernaut != null
                && JuggernautCommand.juggernaut.getJuggernautName() != null
                && JuggernautCommand.juggernaut
                        .getJuggernautName()
                        .equalsIgnoreCase(var0.getName())) {
            return "juggernaut (the juggernaut)";
        } else if (BracketsCommand.brackets != null
                && BracketsCommand.brackets.getPlayers().containsKey(var0.getName())) {
            return "brackets";
        } else if (SumoCommand.sumo != null
                && SumoCommand.sumo.getPlayers().containsKey(var0.getName())) {
            return "sumo";
        } else if (KOTHCommand.joined.contains(var0.getUniqueId())) {
            return "koth (waiting)";
        } else {
            return KOTHCommand.koth == null
                            || !KOTHCommand.koth
                                            .getTeam1()
                                            .getMembers()
                                            .contains(var0.getUniqueId())
                                    && !KOTHCommand.koth
                                            .getTeam2()
                                            .getMembers()
                                            .contains(var0.getUniqueId())
                    ? "not in event"
                    : "koth";
        }
    }

    static PvPEvent getEvent(Player var0) {
        if (LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers().contains(var0.getName())) {
            return LMSCommand.lms;
        } else if (JuggernautCommand.juggernaut != null
                && var0.hasMetadata("StrikePracticeJuggernaut")) {
            return JuggernautCommand.juggernaut;
        } else if (JuggernautCommand.juggernaut != null
                && JuggernautCommand.juggernaut.getJuggernautName() != null
                && JuggernautCommand.juggernaut.getJuggernautName().equals(var0.getName())) {
            return JuggernautCommand.juggernaut;
        } else if (BracketsCommand.brackets != null
                && BracketsCommand.brackets.getPlayers().containsKey(var0.getName())) {
            return BracketsCommand.brackets;
        } else if (SumoCommand.sumo != null
                && SumoCommand.sumo.getPlayers().containsKey(var0.getName())) {
            return SumoCommand.sumo;
        } else if (KOTHCommand.joined.contains(var0.getUniqueId())) {
            return KOTHCommand.koth;
        } else {
            return KOTHCommand.koth == null
                            || !KOTHCommand.koth
                                            .getTeam1()
                                            .getMembers()
                                            .contains(var0.getUniqueId())
                                    && !KOTHCommand.koth
                                            .getTeam2()
                                            .getMembers()
                                            .contains(var0.getUniqueId())
                    ? null
                    : KOTHCommand.koth;
        }
    }

    static List<PvPEvent> getCurrentPvPEvents() {
        ArrayList var0 = new ArrayList();
        if (LMSCommand.lms != null && LMSCommand.lms.hasStarted()) {
            var0.add(LMSCommand.lms);
        }
        if (JuggernautCommand.juggernaut != null && JuggernautCommand.juggernaut.hasStarted()) {
            var0.add(JuggernautCommand.juggernaut);
        }
        if (BracketsCommand.brackets != null && BracketsCommand.brackets.hasStarted()) {
            var0.add(BracketsCommand.brackets);
        }
        if (KOTHCommand.koth != null && KOTHCommand.koth.hasStarted()) {
            var0.add(KOTHCommand.koth);
        }
        if (SumoCommand.sumo != null && SumoCommand.sumo.hasStarted()) {
            var0.add(SumoCommand.sumo);
        }
        return var0;
    }

    long getStartTime();

    default long getPhaseDuration() {
        return System.currentTimeMillis() - this.getStartTime();
    }

    int getPlayersLeft();

    int getTotalPlayers();

    PvPEvent.EventWinner getType();

    enum EventWinner {
        xR("Brackets"),
        xS("Sumo"),
        xT("KOTH"),
        xU("LMS"),
        xV("Juggernaut");

        private final String displayName;

        EventWinner(String var3) {
            this.displayName = var3;
        }

        public String getDisplayName() {
            return this.displayName;
        }
    }
}
