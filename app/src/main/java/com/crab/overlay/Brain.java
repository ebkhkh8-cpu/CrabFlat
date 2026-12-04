package com.crab.overlay;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Память самообучающегося Claude: какие поля и позиции приводили к победе. */
final class Brain {
    private static final int LIMIT = 5000;
    private final float[][] square = new float[7][64];
    private final LinkedHashMap<Integer, Float> seen = new LinkedHashMap<>();
    int games;

    private static float clamp(float v, float m) {
        return Math.max(-m, Math.min(m, v));
    }

    /** Оценка с точки зрения белых. */
    int bonus(int[] b) {
        float s = 0;
        for (int i = 0; i < 64; i++) {
            if (b[i] > 0) s += square[b[i]][i];
            else if (b[i] < 0) s -= square[-b[i]][i ^ 56];
        }
        Float v = seen.get(java.util.Arrays.hashCode(b));
        return (int) (s + (v == null ? 0 : v));
    }

    /** result: 1 победили белые, -1 чёрные, 0 ничья. */
    void learn(List<int[]> history, float result) {
        games++;
        if (result == 0) return;
        int n = history.size();
        for (int k = 0; k < n; k++) {
            int[] b = history.get(k);
            float w = (k + 1f) / n;      // поздние позиции важнее
            for (int i = 0; i < 64; i++) {
                if (b[i] == 0) continue;
                int t = Math.abs(b[i]), s = b[i] > 0 ? i : i ^ 56;
                square[t][s] = clamp(square[t][s] + result * Integer.signum(b[i]) * w * 1.5f, 40);
            }
            int key = java.util.Arrays.hashCode(b);
            Float old = seen.remove(key);
            seen.put(key, clamp((old == null ? 0 : old) + result * w * 40, 150));
        }
        java.util.Iterator<Integer> it = seen.keySet().iterator();
        while (seen.size() > LIMIT) {
            it.next();
            it.remove();
        }
    }

    /** Кто был сильнее по фигурам: для ничьих и брошенных партий. От -0.5 до 0.5. */
    static float lean(int[] b) {
        int[] value = {0, 1, 3, 3, 5, 9, 0};
        int s = 0;
        for (int v : b) s += Integer.signum(v) * value[Math.abs(v)];
        return Math.max(-9, Math.min(9, s)) / 18f;
    }

    static String pack(List<int[]> history) {
        StringBuilder s = new StringBuilder();
        for (int[] b : history) {
            for (int v : b) s.append((char) ('g' + v));
        }
        return s.toString();
    }

    static List<int[]> unpack(String s) {
        List<int[]> out = new java.util.ArrayList<>();
        for (int at = 0; at + 64 <= s.length(); at += 64) {
            int[] b = new int[64];
            for (int i = 0; i < 64; i++) b[i] = Math.max(-6, Math.min(6, s.charAt(at + i) - 'g'));
            out.add(b);
        }
        return out;
    }

    String save() {
        StringBuilder s = new StringBuilder().append(games).append(';');
        for (float[] row : square) for (float v : row) s.append(Math.round(v * 10)).append(',');
        s.append(';');
        for (Map.Entry<Integer, Float> e : seen.entrySet()) {
            s.append(e.getKey()).append(':').append(Math.round(e.getValue())).append(',');
        }
        return s.toString();
    }

    static Brain load(String text) {
        Brain b = new Brain();
        try {
            String[] p = text.split(";", -1);
            b.games = Integer.parseInt(p[0]);
            String[] q = p[1].split(",");
            for (int i = 0; i < 7 * 64; i++) b.square[i / 64][i % 64] = Integer.parseInt(q[i]) / 10f;
            for (String e : p[2].split(",")) {
                if (e.isEmpty()) continue;
                int c = e.indexOf(':');
                b.seen.put(Integer.parseInt(e.substring(0, c)), (float) Integer.parseInt(e.substring(c + 1)));
            }
            return b;
        } catch (Exception e) {
            return new Brain();
        }
    }
}
