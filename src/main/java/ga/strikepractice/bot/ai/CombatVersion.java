package ga.strikepractice.bot.ai;

import ga.strikepractice.bot.ai.legacy.LegacyTrait;
import ga.strikepractice.bot.ai.modern.ModernTrait;
import ga.strikepractice.utils.VersionUtil;

public enum CombatVersion {
    dX(LegacyTrait.class), dY(ModernTrait.class);

    private final Class<? extends AITrait> traitClass;

    CombatVersion(Class<? extends AITrait> traitClass) {
        this.traitClass = traitClass;
    }

    public static CombatVersion current() {
        return VersionUtil.isBelow(1, 9, 0) ? dX : dY;
    }

    public Class<? extends AITrait> getTraitClass() {
        return this.traitClass;
    }
}
