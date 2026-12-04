package com.crab.overlay;

import java.util.ArrayList;
import java.util.Random;

/** Поле морского боя 10x10. */
final class Sea {
    static final int[] FLEET = {4, 3, 3, 2, 2, 2, 1, 1, 1, 1};
    final int[] ship = new int[100];        // 0 вода, иначе номер корабля
    final boolean[] shot = new boolean[100];
    private final int[] left = new int[FLEET.length + 1];
    private final ArrayList<Integer> targets = new ArrayList<>();

    Sea(Random r) {
        for (int n = 0; n < FLEET.length; n++) {
            int len = FLEET[n];
            while (true) {
                boolean hor = r.nextBoolean();
                int x = r.nextInt(hor ? 11 - len : 10), y = r.nextInt(hor ? 10 : 11 - len);
                if (!free(x, y, hor ? len : 1, hor ? 1 : len)) continue;
                for (int i = 0; i < len; i++) ship[(y + (hor ? 0 : i)) * 10 + x + (hor ? i : 0)] = n + 1;
                break;
            }
            left[n + 1] = len;
        }
    }

    private boolean free(int x, int y, int w, int h) {
        for (int j = y - 1; j <= y + h; j++) {
            for (int i = x - 1; i <= x + w; i++) {
                if (i >= 0 && j >= 0 && i < 10 && j < 10 && ship[j * 10 + i] != 0) return false;
            }
        }
        return true;
    }

    /** 0 мимо, 1 ранил, 2 убил, -1 сюда уже стреляли. */
    int fire(int c) {
        if (shot[c]) return -1;
        shot[c] = true;
        if (ship[c] == 0) return 0;
        return --left[ship[c]] == 0 ? 2 : 1;
    }

    boolean sunk(int c) {
        return ship[c] != 0 && left[ship[c]] == 0;
    }

    boolean lost() {
        for (int v : left) if (v > 0) return false;
        return true;
    }

    /** Выстрел компьютера по этому полю: после попадания проверяет соседние клетки. */
    int aiShot(Random r) {
        int c = -1;
        while (!targets.isEmpty() && c < 0) {
            int t = targets.remove(targets.size() - 1);
            if (!shot[t]) c = t;
        }
        while (c < 0) {
            int t = r.nextInt(100);
            if (!shot[t]) c = t;
        }
        int res = fire(c);
        if (res == 1) {
            if (c % 10 > 0) targets.add(c - 1);
            if (c % 10 < 9) targets.add(c + 1);
            if (c >= 10) targets.add(c - 10);
            if (c < 90) targets.add(c + 10);
        }
        return res;
    }
}
