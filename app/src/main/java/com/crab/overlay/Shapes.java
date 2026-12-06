package com.crab.overlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Встроенные рисунки: штрихи в координатах 0..1. */
final class Shapes {
    static final String LIST = "краб, рыба, солнце, сердце, звезда, дом, цветок, дерево, лодка, кот";
    private static final String[] KEYS = {"crab", "fish", "sun", "heart", "star", "house", "flower", "tree", "boat", "cat"};
    private static final String[] WORDS = {"краб", "рыб", "солн", "сердц", "звезд", "дом", "цвет", "дерев", "лодк", "кот"};

    private Shapes() {
    }

    /** null, если такого рисунка нет. */
    static String pick(String request) {
        String r = request.trim();
        if (r.isEmpty() || r.contains("что-то") || r.contains("что то") || r.contains("угодно")
                || r.contains("себя") || r.contains("клод")) {
            return r.contains("себя") || r.contains("клод") ? "crab" : KEYS[new Random().nextInt(KEYS.length)];
        }
        if (r.contains("корабл") || r.contains("кош")) return r.contains("кош") ? "cat" : "boat";
        for (int i = 0; i < WORDS.length; i++) if (r.contains(WORDS[i])) return KEYS[i];
        return null;
    }

    private static float[] ellipse(float cx, float cy, float rx, float ry) {
        int n = 28;
        float[] a = new float[(n + 1) * 2];
        for (int i = 0; i <= n; i++) {
            double t = Math.PI * 2 * i / n;
            a[2 * i] = cx + rx * (float) Math.cos(t);
            a[2 * i + 1] = cy + ry * (float) Math.sin(t);
        }
        return a;
    }

    private static float[] circle(float cx, float cy, float r) {
        return ellipse(cx, cy, r, r);
    }

    private static float[] line(float x0, float y0, float x1, float y1) {
        return new float[]{x0, y0, x1, y1};
    }

    private static float[] poly(float... p) {
        float[] a = java.util.Arrays.copyOf(p, p.length + 2);
        a[p.length] = p[0];
        a[p.length + 1] = p[1];
        return a;
    }

    static List<float[]> get(String key) {
        List<float[]> s = new ArrayList<>();
        switch (key) {
            case "crab":
                s.add(ellipse(.5f, .55f, .22f, .15f));
                s.add(line(.42f, .42f, .42f, .33f));
                s.add(line(.58f, .42f, .58f, .33f));
                s.add(circle(.42f, .31f, .03f));
                s.add(circle(.58f, .31f, .03f));
                s.add(line(.30f, .5f, .18f, .42f));
                s.add(circle(.15f, .4f, .06f));
                s.add(line(.70f, .5f, .82f, .42f));
                s.add(circle(.85f, .4f, .06f));
                s.add(line(.34f, .66f, .24f, .76f));
                s.add(line(.38f, .69f, .3f, .8f));
                s.add(line(.62f, .69f, .7f, .8f));
                s.add(line(.66f, .66f, .76f, .76f));
                break;
            case "fish":
                s.add(ellipse(.45f, .5f, .25f, .14f));
                s.add(poly(.70f, .5f, .88f, .38f, .88f, .62f));
                s.add(circle(.33f, .46f, .025f));
                s.add(line(.45f, .36f, .52f, .28f));
                s.add(line(.2f, .52f, .25f, .54f));
                break;
            case "sun":
                s.add(circle(.5f, .5f, .14f));
                for (int k = 0; k < 8; k++) {
                    double t = Math.PI / 4 * k;
                    s.add(line(.5f + .19f * (float) Math.cos(t), .5f + .19f * (float) Math.sin(t),
                            .5f + .3f * (float) Math.cos(t), .5f + .3f * (float) Math.sin(t)));
                }
                break;
            case "heart": {
                float[] h = new float[82];
                for (int i = 0; i <= 40; i++) {
                    double t = Math.PI * 2 * i / 40;
                    double x = 16 * Math.pow(Math.sin(t), 3);
                    double y = -(13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t));
                    h[2 * i] = .5f + (float) x / 36f;
                    h[2 * i + 1] = .48f + (float) y / 36f;
                }
                s.add(h);
                break;
            }
            case "star": {
                float[] a = new float[12];
                for (int k = 0; k <= 5; k++) {
                    double t = Math.toRadians(-90 + 144 * k);
                    a[2 * k] = .5f + .32f * (float) Math.cos(t);
                    a[2 * k + 1] = .5f + .32f * (float) Math.sin(t);
                }
                s.add(a);
                break;
            }
            case "house":
                s.add(poly(.25f, .7f, .75f, .7f, .75f, .45f, .25f, .45f));
                s.add(poly(.2f, .45f, .5f, .25f, .8f, .45f));
                s.add(poly(.45f, .7f, .45f, .55f, .55f, .55f, .55f, .7f));
                break;
            case "flower":
                s.add(circle(.5f, .4f, .05f));
                for (int k = 0; k < 6; k++) {
                    double t = Math.PI / 3 * k;
                    s.add(circle(.5f + .11f * (float) Math.cos(t), .4f + .11f * (float) Math.sin(t), .06f));
                }
                s.add(line(.5f, .52f, .5f, .8f));
                s.add(ellipse(.58f, .66f, .07f, .03f));
                break;
            case "tree":
                s.add(poly(.45f, .8f, .45f, .55f, .55f, .55f, .55f, .8f));
                s.add(circle(.5f, .4f, .2f));
                break;
            case "boat":
                s.add(poly(.2f, .62f, .8f, .62f, .7f, .75f, .3f, .75f));
                s.add(line(.5f, .62f, .5f, .25f));
                s.add(poly(.5f, .28f, .5f, .58f, .74f, .58f));
                break;
            default:
                s.add(ellipse(.5f, .5f, .2f, .18f));
                s.add(poly(.32f, .4f, .3f, .22f, .43f, .34f));
                s.add(poly(.68f, .4f, .7f, .22f, .57f, .34f));
                s.add(circle(.42f, .48f, .02f));
                s.add(circle(.58f, .48f, .02f));
                s.add(circle(.5f, .54f, .015f));
                s.add(line(.3f, .54f, .18f, .52f));
                s.add(line(.3f, .58f, .18f, .6f));
                s.add(line(.7f, .54f, .82f, .52f));
                s.add(line(.7f, .58f, .82f, .6f));
        }
        return s;
    }
}
