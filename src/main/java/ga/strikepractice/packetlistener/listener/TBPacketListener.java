package ga.strikepractice.packetlistener.listener;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.packetlistener.PacketEvent;
import ga.strikepractice.packetlistener.PacketType;
import ga.strikepractice.utils.signgui.SignGUI;
import ga.strikepractice.utils.signgui.SignUpdate;

import org.bukkit.entity.Player;

public class TBPacketListener extends PacketListener {
    private final StrikePractice plugin;

    public TBPacketListener(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onPacketOut(PacketEvent event) {}

    @Override
    public void onPacketIn(PacketEvent event) {
        Player player = event.getPlayer();
        PacketType packetType = event.getType();
        if (!(packetType != null && packetType.equals(PacketType.PLAY_IN_UPDATE_SIGN))) {
            return;
        }

        SignUpdate signUpdate = this.plugin.getNMSProvider().getAccess().getSignUpdate(event.getPacket());
        if (signUpdate != null && SignGUI.handleSignUpdate(player, signUpdate)) {
            event.setCancelled(true);
        }
    }
}
