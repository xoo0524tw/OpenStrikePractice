package ga.strikepractice.packetlistener.listener;

import ga.strikepractice.packetlistener.PacketEvent;

public abstract class PacketListener {

    public PacketListener() {
        PacketListenerManager.register(this);
    }

    public abstract void onPacketOut(PacketEvent var1);

    public abstract void onPacketIn(PacketEvent var1);

    public void unregister() {
        PacketListenerManager.unregister(this);
    }
}
