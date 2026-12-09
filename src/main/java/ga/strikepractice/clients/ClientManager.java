package ga.strikepractice.clients;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.SPDebugger;

import net.badlion.timers.api.Timer;
import net.badlion.timers.api.TimerApi;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class ClientManager {

    private final List<ClientManager.Client> clients = new ArrayList<>();

    public final void registerClients() {
        this.registerClient(
                new ClientManager.Client() {

                    @Override
                    public boolean isEnabled() {
                        if (!this.isConfigEnabled()) {
                            return false;
                        } else if (Bukkit.getPluginManager().getPlugin("BadlionClientTimerAPI")
                                == null) {
                            Bukkit.getLogger()
                                    .warning(
                                            "Download BadlionClientTimerAPI to support cooldowns for BAC. https://github.com/BadlionNetwork/BadlionClientTimerAPI/releases");
                            return false;
                        } else {
                            return true;
                        }
                    }

                    @Override
                    public void sendCooldown(Player var1, String var2, Material var3, long var4) {
                        TimerApi var6 = TimerApi.getInstance();
                        Timer var7 =
                                var6.createTimeTimer(
                                        new ItemStack(var3), false, var4, TimeUnit.MILLISECONDS);
                        var7.addReceiver(var1);
                    }

                    @Override
                    public String getName() {
                        return "badlion";
                    }

                    @Override
                    public void enable(StrikePractice var1) {
                        ClientManager.Client.DefaultImpls.enable(this, var1);
                    }

                    @Override
                    public boolean isConfigEnabled() {
                        return ClientManager.Client.DefaultImpls.isConfigEnabled(this);
                    }
                });
        this.registerClient(
                new ClientManager.Client() {

                    private final String lunarChannel = "Lunar-Client";

                    @Override
                    public void enable(StrikePractice var1) {
                        Messenger var2 = var1.getServer().getMessenger();
                        var2.registerOutgoingPluginChannel((Plugin) var1, this.lunarChannel);
                        var2.registerIncomingPluginChannel(
                                (Plugin) var1,
                                this.lunarChannel,
                                ClientManager.PluginMessageHandler.INSTANCE);
                    }

                    @Override
                    public void sendCooldown(Player var1, String var2, Material var3, long var4) {
                        ByteArrayOutputStream var7 = new ByteArrayOutputStream();
                        ByteArrayOutputStream var8 = var7;
                        try {
                            var8.write(3);
                            var8.write(WriterUtil.writeString(var2));
                            var8.write(WriterUtil.writeLong(var4));
                            var8.write(WriterUtil.writeInt(var3.getId()));
                            var8.close();
                        } catch (java.io.IOException var10) {
                            throw new RuntimeException(var10);
                        }
                        ByteArrayOutputStream var6 = var7;
                        var1.sendPluginMessage(
                                (Plugin) StrikePractice.getInstance(),
                                this.lunarChannel,
                                var6.toByteArray());
                    }

                    @Override
                    public String getName() {
                        return "lunar";
                    }

                    @Override
                    public boolean isEnabled() {
                        return ClientManager.Client.DefaultImpls.isEnabled(this);
                    }

                    @Override
                    public boolean isConfigEnabled() {
                        return ClientManager.Client.DefaultImpls.isConfigEnabled(this);
                    }
                });
    }

    private final void registerClient(ClientManager.Client var1) {
        if (var1.isEnabled()) {
            try {
                StrikePractice var10001 = StrikePractice.getInstance();
                var1.enable(var10001);
                this.clients.add(var1);
                Bukkit.getLogger()
                        .info("Registered client cooldowns for " + var1.getName() + "-client");
            } catch (Exception var3) {
                Bukkit.getLogger()
                        .warning(
                                "Failed to enable module for "
                                        + var1.getName()
                                        + " client cooldowns. ");
                if (SPDebugger.Companion.getDEBUG()) {
                    var3.printStackTrace();
                }
            }
        }
    }

    public final void sendCooldown(Player p, String var2, Material material, long var4) {
        Iterable var6 = this.clients;
        for (Object var9 : var6) {
            ClientManager.Client var10 = (ClientManager.Client) var9;
            try {
                var10.sendCooldown(p, var2, material, var4);
            } catch (Exception var13) {
                Bukkit.getLogger()
                        .warning(
                                "Failed to send cooldown with "
                                        + var10.getName()
                                        + " implementation. Disable it in the config if this continues.");
                var13.printStackTrace();
            }
        }
    }

    private interface Client {

        void enable(StrikePractice var1);

        void sendCooldown(Player var1, String var2, Material var3, long var4);

        String getName();

        boolean isEnabled();

        boolean isConfigEnabled();

        final class DefaultImpls {

            public static void enable(ClientManager.Client var0, StrikePractice plugin) {}

            public static boolean isEnabled(ClientManager.Client var0) {
                return var0.isConfigEnabled();
            }

            public static boolean isConfigEnabled(ClientManager.Client var0) {
                Boolean var10000 =
                        StrikePractice.getInstance()
                                .getConfiguration()
                                .getBoolean("client-cooldowns." + var0.getName());
                return var10000;
            }
        }
    }

    private static final class PluginMessageHandler implements PluginMessageListener {

        public static final ClientManager.PluginMessageHandler INSTANCE =
                new ClientManager.PluginMessageHandler();

        public void onPluginMessageReceived(String s, Player player, byte[] bytes) {}
    }
}
