package ga.strikepractice.packetlistener.listener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class PacketListenerManager {

    public static List<PacketListener> listeners = new CopyOnWriteArrayList<>();

    public static void register(PacketListener var0) {
        listeners.add(var0);
    }

    public static void unregister(PacketListener var0) {
        listeners.remove(var0);
    }
}
