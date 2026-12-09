package ga.strikepractice.packetlistener;

import org.bukkit.entity.Player;

public class PacketEvent {
    private final Player player;
    private boolean cancelled;
    private Object packet;

    public PacketEvent(Player var1, Object var2) {
        this.player = var1;
        this.packet = var2;
    }

    public Object getPacket() {
        return this.packet;
    }

    public void setPacket(Object var1) {
        this.packet = var1;
    }

    public Player getPlayer() {
        return this.player;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public void setCancelled(boolean var1) {
        this.cancelled = var1;
    }

    public PacketType getType() {
        PacketType var1 = null;
        for (PacketType var5 : PacketType.values()) {
            if (var5.getName().equals(this.getPacket().getClass().getSimpleName())) {
                var1 = var5;
            }
        }
        return var1;
    }
}
