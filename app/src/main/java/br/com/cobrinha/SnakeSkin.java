package br.com.cobrinha;

enum SnakeSkin implements GameOption {
    CLASSIC("classic", "Clássica", 0, 0xffc7fa77, 0xff8ac458, 0xff426b37, 0xffe8ffb3),
    FIRE("fire", "Fogo", 10, 0xffffcc57, 0xfff26738, 0xff993d2f, 0xffffe3a3),
    ICE("ice", "Gelo", 15, 0xffc3faff, 0xff78ceef, 0xff356eaa, 0xfff0ffff),
    DOTS("dots", "Bolinhas", 20, 0xffffc8eb, 0xffce8cef, 0xff6e459b, 0xff67318c),
    NEON("neon", "Neon", 25, 0xff83ffe9, 0xff56dbc8, 0xff196d70, 0xff14323b),
    RAINBOW("rainbow", "Arco-íris", 50, 0xffff8098, 0xffff8098, 0xff704462, 0xffffefd8);

    private static final int[] RAINBOW_COLORS = {
        0xffff8098, 0xffffb471, 0xfff6e981, 0xffa9ee86, 0xff80e6ee, 0xff98aaff, 0xffd89dfa
    };

    final String id, title;
    final int record, head, body, side, accent;

    SnakeSkin(String id, String title, int record, int head, int body, int side, int accent) {
        this.id = id;
        this.title = title;
        this.record = record;
        this.head = head;
        this.body = body;
        this.side = side;
        this.accent = accent;
    }

    @Override public String title() { return title; }
    @Override public int requiredRecord() { return record; }
    @Override public int menuColor() { return head; }

    int surface(int segment) {
        if (this == RAINBOW) return RAINBOW_COLORS[segment % RAINBOW_COLORS.length];
        return segment == 0 ? head : body;
    }

    static SnakeSkin fromId(String id) {
        for (SnakeSkin skin : values()) {
            if (skin.id.equals(id)) return skin;
        }
        return CLASSIC;
    }
}
