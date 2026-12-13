package ga.strikepractice.utils;

import kotlin.jvm.functions.Function0;

import org.bukkit.Bukkit;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class SPDebugger {
    public static final SPDebugger.Companion Companion = new SPDebugger.Companion();
    private static boolean DEBUG;
    private static boolean TRACE;

    public static final boolean getDEBUG() {
        return Companion.getDEBUG();
    }

    public static final void setDEBUG(boolean debug) {
        Companion.setDEBUG(debug);
    }

    public static final boolean getTRACE() {
        return Companion.getTRACE();
    }

    public static final void setTRACE(boolean trace) {
        Companion.setTRACE(trace);
    }

    public static final void debug(Function0<String> messageSupplier) {
        Companion.debug(messageSupplier);
    }

    public static final void trace(Function0<String> messageSupplier) {
        Companion.trace(messageSupplier);
    }

    public static final void trace(String message) {
        Companion.trace(message);
    }

    public static final void debug(String message) {
        Companion.debug(message);
    }

    public static final void stacktrace() {
        Companion.stacktrace();
    }

    public static final class Companion {
        private Companion() {}

        public final boolean getDEBUG() {
            return SPDebugger.DEBUG;
        }

        public final void setDEBUG(boolean debug) {
            SPDebugger.DEBUG = debug;
        }

        public final boolean getTRACE() {
            return SPDebugger.TRACE;
        }

        public final void setTRACE(boolean trace) {
            SPDebugger.TRACE = trace;
        }

        public final void debug(Function0<String> message) {
            checkNotNullParameter(message, "message");
            if (this.getDEBUG()) {
                Bukkit.getLogger().info("[SP DEBUG] " + message.invoke());
            }
        }

        public final void trace(Function0<String> message) {
            checkNotNullParameter(message, "message");
            if (this.getTRACE()) {
                Bukkit.getLogger().info("[SP TRACE] " + message.invoke());
            }
        }

        public final void trace(String message) {
            checkNotNullParameter(message, "message");
            if (this.getTRACE()) {
                Bukkit.getLogger().info("[SP TRACE] " + message);
            }
        }

        public final void debug(String message) {
            checkNotNullParameter(message, "message");
            if (this.getDEBUG()) {
                Bukkit.getLogger().info("[SP DEBUG] " + message);
            }
        }

        public final void stacktrace() {
            try {
                throw new RuntimeException(
                        "Debug stacktrace. THIS IS NOT A REAL ERROR - DO NOT REPORT UNLESS DEBUGGING OTHER ISSUES:");
            } catch (Exception failure) {
                failure.printStackTrace();
            }
        }
    }
}
