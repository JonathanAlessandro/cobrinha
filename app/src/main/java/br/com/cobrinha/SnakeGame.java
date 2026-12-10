package br.com.cobrinha;

import java.util.Random;

final class SnakeGame {
    static final int SIZE = 18;
    static final int CAPACITY = SIZE * SIZE;
    static final int RIGHT = 0, DOWN = 1, LEFT = 2, UP = 3;
    static final int[] DX = {1, 0, -1, 0};
    static final int[] DY = {0, 1, 0, -1};
    private final Random random = new Random();
    private final int[] turns = new int[2];
    final int[] cells = new int[CAPACITY];
    final int[] previous = new int[CAPACITY];
    private int pending;
    int length, food, direction, score;

    void reset() {
        pending = score = 0;
        direction = RIGHT;
        length = 5;
        for (int i = 0; i < length; i++) {
            cells[i] = previous[i] = 9 + SIZE * 9 - i;
        }
        food = 13 + SIZE * 9;
    }

    String snapshot() {
        StringBuilder data = new StringBuilder("1,").append(direction).append(',').append(food);
        for (int i = 0; i < length; i++) data.append(',').append(cells[i]);
        return data.toString();
    }

    boolean restore(String snapshot) {
        if (snapshot == null) return false;
        String[] values = snapshot.split(",", -1);
        int count = values.length - 3;
        if (count < 5 || count >= CAPACITY || !values[0].equals("1")) return false;
        try {
            int savedDirection = Integer.parseInt(values[1]);
            int savedFood = Integer.parseInt(values[2]);
            if (savedDirection < RIGHT || savedDirection > UP
                    || savedFood < 0 || savedFood >= CAPACITY) return false;

            int[] savedCells = new int[count];
            boolean[] occupied = new boolean[CAPACITY];
            occupied[savedFood] = true;
            for (int i = 0; i < count; i++) {
                int cell = Integer.parseInt(values[i + 3]);
                if (cell < 0 || cell >= CAPACITY || occupied[cell]) return false;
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
        return Math.max(75, 155 - score * 4L) * 1_000_000L;
    }

    boolean step() {
        if (pending > 0) {
            direction = turns[0];
            turns[0] = turns[1];
            pending--;
        }

        int x = cells[0] % SIZE + DX[direction];
        int y = cells[0] / SIZE + DY[direction];
        if (x < 0 || x >= SIZE || y < 0 || y >= SIZE) return false;

        int next = x + y * SIZE;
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
            food = length == CAPACITY ? -1 : findFreeCell();
        }
        return true;
    }

    private int findFreeCell() {
        int freeIndex = random.nextInt(CAPACITY - length);
        for (int cell = 0; cell < CAPACITY; cell++) {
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
}
