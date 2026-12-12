package ga.strikepractice.packetlistener.listener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class PacketListenerManager {
    public static List<PacketListener> listeners = new CopyOnWriteArrayList<>();

    public static void register(PacketListener packetListener) {
        listeners.add(packetListener);
    }

    public static void unregister(PacketListener packetListener) {
        listeners.remove(packetListener);
    }
}
