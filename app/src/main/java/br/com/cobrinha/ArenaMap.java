package br.com.cobrinha;

enum ArenaMap implements GameOption {
    CLASSIC("classic", "Arena clássica", 0, 0xff132520, 0xff223a33, 0xff78a991,
            4, 4, 1, 1, 13, 4, 1, 1, 4, 13, 1, 1, 13, 13, 1, 1),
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
    final int openCells;
    private final boolean[] obstacles = new boolean[SnakeGame.CAPACITY];

    // Each rectangle is specified as column, row, width, height.
    ArenaMap(String id, String name, int record, int floor, int frame, int accent,
             int... rectangles) {
        this.id = id;
        this.name = name;
        this.record = record;
        this.floor = floor;
        this.frame = frame;
        this.accent = accent;
        int free = SnakeGame.CAPACITY;
        for (int i = 0; i < rectangles.length; i += 4) {
            for (int y = rectangles[i + 1]; y < rectangles[i + 1] + rectangles[i + 3]; y++) {
                for (int x = rectangles[i]; x < rectangles[i] + rectangles[i + 2]; x++) {
                    int cell = x + y * SnakeGame.SIZE;
                    if (!obstacles[cell]) {
                        obstacles[cell] = true;
                        free--;
                    }
                }
            }
        }
        openCells = free;
    }

    boolean blocked(int cell) { return obstacles[cell]; }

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
