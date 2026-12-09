package ga.strikepractice.update;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;

import kotlin.collections.CollectionsKt;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

public final class JoinMessages {
    public static final JoinMessages.Companion Companion = new JoinMessages.Companion();
    private static final Map<String, JoinMessages.MessageType> messages = new ConcurrentHashMap<>();

    public static final Map<String, JoinMessages.MessageType> getMessages() {
        return Companion.getMessages();
    }

    public static final void broadcastToOnlineAdmins() {
        Companion.broadcastToOnlineAdmins();
    }

    public static final class Companion {
        private Companion() {}

        public final Map<String, JoinMessages.MessageType> getMessages() {
            return JoinMessages.messages;
        }

        public final void broadcastToOnlineAdmins() {
            Collection var10000 = Bukkit.getOnlinePlayers();
            Iterable var1 = var10000;
            for (Object var4 : var1) {
                Player var5 = (Player) var4;
                JoinMessages.Companion var7 = JoinMessages.Companion;
                var7.sendToPlayer(var5);
            }
        }

        public final void sendToPlayer(Player p) {
            if (p.isOp()
                    || PermissionsManager.hasPermission((CommandSender) p, Permission.UPDATE)) {
                Map var2 = this.getMessages();
                for (Entry var5 : (Iterable<Entry>) (var2.entrySet())) {
                    Entry var6 = var5;
                    JoinMessages.MessageType[] var8 =
                            new JoinMessages.MessageType[] {
                                JoinMessages.MessageType.UPDATE_AVAILABLE,
                                JoinMessages.MessageType.CHANGELOG
                            };
                    if (CollectionsKt.listOf(var8).contains(var6.getValue())) {
                        Boolean var10000 =
                                StrikePractice.getInstance()
                                        .getConfiguration()
                                        .getBoolean("notify-updates");
                        if (!var10000) {
                            continue;
                        }
                    }
                    p.sendMessage((String) var6.getKey());
                    if (var6.getValue() == JoinMessages.MessageType.ONE_TIME) {
                        JoinMessages.Companion.getMessages().remove(var6.getKey());
                    }
                }
            }
        }
    }

    public enum MessageType {
        UPDATE_AVAILABLE,
        CHANGELOG,
        WARNING,
        ONE_TIME
    }
}
