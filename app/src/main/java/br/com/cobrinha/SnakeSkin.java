package br.com.cobrinha;

enum SnakeSkin implements GameOption {
    CLASSIC("classic", "Clássica", 0, 0xffa9e76a, 0xff75b644, 0xff324e2c, 0xff233f2a),
    FIRE("fire", "Fogo", 10, 0xffffb338, 0xffdb492c, 0xff6d232d, 0xffffdb64),
    ICE("ice", "Gelo", 15, 0xffb6efff, 0xff498cdb, 0xff294281, 0xffe7fcff),
    DOTS("dots", "Bolinhas", 20, 0xffffa3d8, 0xffcc69b7, 0xff643480, 0xff66357a),
    NEON("neon", "Neon", 25, 0xff7effef, 0xff263c58, 0xff136478, 0xff94fff2),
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
