package br.com.cobrinha;

enum ArenaMap implements GameOption {
    CLASSIC("classic", "Arena clássica", 0, 0xff132520, 0xff223a33, 0xff78a991),
    VOLCANO("volcano", "Vulcão", 10, 0xff2b1919, 0xff613029, 0xffffa66c),
    GLACIER("glacier", "Geleira", 15, 0xff14283b, 0xff304e69, 0xff95deff),
    GARDEN("garden", "Jardim", 20, 0xff202b1e, 0xff404e29, 0xffbbdb88),
    CIRCUIT("circuit", "Circuito neon", 25, 0xff201d39, 0xff443675, 0xffc69bff),
    COSMOS("cosmos", "Cosmos", 50, 0xff181b35, 0xff3e356a, 0xffc5acf6);

    final String id;
    final String name;
    final int record, floor, frame, accent;

    ArenaMap(String id, String name, int record, int floor, int frame, int accent) {
        this.id = id;
        this.name = name;
        this.record = record;
        this.floor = floor;
        this.frame = frame;
        this.accent = accent;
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
