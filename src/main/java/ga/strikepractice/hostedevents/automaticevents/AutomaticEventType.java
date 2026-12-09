package ga.strikepractice.hostedevents.automaticevents;

public enum AutomaticEventType {
    yk,
    yl,
    ym,
    yn,
    yo;

    public static AutomaticEventType fromString(String var0) {
        String var1 = var0.toLowerCase().replace(" ", "").replace("_", "").replace("-", "");
        if (var1.equals("lms") || var1.equals("lastmanstanding")) {
            return ym;
        } else if (var1.equals("koth") || var1.equals("kingofthehill")) {
            return yl;
        } else if (var1.equals("juggernaut")) {
            return yn;
        } else if (var1.equals("brackets") || var1.equals("1v1tournament")) {
            return yk;
        } else {
            return !var1.equals("sumo") && !var1.equals("sumoevent") ? null : yo;
        }
    }

    @Override
    public String toString() {
        if (!this.equals(yl) && !this.equals(ym)) {
            String var1 = super.toString().toLowerCase();
            return Character.toUpperCase(var1.charAt(0)) + var1.substring(1);
        } else {
            return super.toString();
        }
    }
}
