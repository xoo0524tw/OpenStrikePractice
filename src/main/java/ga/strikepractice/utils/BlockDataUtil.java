package ga.strikepractice.utils;

import kotlin.Lazy;
import kotlin.LazyKt;
import kotlin.jvm.internal.Intrinsics;

import org.bukkit.Material;
import org.bukkit.block.Block;

import java.lang.reflect.Method;

public final class BlockDataUtil {
    public static final BlockDataUtil.Companion Companion = new BlockDataUtil.Companion();
    private static final Lazy<Boolean> supportedLazy = LazyKt.lazy(() -> VersionUtil.IS_13_PLUS);

    private static final Lazy<Method> getBlockDataMethodLazy =
            LazyKt.lazy(
                    () -> {
                        try {
                            return Block.class.getMethod("getBlockData");
                        } catch (NoSuchMethodException e) {
                            throw new RuntimeException(e);
                        }
                    });

    private static final Lazy<Method> setBlockDataMethodLazy =
            LazyKt.lazy(
                    () -> {
                        try {
                            Class[] var1 =
                                    new Class[] {Class.forName("org.bukkit.block.data.BlockData")};
                            return Block.class.getMethod("setBlockData", var1);
                        } catch (ReflectiveOperationException e) {
                            throw new RuntimeException(e);
                        }
                    });

    public static final Object getBlockData(Block var0) {
        return Companion.getBlockData(var0);
    }

    public static final void setBlockData(Block var0, Object var1) {
        Companion.setBlockData(var0, var1);
    }

    public static final class Companion {
        private Companion() {}

        private final boolean isSupported() {
            Lazy var1 = BlockDataUtil.supportedLazy;
            return (Boolean) var1.getValue();
        }

        private final Method getBlockDataMethod() {
            Lazy var1 = BlockDataUtil.getBlockDataMethodLazy;
            return (Method) var1.getValue();
        }

        private final Method setBlockDataMethod() {
            Lazy var1 = BlockDataUtil.setBlockDataMethodLazy;
            return (Method) var1.getValue();
        }

        public final boolean canBeWaterlogged(Block block) {
            Material var10000 = block.getType();
            if (var10000 != null ? var10000.isBlock() : false) {
                try {
                    Object var22 = this.getBlockData(block);
                    Intrinsics.checkNotNull(var22);
                    Object var2 = var22;
                    Class var3 = Class.forName("org.bukkit.block.data.Waterlogged");
                    boolean var4 = var3.isInstance(var2);
                    if (var4) {
                        var22 = var3.getMethod("isWaterlogged").invoke(var2);
                        Intrinsics.checkNotNull(
                                var22, "null cannot be cast to non-null type kotlin.Boolean");
                        boolean var5 = (Boolean) var22;
                        SPDebugger.Companion var6 = SPDebugger.Companion;
                        boolean var7 = false;
                        SPDebugger.trace("currently waterlogged: " + var5);
                        if (var5) {
                            return false;
                        }
                        Class var16 = Class.forName("org.bukkit.block.data.type.Slab");
                        var7 = var16.isInstance(var2);
                        if (var7) {
                            Enum var18 = (Enum) var16.getMethod("getType").invoke(var2);
                            SPDebugger.trace("slab type: " + var18);
                            return var18 != null && !Intrinsics.areEqual(var18.name(), "DOUBLE");
                        }
                        return true;
                    }
                } catch (Exception var15) {
                    if (SPDebugger.Companion.getTRACE()) {
                        var15.printStackTrace();
                    }
                }
            }
            return false;
        }

        public final Object getBlockData(Block block) {
            if (!this.isSupported()) {
                return null;
            }
            SPDebugger.Companion var2 = SPDebugger.Companion;
            boolean var3 = false;
            SPDebugger.trace("#getBlockData called and supported");
            try {
                Object var15 = this.getBlockDataMethod().invoke(block);
                var3 = (boolean) var15;
                SPDebugger.trace("got block data: " + var3);
                return var15;
            } catch (Exception var14) {
                if (SPDebugger.Companion.getDEBUG()) {
                    var14.printStackTrace();
                }
                return null;
            }
        }

        public final void setBlockData(Block block, Object blockData) {
            if (this.isSupported()) {
                SPDebugger.Companion var3 = SPDebugger.Companion;
                SPDebugger.trace("#setBlockData called and supported");
                try {
                    Method var17 = this.setBlockDataMethod();
                    Object[] var10 = new Object[] {blockData};
                    var17.invoke(block, var10);
                    SPDebugger.trace("set block data");
                } catch (Exception var9) {
                    if (SPDebugger.Companion.getDEBUG()) {
                        var9.printStackTrace();
                    }
                }
            }
        }
    }
}
