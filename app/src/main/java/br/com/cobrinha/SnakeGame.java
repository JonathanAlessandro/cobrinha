package br.com.cobrinha;

import java.util.Random;

final class SnakeGame {
    static final int SIZE = 18;
    static final int ROWS = 28;
    static final int CAPACITY = SIZE * ROWS;
    static final int RIGHT = 0, DOWN = 1, LEFT = 2, UP = 3;
    static final int[] DX = {1, 0, -1, 0};
    static final int[] DY = {0, 1, 0, -1};
    private final Random random = new Random();
    private final int[] turns = new int[2];
    final int[] cells = new int[CAPACITY];
    final int[] previous = new int[CAPACITY];
    private int pending;
    private ArenaMap terrain;
    private int rows = ROWS;
    int length, food, direction, score;

    void reset(ArenaMap map) {
        terrain = map;
        rows = ROWS;
        pending = score = 0;
        direction = RIGHT;
        length = 5;
        for (int i = 0; i < length; i++) {
            cells[i] = previous[i] = 9 + SIZE * (rows / 2) - i;
        }
        food = 13 + SIZE * (rows / 2);
    }

    String snapshot() {
        String version = rows == ROWS ? "3," : terrain == null ? "1," : "2,";
        StringBuilder data = new StringBuilder(version)
                .append(direction).append(',').append(food);
        for (int i = 0; i < length; i++) data.append(',').append(cells[i]);
        return data.toString();
    }

    boolean restore(String snapshot, ArenaMap map) {
        if (snapshot == null) return false;
        String[] values = snapshot.split(",", -1);
        int count = values.length - 3;
        if (count < 5) return false;
        int savedRows;
        ArenaMap savedTerrain;
        switch (values[0]) {
            case "1": savedRows = SIZE; savedTerrain = null; break;
            case "2": savedRows = SIZE; savedTerrain = map; break;
            case "3": savedRows = ROWS; savedTerrain = map; break;
            default: return false;
        }
        int savedSize = SIZE * savedRows;
        if (count >= capacity(savedTerrain, savedRows)) return false;
        try {
            int savedDirection = Integer.parseInt(values[1]);
            int savedFood = Integer.parseInt(values[2]);
            if (savedDirection < RIGHT || savedDirection > UP
                    || savedFood < 0 || savedFood >= savedSize
                    || blocked(savedTerrain, savedFood, savedRows)) return false;

            int[] savedCells = new int[count];
            boolean[] occupied = new boolean[savedSize];
            occupied[savedFood] = true;
            for (int i = 0; i < count; i++) {
                int cell = Integer.parseInt(values[i + 3]);
                if (cell < 0 || cell >= savedSize || occupied[cell]
                        || blocked(savedTerrain, cell, savedRows)) return false;
                occupied[cell] = true;
                savedCells[i] = cell;
            }
            System.arraycopy(savedCells, 0, cells, 0, count);
            System.arraycopy(savedCells, 0, previous, 0, count);
            length = count;
            score = count - 5;
            direction = savedDirection;
            food = savedFood;
            pending = 0;
            terrain = savedTerrain;
            rows = savedRows;
            return true;
        } catch (NumberFormatException invalidSave) {
            return false;
        }
    }

    void turn(int next) {
        int last = pending == 0 ? direction : turns[pending - 1];
        if (((last ^ next) & 1) == 0 || pending == turns.length) return;
        turns[pending++] = next;
    }

    long stepDuration() {
        return Math.max(90, 180 - score * 4L) * 1_000_000L;
    }

    boolean step() {
        if (pending > 0) {
            direction = turns[0];
            turns[0] = turns[1];
            pending--;
        }

        int x = cells[0] % SIZE + DX[direction];
        int y = cells[0] / SIZE + DY[direction];
        if (x < 0 || x >= SIZE || y < 0 || y >= rows) return false;

        int next = x + y * SIZE;
        if (blocked(terrain, next, rows)) return false;
        boolean growing = next == food;
        int occupied = growing ? length : length - 1;
        for (int i = 0; i < occupied; i++) {
            if (cells[i] == next) return false;
        }

        System.arraycopy(cells, 0, previous, 0, length);
        if (growing) {
            previous[length] = cells[length - 1];
            length++;
        }
        System.arraycopy(cells, 0, cells, 1, length - 1);
        cells[0] = next;

        if (growing) {
            score++;
            food = length == capacity(terrain, rows) ? -1 : findFreeCell();
        }
        return true;
    }

    private int findFreeCell() {
        int freeIndex = random.nextInt(capacity(terrain, rows) - length);
        for (int cell = 0; cell < SIZE * rows; cell++) {
            if (blocked(terrain, cell, rows)) continue;
            boolean occupied = false;
            for (int i = 0; i < length; i++) {
                if (cells[i] == cell) {
                    occupied = true;
                    break;
                }
            }
            if (!occupied && freeIndex-- == 0) return cell;
        }
        throw new IllegalStateException("Tabuleiro cheio");
    }

    ArenaMap terrain() { return terrain; }
    int rows() { return rows; }

    private static boolean blocked(ArenaMap map, int cell, int rows) {
        return map != null && map.blocked(cell, rows);
    }

    private static int capacity(ArenaMap map, int rows) {
        return map == null ? SIZE * rows : map.openCells(rows);
    }
}
