package ga.strikepractice.menu.api;

public enum MenuSize {
    SINGLE(9, 1),
    DOUBLE(18, 2),
    TRIPLE(27, 3),
    QUADRUPLE(36, 4),
    QUINTUPLE(45, 5),
    SEXTUPLE(54, 6);

    // Keep field references from plugins compiled against earlier builds.
    @Deprecated
    public static final MenuSize ONE_ROW = SINGLE;
    @Deprecated
    public static final MenuSize TWO_ROWS = DOUBLE;
    @Deprecated
    public static final MenuSize THREE_ROWS = TRIPLE;
    @Deprecated
    public static final MenuSize FOUR_ROWS = QUADRUPLE;
    @Deprecated
    public static final MenuSize FIVE_ROWS = QUINTUPLE;
    @Deprecated
    public static final MenuSize SIX_ROWS = SEXTUPLE;

    private final int size;
    private final int rows;

    MenuSize(int size, int rows) {
        this.size = size;
        this.rows = rows;
    }

    public int getSize() {
        return this.size;
    }

    public int getRows() {
        return this.rows;
    }

    public static MenuSize parse(String text) {
        try {
            int number = Integer.parseInt(text);
            for (MenuSize menuSize : values()) {
                if (menuSize.size == number || menuSize.rows == number) {
                    return menuSize;
                }
            }
        } catch (NumberFormatException ignored) {
        }
        switch (text) {
            case "ONE_ROW":
                return SINGLE;
            case "TWO_ROWS":
                return DOUBLE;
            case "THREE_ROWS":
                return TRIPLE;
            case "FOUR_ROWS":
                return QUADRUPLE;
            case "FIVE_ROWS":
                return QUINTUPLE;
            case "SIX_ROWS":
                return SEXTUPLE;
            default:
                return valueOf(text);
        }
    }
}
