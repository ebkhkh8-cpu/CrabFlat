package com.crab.overlay;

import java.util.ArrayList;
import java.util.Random;

/** Чистая логика игр, без Android. */
final class GameLogic {
    private static final int[][] LINES = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};

    private GameLogic() {
    }

    static int winner(int[] b) {
        for (int[] l : LINES) if (b[l[0]] != 0 && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]];
        return 0;
    }

    static boolean full(int[] b) {
        for (int v : b) if (v == 0) return false;
        return true;
    }

    /** 1 = человек, 2 = Клод. Оценка с точки зрения Клода. */
    private static int score(int[] b, int turn, int depth) {
        int w = winner(b);
        if (w == 2) return 10 - depth;
        if (w == 1) return depth - 10;
        if (full(b)) return 0;
        int best = turn == 2 ? -100 : 100;
        for (int i = 0; i < 9; i++) {
            if (b[i] != 0) continue;
            b[i] = turn;
            int s = score(b, 3 - turn, depth + 1);
            b[i] = 0;
            best = turn == 2 ? Math.max(best, s) : Math.min(best, s);
        }
        return best;
    }

    static int tttMove(int[] b, Random r, int mistakePercent) {
        ArrayList<Integer> free = new ArrayList<>(), top = new ArrayList<>();
        for (int i = 0; i < 9; i++) if (b[i] == 0) free.add(i);
        if (free.isEmpty()) return -1;
        if (r.nextInt(100) < mistakePercent) return free.get(r.nextInt(free.size()));
        int best = -1000;
        for (int i : free) {
            b[i] = 2;
            int s = score(b, 1, 1);
            b[i] = 0;
            if (s > best) {
                best = s;
                top.clear();
            }
            if (s == best) top.add(i);
        }
        return top.get(r.nextInt(top.size()));
    }

    /** Сдвиг строки влево; gained[0] += очки за слияния. */
    static int[] slide(int[] line, int[] gained) {
        int[] out = new int[4];
        int k = 0, prev = 0;
        for (int v : line) {
            if (v == 0) continue;
            if (prev == v) {
                out[k - 1] = v * 2;
                gained[0] += v * 2;
                prev = 0;
            } else {
                out[k++] = v;
                prev = v;
            }
        }
        return out;
    }

    /** dir: 0 влево, 1 вправо, 2 вверх, 3 вниз. */
    static int[] move(int[] b, int dir, int[] gained) {
        int[] res = b.clone();
        for (int i = 0; i < 4; i++) {
            int[] idx = new int[4], line = new int[4];
            for (int j = 0; j < 4; j++) {
                idx[j] = dir == 0 ? i * 4 + j : dir == 1 ? i * 4 + 3 - j : dir == 2 ? j * 4 + i : (3 - j) * 4 + i;
                line[j] = b[idx[j]];
            }
            int[] s = slide(line, gained);
            for (int j = 0; j < 4; j++) res[idx[j]] = s[j];
        }
        return res;
    }
}
