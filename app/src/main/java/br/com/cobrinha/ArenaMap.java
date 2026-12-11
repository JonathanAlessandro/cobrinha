package br.com.cobrinha;

enum ArenaMap implements GameOption {
    CLASSIC("classic", "Arena clássica", 0, 0xff132520, 0xff223a33, 0xff78a991),
    VOLCANO("volcano", "Vulcão", 10, 0xff2b1919, 0xff613029, 0xffffa66c,
            3, 4, 3, 1, 12, 4, 3, 1, 4, 12, 1, 3, 13, 12, 1, 3),
    GLACIER("glacier", "Geleira", 15, 0xff14283b, 0xff304e69, 0xff95deff,
            4, 3, 1, 5, 13, 3, 1, 5, 4, 11, 1, 5, 13, 11, 1, 5),
    GARDEN("garden", "Jardim", 20, 0xff202b1e, 0xff404e29, 0xffbbdb88,
            3, 3, 5, 1, 7, 4, 1, 3, 10, 5, 5, 1, 10, 2, 1, 3,
            3, 12, 5, 1, 7, 13, 1, 3, 10, 14, 5, 1, 10, 11, 1, 3),
    CIRCUIT("circuit", "Circuito neon", 25, 0xff201d39, 0xff443675, 0xffc69bff,
            3, 1, 1, 7, 8, 2, 1, 6, 13, 1, 1, 7,
            4, 10, 1, 7, 9, 10, 1, 6, 14, 10, 1, 7),
    COSMOS("cosmos", "Cosmos", 50, 0xff181b35, 0xff3e356a, 0xffc5acf6,
            1, 2, 11, 1, 13, 2, 4, 1, 0, 5, 4, 1, 5, 5, 10, 1,
            2, 11, 10, 1, 13, 11, 5, 1, 1, 14, 4, 1, 6, 14, 11, 1);

    final String id;
    final String name;
    final int record, floor, frame, accent;
    private final boolean[] square = new boolean[SnakeGame.SIZE * SnakeGame.SIZE];
    private final boolean[] rectangle = new boolean[SnakeGame.CAPACITY];
    private final int squareOpenCells, rectangleOpenCells;

    // Each rectangle is specified as column, row, width, height.
    ArenaMap(String id, String name, int record, int floor, int frame, int accent,
             int... rectangles) {
        this.id = id;
        this.name = name;
        this.record = record;
        this.floor = floor;
        this.frame = frame;
        this.accent = accent;
        for (int i = 0; i < rectangles.length; i += 4) {
            int x = rectangles[i], y = rectangles[i + 1];
            int width = rectangles[i + 2], height = rectangles[i + 3];
            mark(square, x, y, width, height);
            mark(rectangle, x, y + (y < 9 ? 2 : 8), width, height);
        }
        if (record >= 25) {
            mark(rectangle, 3, 11, 5, 1);
            mark(rectangle, 10, 17, 5, 1);
        }
        if (record >= 50) {
            mark(rectangle, 9, 11, 8, 1);
            mark(rectangle, 1, 17, 8, 1);
        }
        squareOpenCells = countFree(square);
        rectangleOpenCells = countFree(rectangle);
    }

    private static void mark(boolean[] grid, int x, int y, int width, int height) {
        for (int row = y; row < y + height; row++) {
            for (int column = x; column < x + width; column++) {
                grid[column + row * SnakeGame.SIZE] = true;
            }
        }
    }

    private static int countFree(boolean[] grid) {
        int free = 0;
        for (boolean blocked : grid) if (!blocked) free++;
        return free;
    }

    boolean blocked(int cell, int rows) {
        return (rows == SnakeGame.ROWS ? rectangle : square)[cell];
    }

    int openCells(int rows) {
        return rows == SnakeGame.ROWS ? rectangleOpenCells : squareOpenCells;
    }

    @Override public String title() { return name; }
    @Override public int requiredRecord() { return record; }
    @Override public int menuColor() { return accent; }

    static ArenaMap fromId(String id) {
        for (ArenaMap map : values()) {
            if (map.id.equals(id)) return map;
        }
        return CLASSIC;
    }
}
