package ga.strikepractice.bot;

public enum PathfinderType {
    MINECRAFT,
    CITIZENS,
    CUSTOM;

    // Keep field references from plugins compiled against earlier builds.
    @Deprecated
    public static final PathfinderType dO = MINECRAFT;
    @Deprecated
    public static final PathfinderType dP = CITIZENS;
    @Deprecated
    public static final PathfinderType dQ = CUSTOM;
}
