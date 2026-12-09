package ga.strikepractice.packetlistener.listener;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.packetlistener.PacketEvent;
import ga.strikepractice.packetlistener.PacketType;
import ga.strikepractice.utils.signgui.SignGUI;
import ga.strikepractice.utils.signgui.SignUpdate;

import org.bukkit.entity.Player;

public class TBPacketListener extends PacketListener {

    private final StrikePractice plugin;

    public TBPacketListener(StrikePractice var1) {
        this.plugin = var1;
    }

    @Override
    public void onPacketOut(PacketEvent var1) {}

    @Override
    public void onPacketIn(PacketEvent var1) {
        Player var2 = var1.getPlayer();
        PacketType var3 = var1.getType();
        if (var3 != null && var3.equals(PacketType.aiD)) {
            SignUpdate var4 =
                    this.plugin.getNMSProvider().getAccess().getSignUpdate(var1.getPacket());
            if (var4 != null && SignGUI.handleSignUpdate(var2, var4)) {
                var1.setCancelled(true);
            }
        }
    }
}
