package ga.strikepractice.packetlistener;

import org.bukkit.entity.Player;

public class PacketEvent {
    private final Player player;
    private boolean cancelled;
    private Object packet;

    public PacketEvent(Player player, Object packet) {
        this.player = player;
        this.packet = packet;
    }

    public Object getPacket() {
        return this.packet;
    }

    public void setPacket(Object packet) {
        this.packet = packet;
    }

    public Player getPlayer() {
        return this.player;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public PacketType getType() {
        PacketType packetType = null;
        for (PacketType currentPacketType : PacketType.values()) {
            if (currentPacketType.getName().equals(this.getPacket().getClass().getSimpleName())) {
                packetType = currentPacketType;
            }
        }
        return packetType;
    }
}
