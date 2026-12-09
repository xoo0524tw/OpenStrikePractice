package ga.strikepractice.menu.api;

public enum MenuSize {
    ONE_ROW(9, 1),
    TWO_ROWS(18, 2),
    THREE_ROWS(27, 3),
    FOUR_ROWS(36, 4),
    FIVE_ROWS(45, 5),
    SIX_ROWS(54, 6);

    private final int size;

    private final int rows;

    MenuSize(int var3, int var4) {
        this.size = var3;
        this.rows = var4;
    }

    public int getSize() {
        return this.size;
    }

    public int getRows() {
        return this.rows;
    }

    public static MenuSize parse(String var0) {
        try {
            int var1 = Integer.parseInt(var0);
            for (MenuSize var5 : values()) {
                if (var5.size == var1 || var5.rows == var1) {
                    return var5;
                }
            }
        } catch (NumberFormatException var6) {
        }
        return valueOf(var0);
    }
}
