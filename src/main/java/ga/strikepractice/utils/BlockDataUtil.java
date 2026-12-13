package ga.strikepractice.utils;

import kotlin.Lazy;
import java.util.Objects;
import kotlin.LazyKt;

import org.bukkit.Material;
import org.bukkit.block.Block;

import java.lang.reflect.Method;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class BlockDataUtil {
    public static final BlockDataUtil.Companion Companion = new BlockDataUtil.Companion();
    private static final Lazy<Boolean> supportedLazy = LazyKt.lazy(() -> VersionUtil.IS_13_PLUS);

    private static final Lazy<Method> getBlockDataMethodLazy = LazyKt.lazy(() -> {
        try {
            return Block.class.getMethod("getBlockData");
        } catch (NoSuchMethodException reflectionFailure) {
            throw new RuntimeException(reflectionFailure);
        }
    });

    private static final Lazy<Method> setBlockDataMethodLazy = LazyKt.lazy(() -> {
        try {
            Class[] classes = new Class[] {Class.forName("org.bukkit.block.data.BlockData")};
            return Block.class.getMethod("setBlockData", classes);
        } catch (ReflectiveOperationException reflectionFailure) {
            throw new RuntimeException(reflectionFailure);
        }
    });

    public static final Object getBlockData(Block block) {
        return Companion.getBlockData(block);
    }

    public static final void setBlockData(Block block, Object blockData) {
        Companion.setBlockData(block, blockData);
    }

    public static final class Companion {
        private Companion() {}

        private final boolean isSupported() {
            Lazy<?> supportedLazy = BlockDataUtil.supportedLazy;
            return (Boolean) supportedLazy.getValue();
        }

        private final Method getBlockDataMethod() {
            Lazy<?> getBlockDataMethodLazy = BlockDataUtil.getBlockDataMethodLazy;
            return (Method) getBlockDataMethodLazy.getValue();
        }

        private final Method setBlockDataMethod() {
            Lazy<?> setBlockDataMethodLazy = BlockDataUtil.setBlockDataMethodLazy;
            return (Method) setBlockDataMethodLazy.getValue();
        }

        public final boolean canBeWaterlogged(Block block) {
            checkNotNullParameter(block, "block");
            Material type = block.getType();
            if (type != null ? type.isBlock() : false) {
                try {
                    Object blockData = this.getBlockData(block);
                    Objects.requireNonNull(blockData);
                    Object waterloggedType = blockData;
                    Class<?> waterloggedClass = Class.forName("org.bukkit.block.data.Waterlogged");
                    boolean isInstance = waterloggedClass.isInstance(waterloggedType);
                    if (isInstance) {
                        blockData = waterloggedClass.getMethod("isWaterlogged").invoke(waterloggedType);
                        Objects.requireNonNull(blockData, "null cannot be cast to non-null type kotlin.Boolean");
                        boolean result = (Boolean) blockData;
                        boolean waterloggable = false;
                        SPDebugger.Companion.trace("currently waterlogged: " + result);
                        if (result) {
                            return false;
                        }
                        Class<?> slabClass = Class.forName("org.bukkit.block.data.type.Slab");
                        waterloggable = slabClass.isInstance(waterloggedType);
                        if (waterloggable) {
                            Enum<?> slabType = (Enum<?>) slabClass.getMethod("getType").invoke(waterloggedType);
                            SPDebugger.trace("slab type: " + slabType);
                            return slabType != null && !Objects.equals(slabType.name(), "DOUBLE");
                        }
                        return true;
                    }
                } catch (Exception failure) {
                    if (SPDebugger.Companion.getTRACE()) {
                        failure.printStackTrace();
                    }
                }
            }
            return false;
        }

        public final Object getBlockData(Block block) {
            checkNotNullParameter(block, "block");
            if (!this.isSupported()) {
                return null;
            }
            SPDebugger.Companion.trace("#getBlockData called and supported");
            try {
                Object blockData = this.getBlockDataMethod().invoke(block);
                if (SPDebugger.getTRACE()) {
                    SPDebugger.trace("got block data: " + blockData);
                }
                return blockData;
            } catch (Exception failure) {
                if (SPDebugger.Companion.getDEBUG()) {
                    failure.printStackTrace();
                }
                return null;
            }
        }

        public final void setBlockData(Block block, Object blockData) {
            checkNotNullParameter(block, "block");
            checkNotNullParameter(blockData, "blockData");
            if (!this.isSupported()) {
                return;
            }

            SPDebugger.Companion.trace("#setBlockData called and supported");
            try {
                Method method = this.setBlockDataMethod();
                Object[] arguments = new Object[] {blockData};
                method.invoke(block, arguments);
                SPDebugger.trace("set block data");
            } catch (Exception failure) {
                if (SPDebugger.Companion.getDEBUG()) {
                    failure.printStackTrace();
                }
            }
        }
    }
}
