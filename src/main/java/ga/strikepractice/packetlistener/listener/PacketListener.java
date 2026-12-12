package ga.strikepractice.packetlistener.listener;

import ga.strikepractice.packetlistener.PacketEvent;

public abstract class PacketListener {
    public PacketListener() {
        PacketListenerManager.register(this);
    }

    public abstract void onPacketOut(PacketEvent event);

    public abstract void onPacketIn(PacketEvent event);

    public void unregister() {
        PacketListenerManager.unregister(this);
    }
}
