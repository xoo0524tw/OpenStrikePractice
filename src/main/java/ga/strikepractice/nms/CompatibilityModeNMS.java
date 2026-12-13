package ga.strikepractice.nms;

import ga.strikepractice.StrikePractice;
import java.util.Objects;
import ga.strikepractice.placeholders.PlaceholderAPIManager;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.signgui.SignUpdate;

import kotlin.Lazy;
import kotlin.LazyKt;
import kotlin.jvm.functions.Function0;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class CompatibilityModeNMS implements NMSAccess {
    private final Lazy pingFallbackPlaceholder = LazyKt.lazy(() -> {
        String pingFallbackPlaceholder = StrikePractice.getInstance().getConfiguration()
                .getString("ping-fallback-placeholder");
        return pingFallbackPlaceholder != null ? pingFallbackPlaceholder : "%player_ping%";
    });

    private final Lazy getPingMethod = LazyKt.lazy((Function0) (new Function0<Method>() {
        public final Method invoke() {
            try {
                return Player.class.getMethod("getPing");
            } catch (Exception failure) {
                if (SPDebugger.Companion.getDEBUG()) {
                    failure.printStackTrace();
                }
                Bukkit.getLogger().warning(
                        "Could not use 'Player#getPing'. Defaulting to using configurable PlaceholderAPI placeholder '"
                        + CompatibilityModeNMS.this.getPingFallbackPlaceholder()
                        + "' (change with ping-fallback-placeholder in config.yml)");
                Bukkit.getLogger().info(
                        "MAKE SURE PlaceholderAPI and the placeholder exists (e.g /papi ecloud download Player)");
                return null;
            }
        }
    }));

    private final String getPingFallbackPlaceholder() {
        Lazy<?> pingFallbackPlaceholder = this.pingFallbackPlaceholder;
        return (String) pingFallbackPlaceholder.getValue();
    }

    private final Method getGetPingMethod() {
        Lazy<?> getPingMethod = this.getPingMethod;
        return (Method) getPingMethod.getValue();
    }

    @Override
    public int getPing(Player player) {
        try {
            Method method = this.getGetPingMethod();
            Object pingValue = method == null ? null : method.invoke(player);
            if (pingValue == null) {
                pingValue = PlaceholderAPIManager.getManager()
                        .handlePlaceHolders(player, this.getPingFallbackPlaceholder());
            }
            Objects.requireNonNull(pingValue, "null cannot be cast to non-null type kotlin.Int");
            return (int) (((Integer) pingValue).intValue() * NMSProvider.pingMultiplier);
        } catch (Exception failure) {
            if (SPDebugger.Companion.getDEBUG()) {
                failure.printStackTrace();
            }
            return 0;
        }
    }

    @Override
    public Object getChannel(Player player) {
        return null;
    }

    @Override
    public void sendJsonMessage(Player player, String jsonMessage) {
        checkNotNullParameter(player, "p");
        checkNotNullParameter(jsonMessage, "string");
        if (Bukkit.getPlayer(player.getUniqueId()) != null) {
            Scheduler.runSync(() -> CompatibilityModeNMS.sendTellrawCommand(player, jsonMessage));
        }
    }

    @Override
    public void openSignEditor(Player player, Location location) {}

    @Override
    public SignUpdate getSignUpdate(Object packet) {
        return null;
    }

    @Override
    public void breakBlockWithAnimation(Block block, int progress) {}

    @Override
    public int getVersion(Player player) {
        return 0;
    }

    @Override
    public void strikeLightning(Player player, Location location) {
        if (location != null) {
            World world = location.getWorld();
            if (world != null) {
                world.strikeLightningEffect(location);
            }
        }
    }

    @Override
    public String getLanguage(Player player) {
        return null;
    }

    @Override
    public void sendKnockback(Player player, double x, double y, double z) {
        SPDebugger.debug("sendKnockback is not implemented in CompatibilityMode");
    }

    @Override
    public void clearArrows(Player player) {}

    @Override
    public void moveEntity(Entity entity, float yaw, float pitch) {}

    private static final void sendTellrawCommand(Player player, String json) {
        checkNotNullParameter(player, "$p");
        checkNotNullParameter(json, "$string");
        SPDebugger.debug("Sending via tellraw console command (" + player.getName() + ')');
        Bukkit.dispatchCommand((CommandSender) Bukkit.getConsoleSender(), "tellraw " + player.getName() + ' ' + json);
    }
}
