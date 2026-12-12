package ga.strikepractice.hostedevents.automaticevents;

public enum AutomaticEventType {
    yk, yl, ym, yn, yo;

    public static AutomaticEventType fromString(String serialized) {
        String normalizedName = serialized.toLowerCase().replace(" ", "").replace("_", "").replace("-", "");
        if (normalizedName.equals("lms") || normalizedName.equals("lastmanstanding")) {
            return ym;
        }
        if (normalizedName.equals("koth") || normalizedName.equals("kingofthehill")) {
            return yl;
        }
        if (normalizedName.equals("juggernaut")) {
            return yn;
        }
        if (normalizedName.equals("brackets") || normalizedName.equals("1v1tournament")) {
            return yk;
        }
        return !normalizedName.equals("sumo") && !normalizedName.equals("sumoevent") ? null : yo;
    }

    @Override
    public String toString() {
        if (!(!this.equals(yl) && !this.equals(ym))) {
            return super.toString();
        }

        String lowerCase = super.toString().toLowerCase();
        return Character.toUpperCase(lowerCase.charAt(0)) + lowerCase.substring(1);
    }
}
