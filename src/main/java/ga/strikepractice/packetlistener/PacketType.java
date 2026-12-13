package ga.strikepractice.packetlistener;

public enum PacketType {
    PLAY_IN_UPDATE_SIGN("PacketPlayInUpdateSign"),
    PLAY_IN_CLIENT_COMMAND("PacketPlayInClientCommand"),
    PLAY_IN_CLOSE_WINDOW("PacketPlayInCloseWindow"),
    PLAY_IN_FLYING("PacketPlayInFlying"),
    PLAY_IN_LOOK("PacketPlayInLook"),
    PLAY_IN_POSITION("PacketPlayInPosition"),
    PLAY_IN_POSITION_LOOK("PacketPlayInPositionLook"),
    PLAY_IN_USE_ENTITY("PacketPlayInUseEntity"),
    PLAY_OUT_BLOCK_PLACE("PacketPlayOutBlockPlace");

    // Keep field references from plugins compiled against earlier builds.
    @Deprecated
    public static final PacketType aiD = PLAY_IN_UPDATE_SIGN;
    @Deprecated
    public static final PacketType aiE = PLAY_IN_CLIENT_COMMAND;
    @Deprecated
    public static final PacketType aiF = PLAY_IN_CLOSE_WINDOW;
    @Deprecated
    public static final PacketType aiG = PLAY_IN_FLYING;
    @Deprecated
    public static final PacketType aiH = PLAY_IN_LOOK;
    @Deprecated
    public static final PacketType aiI = PLAY_IN_POSITION;
    @Deprecated
    public static final PacketType aiJ = PLAY_IN_POSITION_LOOK;
    @Deprecated
    public static final PacketType aiK = PLAY_IN_USE_ENTITY;
    @Deprecated
    public static final PacketType aiL = PLAY_OUT_BLOCK_PLACE;

    private final String name;

    PacketType(String name) {
        this.name = name;
    }

    public String getName() {
        return this.name;
    }

    public boolean isOutgoing() {
        return this.getName().startsWith("PacketPlayOut");
    }

    public boolean isIncoming() {
        return this.getName().startsWith("PacketPlayIn");
    }
}
