package ga.strikepractice.utils;

import kotlin.jvm.functions.Function0;

import org.bukkit.Bukkit;

public final class SPDebugger {
    public static final SPDebugger.Companion Companion = new SPDebugger.Companion();
    private static boolean DEBUG;
    private static boolean TRACE;

    public static final boolean getDEBUG() {
        return Companion.getDEBUG();
    }

    public static final void setDEBUG(boolean var0) {
        Companion.setDEBUG(var0);
    }

    public static final boolean getTRACE() {
        return Companion.getTRACE();
    }

    public static final void setTRACE(boolean var0) {
        Companion.setTRACE(var0);
    }

    public static final void debug(Function0<String> var0) {
        Companion.debug(var0);
    }

    public static final void trace(Function0<String> var0) {
        Companion.trace(var0);
    }

    public static final void trace(String var0) {
        Companion.trace(var0);
    }

    public static final void debug(String var0) {
        Companion.debug(var0);
    }

    public static final void stacktrace() {
        Companion.stacktrace();
    }

    public static final class Companion {
        private Companion() {}

        public final boolean getDEBUG() {
            return SPDebugger.DEBUG;
        }

        public final void setDEBUG(boolean var1) {
            SPDebugger.DEBUG = var1;
        }

        public final boolean getTRACE() {
            return SPDebugger.TRACE;
        }

        public final void setTRACE(boolean var1) {
            SPDebugger.TRACE = var1;
        }

        public final void debug(Function0<String> message) {
            if (this.getDEBUG()) {
                Bukkit.getLogger().info("[SP DEBUG] " + (String) message.invoke());
            }
        }

        public final void trace(Function0<String> message) {
            if (this.getTRACE()) {
                Bukkit.getLogger().info("[SP TRACE] " + (String) message.invoke());
            }
        }

        public final void trace(String message) {
            SPDebugger.Companion var2 = this;
            SPDebugger.trace(message);
        }

        public final void debug(String message) {
            SPDebugger.Companion var2 = this;
            SPDebugger.debug(message);
        }

        public final void stacktrace() {
            try {
                throw new RuntimeException(
                        "Debug stacktrace. THIS IS NOT A REAL ERROR - DO NOT REPORT UNLESS DEBUGGING OTHER ISSUES:");
            } catch (Exception var2) {
                var2.printStackTrace();
            }
        }
    }
}
