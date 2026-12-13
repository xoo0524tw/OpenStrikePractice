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

    static boolean isInEvent(Player player) {
        if (LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers().contains(player.getName())) {
            return true;
        }
        if (player.hasMetadata("ToppeBattlesLmsWaiting")) {
            return true;
        }
        if (player.hasMetadata("StrikePracticeJuggernaut")) {
            return true;
        }
        if (JuggernautCommand.juggernaut != null && JuggernautCommand.juggernaut.getJuggernautName() != null
                && JuggernautCommand.juggernaut.getJuggernautName().equalsIgnoreCase(player.getName())) {
            return true;
        }
        if (BracketsCommand.brackets != null
                && BracketsCommand.brackets.getPlayers().containsKey(player.getName())) {
            return true;
        }
        if (SumoCommand.sumo != null && SumoCommand.sumo.getPlayers().containsKey(player.getName())) {
            return true;
        }
        return KOTHCommand.joined.contains(player.getUniqueId()) ? true : KOTHCommand.koth != null
                && (KOTHCommand.koth.getTeam1().getMembers().contains(player.getUniqueId())
                || KOTHCommand.koth.getTeam2().getMembers().contains(player.getUniqueId()));
    }

    static String getEventString(Player player) {
        if (LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers().contains(player.getName())) {
            return "lms (alive)";
        }
        if (player.hasMetadata("ToppeBattlesLmsWaiting")) {
            return "lms (waiting)";
        }
        if (player.hasMetadata("StrikePracticeJuggernaut")) {
            return "juggernaut (joined)";
        }
        if (JuggernautCommand.juggernaut != null && JuggernautCommand.juggernaut.getJuggernautName() != null
                && JuggernautCommand.juggernaut.getJuggernautName().equalsIgnoreCase(player.getName())) {
            return "juggernaut (the juggernaut)";
        }
        if (BracketsCommand.brackets != null
                && BracketsCommand.brackets.getPlayers().containsKey(player.getName())) {
            return "brackets";
        }
        if (SumoCommand.sumo != null && SumoCommand.sumo.getPlayers().containsKey(player.getName())) {
            return "sumo";
        }
        if (KOTHCommand.joined.contains(player.getUniqueId())) {
            return "koth (waiting)";
        }
        return KOTHCommand.koth == null || !KOTHCommand.koth.getTeam1().getMembers().contains(player.getUniqueId())
                && !KOTHCommand.koth.getTeam2().getMembers()
                .contains(player.getUniqueId()) ? "not in event" : "koth";
    }

    static PvPEvent getEvent(Player player) {
        if (LMSCommand.lms != null && LMSCommand.lms.getAlivePlayers().contains(player.getName())) {
            return LMSCommand.lms;
        }
        if (JuggernautCommand.juggernaut != null && player.hasMetadata("StrikePracticeJuggernaut")) {
            return JuggernautCommand.juggernaut;
        }
        if (JuggernautCommand.juggernaut != null && JuggernautCommand.juggernaut.getJuggernautName() != null
                && JuggernautCommand.juggernaut.getJuggernautName().equals(player.getName())) {
            return JuggernautCommand.juggernaut;
        }
        if (BracketsCommand.brackets != null
                && BracketsCommand.brackets.getPlayers().containsKey(player.getName())) {
            return BracketsCommand.brackets;
        }
        if (SumoCommand.sumo != null && SumoCommand.sumo.getPlayers().containsKey(player.getName())) {
            return SumoCommand.sumo;
        }
        if (KOTHCommand.joined.contains(player.getUniqueId())) {
            return KOTHCommand.koth;
        }
        return KOTHCommand.koth == null || !KOTHCommand.koth.getTeam1().getMembers().contains(player.getUniqueId())
                && !KOTHCommand.koth.getTeam2().getMembers()
                .contains(player.getUniqueId()) ? null : KOTHCommand.koth;
    }

    static List<PvPEvent> getCurrentPvPEvents() {
        ArrayList<PvPEvent> activeEvents = new ArrayList<>();
        if (LMSCommand.lms != null && LMSCommand.lms.hasStarted()) {
            activeEvents.add(LMSCommand.lms);
        }
        if (JuggernautCommand.juggernaut != null && JuggernautCommand.juggernaut.hasStarted()) {
            activeEvents.add(JuggernautCommand.juggernaut);
        }
        if (BracketsCommand.brackets != null && BracketsCommand.brackets.hasStarted()) {
            activeEvents.add(BracketsCommand.brackets);
        }
        if (KOTHCommand.koth != null && KOTHCommand.koth.hasStarted()) {
            activeEvents.add(KOTHCommand.koth);
        }
        if (SumoCommand.sumo != null && SumoCommand.sumo.hasStarted()) {
            activeEvents.add(SumoCommand.sumo);
        }
        return activeEvents;
    }

    long getStartTime();

    default long getPhaseDuration() {
        return System.currentTimeMillis() - this.getStartTime();
    }

    int getPlayersLeft();

    int getTotalPlayers();

    PvPEvent.EventWinner getType();

    enum EventWinner {
        BRACKETS("Brackets"),
        SUMO("Sumo"),
        KOTH("KOTH"),
        LMS("LMS"),
        JUGGERNAUT("Juggernaut");

        private final String displayName;

        EventWinner(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return this.displayName;
        }
    }
}
