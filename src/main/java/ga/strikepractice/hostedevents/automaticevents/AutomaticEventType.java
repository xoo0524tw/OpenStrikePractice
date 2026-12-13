package ga.strikepractice.hostedevents.automaticevents;

public enum AutomaticEventType {
    BRACKETS,
    KOTH,
    LMS,
    JUGGERNAUT,
    SUMO;

    // Keep field references from plugins compiled against earlier builds.
    @Deprecated
    public static final AutomaticEventType yk = BRACKETS;
    @Deprecated
    public static final AutomaticEventType yl = KOTH;
    @Deprecated
    public static final AutomaticEventType ym = LMS;
    @Deprecated
    public static final AutomaticEventType yn = JUGGERNAUT;
    @Deprecated
    public static final AutomaticEventType yo = SUMO;

    public static AutomaticEventType fromString(String serialized) {
        String normalizedName = serialized.toLowerCase().replace(" ", "").replace("_", "").replace("-", "");
        if (normalizedName.equals("lms") || normalizedName.equals("lastmanstanding")) {
            return LMS;
        }
        if (normalizedName.equals("koth") || normalizedName.equals("kingofthehill")) {
            return KOTH;
        }
        if (normalizedName.equals("juggernaut")) {
            return JUGGERNAUT;
        }
        if (normalizedName.equals("brackets") || normalizedName.equals("1v1tournament")) {
            return BRACKETS;
        }
        return !normalizedName.equals("sumo") && !normalizedName.equals("sumoevent") ? null : SUMO;
    }

    @Override
    public String toString() {
        if (this == KOTH || this == LMS) {
            return super.toString();
        }

        String lowerCase = super.toString().toLowerCase();
        return Character.toUpperCase(lowerCase.charAt(0)) + lowerCase.substring(1);
    }
}
