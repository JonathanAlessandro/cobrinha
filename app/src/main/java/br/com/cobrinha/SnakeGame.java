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
