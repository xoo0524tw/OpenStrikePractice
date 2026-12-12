package ga.strikepractice.packetlistener;

public enum PacketType {
    aiD("PacketPlayInUpdateSign"), aiE("PacketPlayInClientCommand"), aiF("PacketPlayInCloseWindow"),
            aiG("PacketPlayInFlying"), aiH("PacketPlayInLook"), aiI("PacketPlayInPosition"),
            aiJ("PacketPlayInPositionLook"), aiK("PacketPlayInUseEntity"), aiL("PacketPlayOutBlockPlace");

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
