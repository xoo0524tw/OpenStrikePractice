package ga.strikepractice.bot.ai;

import ga.strikepractice.bot.ai.legacy.LegacyTrait;
import ga.strikepractice.bot.ai.modern.ModernTrait;
import ga.strikepractice.utils.VersionUtil;

public enum CombatVersion {
    LEGACY(LegacyTrait.class),
    MODERN(ModernTrait.class);

    // Keep field references from plugins compiled against earlier builds.
    @Deprecated
    public static final CombatVersion dX = LEGACY;
    @Deprecated
    public static final CombatVersion dY = MODERN;

    private final Class<? extends AITrait> traitClass;

    CombatVersion(Class<? extends AITrait> traitClass) {
        this.traitClass = traitClass;
    }

    public static CombatVersion current() {
        return VersionUtil.isBelow(1, 9, 0) ? LEGACY : MODERN;
    }

    public Class<? extends AITrait> getTraitClass() {
        return this.traitClass;
    }
}
