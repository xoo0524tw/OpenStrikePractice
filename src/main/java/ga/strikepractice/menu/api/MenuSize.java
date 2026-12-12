package ga.strikepractice.menu.api;

public enum MenuSize {
    ONE_ROW(9, 1), TWO_ROWS(18, 2), THREE_ROWS(27, 3), FOUR_ROWS(36, 4), FIVE_ROWS(45, 5), SIX_ROWS(54, 6);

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
        return valueOf(text);
    }
}
