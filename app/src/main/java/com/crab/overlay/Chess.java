package com.crab.overlay;

import java.util.ArrayList;
import java.util.Random;

/** Правила шахмат без Android. Белые фигуры > 0, чёрные < 0: 1 П, 2 К, 3 С, 4 Л, 5 Ф, 6 Кр. */
final class Chess {
    final int[] b = new int[64];     // 0 = a8, 63 = h1
    int side = 1;
    int castle = 15;                 // 1 белые O-O, 2 белые O-O-O, 4 чёрные O-O, 8 чёрные O-O-O
    int ep = -1;
    Brain brain;                     // только для режима обучения
    private static final int[][] KNIGHT = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};
    private static final int[][] DIAG = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[][] LINE = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    Chess() {
        int[] back = {4, 2, 3, 5, 6, 3, 2, 4};
        for (int i = 0; i < 8; i++) {
            b[i] = -back[i];
            b[8 + i] = -1;
            b[48 + i] = 1;
            b[56 + i] = back[i];
        }
    }

    Chess(Chess o) {
        System.arraycopy(o.b, 0, b, 0, 64);
        side = o.side;
        castle = o.castle;
        ep = o.ep;
        brain = o.brain;
    }

    private static int at(int x, int y) {
        return x < 0 || y < 0 || x > 7 || y > 7 ? -1 : y * 8 + x;
    }

    boolean attacked(int sq, int by) {
        int x = sq % 8, y = sq / 8;
        for (int dx = -1; dx <= 1; dx += 2) {
            int s = at(x + dx, y + by);
            if (s >= 0 && b[s] == by) return true;
        }
        for (int[] d : KNIGHT) {
            int s = at(x + d[0], y + d[1]);
            if (s >= 0 && b[s] == 2 * by) return true;
        }
        for (int k = 0; k < 8; k++) {
            int[] d = k < 4 ? LINE[k] : DIAG[k - 4];
            for (int n = 1; n < 8; n++) {
                int s = at(x + d[0] * n, y + d[1] * n);
                if (s < 0) break;
                if (b[s] == 0) continue;
                int p = b[s] * by;
                if (p == 5 || p == (k < 4 ? 4 : 3) || (p == 6 && n == 1)) return true;
                break;
            }
        }
        return false;
    }

    boolean inCheck(int who) {
        for (int i = 0; i < 64; i++) if (b[i] == 6 * who) return attacked(i, -who);
        return false;
    }

    private void pseudo(int from, ArrayList<int[]> out) {
        int p = Math.abs(b[from]), x = from % 8, y = from / 8;
        if (p == 1) {
            int dir = -side, start = side == 1 ? 6 : 1;
            int one = at(x, y + dir);
            if (one >= 0 && b[one] == 0) {
                out.add(new int[]{from, one});
                int two = at(x, y + 2 * dir);
                if (y == start && b[two] == 0) out.add(new int[]{from, two});
            }
            for (int dx = -1; dx <= 1; dx += 2) {
                int s = at(x + dx, y + dir);
                if (s >= 0 && (b[s] * side < 0 || s == ep)) out.add(new int[]{from, s});
            }
        } else if (p == 2 || p == 6) {
            for (int k = 0; k < 8; k++) {
                int[] d = p == 2 ? KNIGHT[k] : (k < 4 ? LINE[k] : DIAG[k - 4]);
                int s = at(x + d[0], y + d[1]);
                if (s >= 0 && b[s] * side <= 0) out.add(new int[]{from, s});
            }
            int home = side == 1 ? 60 : 4;
            if (p == 6 && from == home && !attacked(home, -side)) {
                int bits = side == 1 ? castle : castle >> 2;
                if ((bits & 1) != 0 && b[home + 3] == 4 * side && b[home + 1] == 0 && b[home + 2] == 0
                        && !attacked(home + 1, -side)) out.add(new int[]{from, home + 2});
                if ((bits & 2) != 0 && b[home - 4] == 4 * side && b[home - 1] == 0 && b[home - 2] == 0
                        && b[home - 3] == 0 && !attacked(home - 1, -side)) out.add(new int[]{from, home - 2});
            }
        } else {
            for (int k = 0; k < 8; k++) {
                if ((p == 3 && k < 4) || (p == 4 && k >= 4)) continue;
                int[] d = k < 4 ? LINE[k] : DIAG[k - 4];
                for (int n = 1; n < 8; n++) {
                    int s = at(x + d[0] * n, y + d[1] * n);
                    if (s < 0 || b[s] * side > 0) break;
                    out.add(new int[]{from, s});
                    if (b[s] != 0) break;
                }
            }
        }
    }

    /** Все разрешённые ходы стороны, которая сейчас ходит. */
    ArrayList<int[]> moves() {
        ArrayList<int[]> all = new ArrayList<>(), ok = new ArrayList<>();
        for (int i = 0; i < 64; i++) if (b[i] * side > 0) pseudo(i, all);
        for (int[] m : all) {
            Chess c = new Chess(this);
            c.move(m);
            if (!c.inCheck(side)) ok.add(m);
        }
        return ok;
    }

    void move(int[] m) {
        int f = m[0], t = m[1], p = b[f];
        if (Math.abs(p) == 1 && t == ep) b[t + 8 * side] = 0;
        ep = Math.abs(p) == 1 && Math.abs(t - f) == 16 ? (f + t) / 2 : -1;
        if (Math.abs(p) == 6) {
            if (t - f == 2) {
                b[f + 1] = b[f + 3];
                b[f + 3] = 0;
            } else if (f - t == 2) {
                b[f - 1] = b[f - 4];
                b[f - 4] = 0;
            }
            castle &= side == 1 ? ~3 : ~12;
        }
        for (int s : new int[]{f, t}) {
            if (s == 63) castle &= ~1;
            if (s == 56) castle &= ~2;
            if (s == 7) castle &= ~4;
            if (s == 0) castle &= ~8;
        }
        b[t] = p;
        b[f] = 0;
        if (Math.abs(p) == 1 && (t < 8 || t >= 56)) b[t] = 5 * side;   // всегда ферзь
        side = -side;
    }

    private static final int[] VALUE = {0, 100, 320, 330, 500, 900, 0};

    private int score() {
        int s = 0;
        for (int i = 0; i < 64; i++) {
            if (b[i] == 0) continue;
            int center = 6 - (Math.abs(2 * (i % 8) - 7) + Math.abs(2 * (i / 8) - 7)) / 2;
            int v = VALUE[Math.abs(b[i])] + (Math.abs(b[i]) < 4 ? center * 4 : 0);
            s += b[i] > 0 ? v : -v;
        }
        if (brain != null) s += brain.bonus(b);
        return s * side;
    }

    private int search(int depth, int alpha, int beta) {
        ArrayList<int[]> list = moves();
        if (list.isEmpty()) return inCheck(side) ? -100000 - depth : 0;
        if (depth == 0) return score();
        // сначала взятия: так перебор отсекает намного больше
        list.sort((x, y) -> Math.abs(b[y[1]]) - Math.abs(b[x[1]]));
        for (int[] m : list) {
            Chess c = new Chess(this);
            c.move(m);
            int v = -c.search(depth - 1, -beta, -alpha);
            if (v >= beta) return v;
            if (v > alpha) alpha = v;
        }
        return alpha;
    }

    /** Ход компьютера, null если ходов нет. blunder: процент случайных ходов. */
    int[] best(Random r, int depth, int noise, int blunder) {
        ArrayList<int[]> list = moves();
        if (list.isEmpty()) return null;
        if (r.nextInt(100) < blunder) return list.get(r.nextInt(list.size()));
        int[] best = null;
        int top = -10000000;
        for (int[] m : list) {
            Chess c = new Chess(this);
            c.move(m);
            int v = -c.search(depth, -10000000, noise == 0 ? -top : 10000000) + r.nextInt(noise + 1);
            if (v > top) {
                top = v;
                best = m;
            }
        }
        return best;
    }
}
