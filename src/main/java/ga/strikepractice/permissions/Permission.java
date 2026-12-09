package ga.strikepractice.permissions;

public enum Permission {
    STAFF("staff"),
    ADMIN("admin"),
    COOLDOWN_BYPASS("cooldownbypass"),
    BRACKETS_HOST("brackets.host"),
    HOSTEVENT_BRACKETS("hostevent.brackets"),
    SUMO_HOST("sumo.host"),
    HOSTEVENT_SUMO("hostevent.sumo"),
    JUGGERNAUT_HOST("juggernaut.host"),
    HOSTEVENT_JUGGERNAUT("hostevent.juggernaut"),
    LMS_HOST("lms.host"),
    HOSTEVENT_LMS("hostevent.lms"),
    KOTH_HOST("koth.host"),
    HOSTEVENT_KOTH("hostevent.koth"),
    PUBLIC_PARTY("publicparty"),
    PARTY_LIMIT("partylimit"),
    CUSTOM_KIT("customkit"),
    CUSTOM_KIT_ARMOR("customkit.armor"),
    CUSTOM_KIT_COMBO("customkit.combo"),
    CUSTOM_KIT_HORSE("customkit.horse"),
    CUSTOM_KIT_BUILD("customkit.build"),
    CUSTOM_KIT_BOW("customkit.bow"),
    UPDATE("update"),
    PARTY_PLAYBACK("partyplayback"),
    PARTY_BOTS("partybots"),
    PLAYBACK("playback"),
    HOSTEVENT_ANYKIT("hostevent.anykit"),
    PREMIUM_QUEUE("premiumqueue"),
    OPEN_PARTY("openparty"),
    MAP_SELECTOR("mapselector"),
    QUEUE_BYPASS("queuebypass");

    private final String node;
    private final String fullPermission;

    Permission(String var3) {
        this.node = var3;
        this.fullPermission = "strikepractice." + var3;
    }

    public String getNode() {
        return this.node;
    }

    @Override
    public String toString() {
        return this.fullPermission;
    }
}
