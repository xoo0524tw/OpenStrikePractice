package ga.strikepractice.permissions;

public enum Permission {
    STAFF("staff"),
    ADMIN("admin"),
    COOLDOWN_BYPASS("cooldownbypass"),
    BRACKETS_HOST("brackets.host"),
    AUTOMATIC_BRACKETS("hostevent.brackets"),
    SUMO_HOST("sumo.host"),
    AUTOMATIC_SUMO("hostevent.sumo"),
    JUGGERNAUT_HOST("juggernaut.host"),
    AUTOMATIC_JUGGERNUT("hostevent.juggernaut"),
    LMS_HOST("lms.host"),
    AUTOMATIC_LMS("hostevent.lms"),
    KOTH_HOST("koth.host"),
    AUTOMATIC_KOTH("hostevent.koth"),
    PUBLIC_PARTY("publicparty"),
    PARTY_LIMIT_BYPASS("partylimit"),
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
    HOST_EVENT_KIT("hostevent.anykit"),
    PREMIUM_QUEUE("premiumqueue"),
    OPEN_PARTY("openparty"),
    MAP_SELECTOR("mapselector"),
    BYPASS_REQUIRED_KILLS("queuebypass");

    // Keep field references from plugins compiled against earlier builds.
    @Deprecated
    public static final Permission HOSTEVENT_BRACKETS = AUTOMATIC_BRACKETS;
    @Deprecated
    public static final Permission HOSTEVENT_SUMO = AUTOMATIC_SUMO;
    @Deprecated
    public static final Permission HOSTEVENT_JUGGERNAUT = AUTOMATIC_JUGGERNUT;
    @Deprecated
    public static final Permission HOSTEVENT_LMS = AUTOMATIC_LMS;
    @Deprecated
    public static final Permission HOSTEVENT_KOTH = AUTOMATIC_KOTH;
    @Deprecated
    public static final Permission PARTY_LIMIT = PARTY_LIMIT_BYPASS;
    @Deprecated
    public static final Permission HOSTEVENT_ANYKIT = HOST_EVENT_KIT;
    @Deprecated
    public static final Permission QUEUE_BYPASS = BYPASS_REQUIRED_KILLS;

    private final String node;
    private final String fullPermission;

    Permission(String node) {
        this.node = node;
        this.fullPermission = "strikepractice." + node;
    }

    public String getNode() {
        return this.node;
    }

    @Override
    public String toString() {
        return this.fullPermission;
    }
}
