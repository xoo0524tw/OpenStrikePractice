package ga.strikepractice.nms;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.placeholders.PlaceholderAPIManager;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.signgui.SignUpdate;

import kotlin.Lazy;
import kotlin.LazyKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.internal.Intrinsics;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public final class CompatibilityModeNMS implements NMSAccess {

    private final Lazy pingFallbackPlaceholder =
            LazyKt.lazy(
                    () -> {
                        String var10000 =
                                StrikePractice.getInstance()
                                        .getConfiguration()
                                        .getString("ping-fallback-placeholder");
                        return var10000 != null ? var10000 : "%player_ping%";
                    });

    private final Lazy getPingMethod =
            LazyKt.lazy(
                    (Function0)
                            (new Function0<Method>() {

                                public final Method invoke() {
                                    try {
                                        return Player.class.getMethod("getPing");
                                    } catch (Exception var2) {
                                        if (SPDebugger.Companion.getDEBUG()) {
                                            var2.printStackTrace();
                                        }
                                        Bukkit.getLogger()
                                                .warning(
                                                        "Could not use 'Player#getPing'. Defaulting to using configurable PlaceholderAPI placeholder '"
                                                                + CompatibilityModeNMS.this
                                                                        .getPingFallbackPlaceholder()
                                                                + "' (change with ping-fallback-placeholder in config.yml)");
                                        Bukkit.getLogger()
                                                .info(
                                                        "MAKE SURE PlaceholderAPI and the placeholder exists (e.g /papi ecloud download Player)");
                                        return null;
                                    }
                                }
                            }));

    private final String getPingFallbackPlaceholder() {
        Lazy var1 = this.pingFallbackPlaceholder;
        return (String) var1.getValue();
    }

    private final Method getGetPingMethod() {
        Lazy var1 = this.getPingMethod;
        return (Method) var1.getValue();
    }

    @Override
    public int getPing(Player var1) {
        try {
            Object var4;
            label20:
            {
                Method var10000 = this.getGetPingMethod();
                if (var10000 != null) {
                    var4 = var10000.invoke(var1);
                    if (var4 != null) {
                        break label20;
                    }
                }
                var4 =
                        PlaceholderAPIManager.getManager()
                                .handlePlaceHolders(var1, this.getPingFallbackPlaceholder());
            }
            Intrinsics.checkNotNull(var4, "null cannot be cast to non-null type kotlin.Int");
            return (int) (((Integer) var4).intValue() * NMSProvider.pingMultiplier);
        } catch (Exception var3) {
            if (SPDebugger.Companion.getDEBUG()) {
                var3.printStackTrace();
            }
            return 0;
        }
    }

    @Override
    public Object getChannel(Player var1) {
        return null;
    }

    @Override
    public void sendJsonMessage(Player p, String string) {
        if (Bukkit.getPlayer(p.getUniqueId()) != null) {
            Scheduler.runSync(() -> CompatibilityModeNMS.sendTellrawCommand(p, string));
        }
    }

    @Override
    public void openSignEditor(Player var1, Location var2) {}

    @Override
    public SignUpdate getSignUpdate(Object var1) {
        return null;
    }

    @Override
    public void breakBlockWithAnimation(Block var1, int var2) {}

    @Override
    public int getVersion(Player var1) {
        return 0;
    }

    @Override
    public void strikeLightning(Player var1, Location var2) {
        if (var2 != null) {
            World var10000 = var2.getWorld();
            if (var10000 != null) {
                var10000.strikeLightningEffect(var2);
            }
        }
    }

    @Override
    public String getLanguage(Player var1) {
        return null;
    }

    @Override
    public void sendKnockback(Player var1, double var2, double var4, double var6) {
        SPDebugger.debug("sendKnockback is not implemented in CompatibilityMode");
    }

    @Override
    public void clearArrows(Player var1) {}

    @Override
    public void moveEntity(Entity var1, float var2, float var3) {}

    private static final void sendTellrawCommand(Player $p, String $string) {
        SPDebugger.debug("Sending via tellraw console command (" + $p.getName() + 41);
        Bukkit.dispatchCommand(
                (CommandSender) Bukkit.getConsoleSender(),
                "tellraw " + $p.getName() + 32 + $string);
    }
}
