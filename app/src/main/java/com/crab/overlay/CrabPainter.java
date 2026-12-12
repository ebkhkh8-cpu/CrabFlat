package com.crab.overlay;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;

public class CrabPainter {
    public static final int EYES_OPEN = 0;
    public static final int EYES_BLINK = 1;
    public static final int EYES_CHEVRON = 2;
    public static final int EYES_READING = 3;

    private final Paint body = new Paint();
    private final Paint dark = new Paint();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path clip = new Path();
    private final RectF rect = new RectF();

    private Canvas cv;
    private float ox, oy, cell;
    private int curColor, curHat, curScarf, curSock, curTie;

    public CrabPainter() {
        dark.setColor(0xFF1A1A1A);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setStrokeJoin(Paint.Join.ROUND);
    }

    private float X(float col) {
        return ox + col * cell;
    }

    private float Y(float row) {
        return oy + row * cell;
    }

    private void rc(Paint pt, float col, float row, float w, float h) {
        cv.drawRect(X(col), Y(row), X(col + w), Y(row + h), pt);
    }

    private void rr(Paint pt, float l, float t, float r, float b, float rad) {
        rect.set(X(l), Y(t), X(r), Y(b));
        cv.drawRoundRect(rect, rad * cell, rad * cell, pt);
    }

    private void poly(Paint pt, float... xy) {
        path.reset();
        path.moveTo(X(xy[0]), Y(xy[1]));
        for (int i = 2; i < xy.length; i += 2) path.lineTo(X(xy[i]), Y(xy[i + 1]));
        path.close();
        cv.drawPath(path, pt);
    }

    public void draw(Canvas c, float ox, float oy, float cell, CrabLook look,
                     boolean walking, int phase, float bob, int eyes, boolean legs) {
        this.cv = c;
        this.ox = ox;
        this.oy = oy;
        this.cell = cell;
        int bc = look.rgb ? rgbColor() : look.color;
        this.curColor = bc;
        body.setColor(bc);
        curHat = look.hatColor;
        curScarf = look.scarfColor;
        curSock = look.sockColor;
        curTie = look.tieColor;

        int[] cols = {3, 5, 9, 11};
        if (look.has(CrabLook.WINGS)) wings(bob);
        if (look.has(CrabLook.CAPE)) cape(bob);
        if (look.has2(CrabLook.FIRE)) fire(bob);
        if (look.has3(CrabLook.D_DRAGON)) dragon(bob);
        if (look.has3(CrabLook.D_GALAXY)) galaxy(bob);
        if (look.has2(CrabLook.BACKPACK)) backpack(bob);
        if (look.has2(CrabLook.JETPACK)) jetpack(bob);
        float armL = walking && phase == 0 ? -0.6f : 0f;
        float armR = walking && phase == 1 ? -0.6f : 0f;
        if (look.flag != 0) {
            clip.reset();
            if (legs) {
                for (int col : cols) {
                    clip.addRect(X(col), Y(5), X(col + 1), Y(5 + legH(col, walking, phase)), Path.Direction.CW);
                }
            }
            clip.addRect(X(2), Y(bob), X(13), Y(6 + bob), Path.Direction.CW);
            clip.addRect(X(0), Y(2 + bob + armL), X(2), Y(4 + bob + armL), Path.Direction.CW);
            clip.addRect(X(13), Y(2 + bob + armR), X(15), Y(4 + bob + armR), Path.Direction.CW);
            cv.save();
            cv.clipPath(clip);
            drawFlag(look.flag);
            cv.restore();
        } else {
            if (legs) {
                for (int col : cols) rc(body, col, 5, 1, legH(col, walking, phase));
            }
            rc(body, 2, bob, 11, 6);
            rc(body, 0, 2 + bob + armL, 2, 2);
            rc(body, 13, 2 + bob + armR, 2, 2);
        }
        if (legs && look.has(CrabLook.STOCKINGS)) {
            for (int col : cols) stockings(col, 6, 5 + legH(col, walking, phase));
        }

        if (look.outfit != 0) outfit(look, bob, armL, armR, walking, phase, legs);

        if (eyes == EYES_OPEN) {
            rc(dark, 4, 2 + bob, 1, 2);
            rc(dark, 10, 2 + bob, 1, 2);
        } else if (eyes == EYES_BLINK) {
            rc(dark, 4, 3.2f + bob, 1, 0.5f);
            rc(dark, 10, 3.2f + bob, 1, 0.5f);
        } else if (eyes == EYES_READING) {
            reading(bob);
        } else {
            chevrons(bob);
        }

        if (look.has(CrabLook.SUNGLASSES)) sunglasses(bob);
        if (look.has(CrabLook.GLASSES)) glasses(bob);
        if (look.has(CrabLook.BOWTIE)) bowtie(bob);
        if (look.has(CrabLook.EARS)) ears(bob);
        if (look.has(CrabLook.PIRATE)) pirate(bob);
        if (look.has(CrabLook.CROWN)) crown(bob);
        if (look.has(CrabLook.HEADPHONES)) headphones(bob);
        if (look.has(CrabLook.MONOCLE)) monocle(bob);
        if (look.has(CrabLook.SCARF)) scarf(bob);
        if (look.has(CrabLook.MUSTACHE)) mustache(bob);
        if (look.has(CrabLook.TOPHAT)) tophat(bob);
        if (look.has(CrabLook.WIZARD)) wizard(bob);
        if (look.has(CrabLook.SANTA)) santa(bob);
        if (look.has(CrabLook.MILITARY)) military(bob);
        if (look.has(CrabLook.HALO)) halo(bob);
        if (look.has(CrabLook.HORNS)) horns(bob);
        if (look.has(CrabLook.CAP)) cap(bob);
        if (look.has(CrabLook.FLOWER)) flower(bob);
        if (look.has(CrabLook.EYEPATCH)) eyepatch(bob);
        if (look.has(CrabLook.BLUSH)) blush(bob);
        if (look.has(CrabLook.TIE)) tie(bob);
        if (look.has(CrabLook.ASTRO)) astro(bob);
        if (look.has(CrabLook.NINJA)) ninja(bob);
        if (look.has(CrabLook.LASER)) laser(bob);
        if (look.has(CrabLook.CHAIN)) chain(bob);
        if (look.has(CrabLook.BOW)) bow(bob);
        if (look.has(CrabLook.BEARD)) beard(bob);
        if (look.has(CrabLook.CHEF)) chef(bob);
        if (look.has2(CrabLook.HEARTGLASS)) heartGlasses(bob);
        if (look.has2(CrabLook.MEDMASK)) medMask(bob);
        if (look.has2(CrabLook.EARRINGS)) earrings(bob);
        if (look.has2(CrabLook.MEDAL)) medal(bob);
        if (look.has2(CrabLook.SWEATBAND)) sweatband(bob);
        if (look.has2(CrabLook.PROP)) propeller(bob);
        if (look.has2(CrabLook.COWBOY)) cowboy(bob);
        if (look.has2(CrabLook.DIAMOND)) diamondCrown(bob);
        if (look.has2(CrabLook.RAINBOW)) rainbowHalo(bob);
        if (look.has2(CrabLook.BALLOON)) balloon(bob);
        if (look.has2(CrabLook.SABER)) saber(bob + armR);
        if (look.has3(CrabLook.SAILOR)) sailor(bob);
        if (look.has3(CrabLook.BEANIE)) beanie(bob);
        if (look.has3(CrabLook.BERET)) beret(bob);
        if (look.has3(CrabLook.GLASSES3D)) glasses3d(bob);
        if (look.has3(CrabLook.FANGS)) fangs(bob);
        if (look.has3(CrabLook.DIZZY)) dizzy(bob);
        if (look.has3(CrabLook.HEADSET)) headset(bob);
        if (look.has3(CrabLook.PEARLS)) pearls(bob);
        if (look.has3(CrabLook.UMBRELLA)) umbrella(bob);
        xmasAcc(look, bob);
        if (look.has3(CrabLook.D_LIGHTNING)) lightning(bob);
        if (look.has3(CrabLook.D_ROBOT)) robotEyes(bob);
    }

    private void chevrons(float bob) {
        st.setColor(0xFF1A1A1A);
        st.setStrokeWidth(cell * 0.55f);
        path.reset();
        path.moveTo(X(3.7f), Y(1.8f + bob));
        path.lineTo(X(4.9f), Y(3.0f + bob));
        path.lineTo(X(3.7f), Y(4.2f + bob));
        cv.drawPath(path, st);
        path.reset();
        path.moveTo(X(11.3f), Y(1.8f + bob));
        path.lineTo(X(10.1f), Y(3.0f + bob));
        path.lineTo(X(11.3f), Y(4.2f + bob));
        cv.drawPath(path, st);
    }

    private void stockings(float col, float top, float bottom) {
        float y = top;
        int i = 0;
        while (y < bottom - 0.001f) {
            float y2 = Math.min(bottom, y + 0.5f);
            p.setColor(i % 2 == 0 ? 0xFFF5F5F5 : (curSock != 0 ? curSock : 0xFFE91E63));
            rc(p, col, y, 1, y2 - y);
            y = y2;
            i++;
        }
    }

    private void glasses(float bob) {
        p.setColor(0x4496D4FF);
        rr(p, 3, 1.7f + bob, 6, 4.3f + bob, 0.4f);
        rr(p, 9, 1.7f + bob, 12, 4.3f + bob, 0.4f);
        st.setColor(0xFF222222);
        st.setStrokeWidth(cell * 0.28f);
        rr(st, 3, 1.7f + bob, 6, 4.3f + bob, 0.4f);
        rr(st, 9, 1.7f + bob, 12, 4.3f + bob, 0.4f);
        cv.drawLine(X(6), Y(2.6f + bob), X(9), Y(2.6f + bob), st);
    }

    private void sunglasses(float bob) {
        p.setColor(0xFF111111);
        rr(p, 3, 1.8f + bob, 6, 4.0f + bob, 0.4f);
        rr(p, 9, 1.8f + bob, 12, 4.0f + bob, 0.4f);
        rc(p, 6, 2.0f + bob, 3, 0.7f);
        p.setColor(0x55FFFFFF);
        rc(p, 3.4f, 2.1f + bob, 0.6f, 0.5f);
        rc(p, 9.4f, 2.1f + bob, 0.6f, 0.5f);
    }

    private void bowtie(float bob) {
        p.setColor(tc(0xFFD32F2F));
        poly(p, 7.5f, 5.0f + bob, 6.0f, 4.2f + bob, 6.0f, 5.8f + bob);
        poly(p, 7.5f, 5.0f + bob, 9.0f, 4.2f + bob, 9.0f, 5.8f + bob);
        p.setColor(tc(0xFF9E1B1B));
        rc(p, 7.1f, 4.7f + bob, 0.8f, 0.6f);
    }

    private void ears(float bob) {
        p.setColor(curColor);
        poly(p, 2, bob + 0.1f, 2, bob - 2.3f, 4.5f, bob + 0.1f);
        poly(p, 13, bob + 0.1f, 13, bob - 2.3f, 10.5f, bob + 0.1f);
        p.setColor(0xFFF4A6B8);
        poly(p, 2.45f, bob, 2.45f, bob - 1.3f, 3.6f, bob);
        poly(p, 12.55f, bob, 12.55f, bob - 1.3f, 11.4f, bob);
    }

    private void pirate(float bob) {
        p.setColor(hc(0xFF1F1F1F));
        poly(p, 3.2f, bob + 0.1f, 4.2f, bob - 2.4f, 10.8f, bob - 2.4f, 11.8f, bob + 0.1f);
        poly(p, 0.8f, bob - 0.6f, 2.4f, bob - 0.1f, 12.6f, bob - 0.1f, 14.2f, bob - 0.6f,
                13.6f, bob + 0.5f, 1.4f, bob + 0.5f);
        p.setColor(0xFFFFB300);
        rc(p, 3.5f, bob - 0.5f, 8, 0.3f);
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(X(7.5f), Y(bob - 1.5f), cell * 0.6f, p);
        rc(p, 7.2f, bob - 1.0f, 0.6f, 0.35f);
        p.setColor(0xFF1F1F1F);
        cv.drawCircle(X(7.25f), Y(bob - 1.55f), cell * 0.12f, p);
        cv.drawCircle(X(7.75f), Y(bob - 1.55f), cell * 0.12f, p);
    }

    private void crown(float bob) {
        p.setColor(0xFFFFC107);
        poly(p, 4, bob - 0.6f, 4, bob - 2.2f, 5.6f, bob - 1.2f, 7.5f, bob - 2.7f,
                9.4f, bob - 1.2f, 11, bob - 2.2f, 11, bob - 0.6f);
        rc(p, 4, bob - 0.7f, 7, 0.9f);
        p.setColor(0xFFFFA000);
        rc(p, 4, bob - 0.1f, 7, 0.3f);
        p.setColor(0xFFE53935);
        cv.drawCircle(X(7.5f), Y(bob - 0.3f), cell * 0.22f, p);
    }

    private void headphones(float bob) {
        st.setColor(0xFF333333);
        st.setStrokeWidth(cell * 0.55f);
        rect.set(X(2.4f), Y(bob - 2.6f), X(12.6f), Y(bob + 2.6f));
        cv.drawArc(rect, 180, 180, false, st);
        p.setColor(0xFF212121);
        rr(p, 1.6f, bob + 0.2f, 2.9f, bob + 2.4f, 0.3f);
        rr(p, 12.1f, bob + 0.2f, 13.4f, bob + 2.4f, 0.3f);
        p.setColor(0xFFE53935);
        rc(p, 1.9f, bob + 0.7f, 0.6f, 1.2f);
        rc(p, 12.5f, bob + 0.7f, 0.6f, 1.2f);
    }

    private int rgbColor() {
        return Color.HSVToColor(new float[]{(SystemClock.uptimeMillis() / 12f) % 360f, 0.75f, 1f});
    }

    private float legH(int col, boolean walking, int phase) {
        int group = (col == 3 || col == 9) ? 0 : 1;
        return (walking && group == phase) ? 2 : 3;
    }

    private void drawFlag(int f) {
        if (f == 1) {
            p.setColor(0xFFFFFFFF);
            rc(p, 0, -1, 15, 5.5f);
            p.setColor(0xFFD7141A);
            rc(p, 0, 4.5f, 15, 5.5f);
            p.setColor(0xFF11457E);
            poly(p, 0, -1, 7.5f, 4.5f, 0, 10);
        } else if (f == 2) {
            p.setColor(0xFF0057B7);
            rc(p, 0, -1, 15, 5.5f);
            p.setColor(0xFFFFD700);
            rc(p, 0, 4.5f, 15, 5.5f);
        } else if (f == 3) {
            p.setColor(0xFFFFFFFF);
            rc(p, 0, -1, 15, 4);
            p.setColor(0xFF0039A6);
            rc(p, 0, 3, 15, 3);
            p.setColor(0xFFD52B1E);
            rc(p, 0, 6, 15, 4);
        } else {
            p.setColor(0xFF00AFCA);
            rc(p, 0, -1, 15, 11);
            p.setColor(0xFFFEC50C);
            cv.drawCircle(X(7.5f), Y(3.5f), cell * 1.8f, p);
        }
    }

    private void cape(float bob) {
        p.setColor(0xFFC62828);
        poly(p, 1.2f, 1.5f + bob, 13.8f, 1.5f + bob, 14.8f, 8.8f, 0.2f, 8.8f);
    }

    private void monocle(float bob) {
        p.setColor(0x3396D4FF);
        cv.drawCircle(X(10.5f), Y(3.0f + bob), cell * 1.45f, p);
        st.setColor(0xFFFFC107);
        st.setStrokeWidth(cell * 0.3f);
        cv.drawCircle(X(10.5f), Y(3.0f + bob), cell * 1.45f, st);
        st.setStrokeWidth(cell * 0.15f);
        cv.drawLine(X(11.8f), Y(4.0f + bob), X(13.2f), Y(6.5f + bob), st);
    }

    private void scarf(float bob) {
        p.setColor(curScarf != 0 ? curScarf : 0xFF1976D2);
        rc(p, 2, 4.6f + bob, 11, 0.9f);
        rc(p, 9.6f, 5.4f + bob, 1.3f, 1.8f);
        p.setColor(0xFFFFFFFF);
        rc(p, 3.5f, 4.6f + bob, 0.7f, 0.9f);
        rc(p, 6.0f, 4.6f + bob, 0.7f, 0.9f);
        rc(p, 8.5f, 4.6f + bob, 0.7f, 0.9f);
    }

    private void mustache(float bob) {
        p.setColor(0xFF4E342E);
        poly(p, 7.5f, 4.4f + bob, 6.3f, 4.0f + bob, 4.9f, 4.8f + bob,
                5.2f, 5.2f + bob, 6.4f, 4.9f + bob, 7.5f, 4.9f + bob);
        poly(p, 7.5f, 4.4f + bob, 8.7f, 4.0f + bob, 10.1f, 4.8f + bob,
                9.8f, 5.2f + bob, 8.6f, 4.9f + bob, 7.5f, 4.9f + bob);
    }

    private void tophat(float bob) {
        p.setColor(hc(0xFF111111));
        rc(p, 4.5f, bob - 3.0f, 6, 3.0f);
        rc(p, 3.2f, bob - 0.5f, 8.6f, 0.7f);
        p.setColor(0xFFC62828);
        rc(p, 4.5f, bob - 1.0f, 6, 0.5f);
    }

    private void wizard(float bob) {
        p.setColor(hc(0xFF5E35B1));
        poly(p, 4, bob + 0.1f, 7.5f, bob - 3.4f, 11, bob + 0.1f);
        p.setColor(0xFF4527A0);
        rc(p, 2.6f, bob - 0.3f, 9.8f, 0.7f);
        p.setColor(0xFFFFEB3B);
        cv.drawCircle(X(6.8f), Y(bob - 1.0f), cell * 0.2f, p);
        cv.drawCircle(X(8.2f), Y(bob - 1.9f), cell * 0.2f, p);
    }

    private void santa(float bob) {
        p.setColor(hc(0xFFD32F2F));
        poly(p, 3.4f, bob + 0.1f, 4.6f, bob - 2.4f, 9.4f, bob - 3.0f, 11.6f, bob + 0.1f);
        p.setColor(0xFFFFFFFF);
        rc(p, 3.0f, bob - 0.5f, 9, 0.8f);
        cv.drawCircle(X(9.4f), Y(bob - 3.1f), cell * 0.6f, p);
    }

    private void military(float bob) {
        p.setColor(hc(0xFF4B5320));
        poly(p, 3.6f, bob + 0.1f, 4.3f, bob - 1.9f, 10.7f, bob - 1.9f, 11.4f, bob + 0.1f);
        p.setColor(0xFF343A16);
        rc(p, 3.5f, bob - 0.5f, 8, 0.7f);
        p.setColor(0xFF2E3410);
        poly(p, 4.2f, bob + 0.2f, 10.8f, bob + 0.2f, 10.2f, bob + 0.8f, 4.8f, bob + 0.8f);
        p.setColor(0xFFFFD700);
        cv.drawCircle(X(7.5f), Y(bob - 1.1f), cell * 0.35f, p);
    }

    private void halo(float bob) {
        st.setColor(0xFFFFD54F);
        st.setStrokeWidth(cell * 0.4f);
        rect.set(X(4.8f), Y(bob - 3.0f), X(10.2f), Y(bob - 1.8f));
        cv.drawOval(rect, st);
    }

    private void horns(float bob) {
        p.setColor(0xFFD32F2F);
        poly(p, 3.0f, bob + 0.2f, 3.2f, bob - 2.2f, 4.8f, bob + 0.1f);
        poly(p, 12.0f, bob + 0.2f, 11.8f, bob - 2.2f, 10.2f, bob + 0.1f);
    }

    private int hc(int def) {
        return curHat != 0 ? curHat : def;
    }

    private void reading(float bob) {
        long t = SystemClock.uptimeMillis();
        float dx = (float) Math.sin(t / 380.0) * 0.35f;
        rc(dark, 4 + dx, 3.3f + bob, 1, 1);
        rc(dark, 10 + dx, 3.3f + bob, 1, 1);
        p.setColor(0xFF263238);
        rr(p, 5.3f, 4.6f + bob, 9.7f, 8.4f + bob, 0.3f);
        p.setColor(0xFF90CAF9);
        rr(p, 5.6f, 4.9f + bob, 9.4f, 8.1f + bob, 0.2f);
        cv.save();
        rect.set(X(5.6f), Y(4.9f + bob), X(9.4f), Y(8.1f + bob));
        cv.clipRect(rect);
        float off = (t / 500f) % 1f;
        for (int i = 0; i < 5; i++) {
            float yy = 4.9f + bob + (i - off) * 0.9f;
            p.setColor(i % 2 == 0 ? 0xFFFFFFFF : 0xFF1E88E5);
            rc(p, i % 2 == 0 ? 5.8f : 7.0f, yy, 2.2f, 0.5f);
        }
        cv.restore();
    }

    private void cap(float bob) {
        p.setColor(hc(0xFF1565C0));
        poly(p, 3.6f, bob + 0.1f, 4.4f, bob - 1.8f, 10.6f, bob - 1.8f, 11.4f, bob + 0.1f);
        p.setColor(0xFF0D47A1);
        rc(p, 3.0f, bob - 0.2f, 9, 0.6f);
        cv.drawCircle(X(7.5f), Y(bob - 1.8f), cell * 0.3f, p);
    }

    private void flower(float bob) {
        p.setColor(0xFFFF80AB);
        float[][] o = {{-0.55f, 0}, {0.55f, 0}, {0, -0.55f}, {0, 0.55f}};
        for (float[] q : o) cv.drawCircle(X(4.2f + q[0]), Y(bob - 0.7f + q[1]), cell * 0.4f, p);
        p.setColor(0xFFFFEB3B);
        cv.drawCircle(X(4.2f), Y(bob - 0.7f), cell * 0.3f, p);
    }

    private void eyepatch(float bob) {
        p.setColor(0xFF111111);
        rr(p, 3, 1.8f + bob, 6, 4.1f + bob, 0.4f);
        st.setColor(0xFF111111);
        st.setStrokeWidth(cell * 0.25f);
        cv.drawLine(X(3), Y(2.2f + bob), X(2), Y(1.2f + bob), st);
        cv.drawLine(X(6), Y(2.2f + bob), X(13), Y(1.2f + bob), st);
    }

    private void blush(float bob) {
        p.setColor(0x77FF6F91);
        cv.drawCircle(X(3.6f), Y(4.5f + bob), cell * 0.6f, p);
        cv.drawCircle(X(11.4f), Y(4.5f + bob), cell * 0.6f, p);
    }

    private void tie(float bob) {
        p.setColor(tc(0xFF283593));
        rc(p, 7.1f, 4.9f + bob, 0.8f, 0.5f);
        poly(p, 7.1f, 5.4f + bob, 7.9f, 5.4f + bob, 8.2f, 6.8f + bob, 7.5f, 7.3f + bob, 6.8f, 6.8f + bob);
    }

    private void astro(float bob) {
        rect.set(X(1.4f), Y(bob - 2.8f), X(13.6f), Y(bob + 6.4f));
        p.setColor(0x2290CAF9);
        cv.drawOval(rect, p);
        st.setColor(0xFFECEFF1);
        st.setStrokeWidth(cell * 0.35f);
        cv.drawOval(rect, st);
    }

    private void ninja(float bob) {
        p.setColor(0xFF212121);
        rc(p, 2f, bob + 0.4f, 11, 0.9f);
        poly(p, 13f, bob + 0.5f, 14.8f, bob - 0.4f, 14.6f, bob + 0.7f, 14.9f, bob + 1.8f, 13f, bob + 1.2f);
        p.setColor(0xFFB0BEC5);
        rc(p, 6.5f, bob + 0.5f, 2, 0.7f);
    }

    private void wings(float bob) {
        p.setColor(0xFFF5F5F5);
        poly(p, 2, 2 + bob, -1.8f, bob, -1.4f, 2 + bob, -2.2f, 3.2f + bob, 2, 4.5f + bob);
        poly(p, 13, 2 + bob, 16.8f, bob, 16.4f, 2 + bob, 17.2f, 3.2f + bob, 13, 4.5f + bob);
    }

    private void laser(float bob) {
        if ((SystemClock.uptimeMillis() / 250) % 2 == 0) {
            st.setColor(0xCCFF1744);
            st.setStrokeWidth(cell * 0.3f);
            cv.drawLine(X(4.5f), Y(3.0f + bob), X(-2.5f), Y(3.4f + bob), st);
            cv.drawLine(X(10.5f), Y(3.0f + bob), X(17.5f), Y(3.4f + bob), st);
        }
    }

    private void chain(float bob) {
        st.setColor(0xFFFFC107);
        st.setStrokeWidth(cell * 0.25f);
        path.reset();
        path.moveTo(X(4.2f), Y(5.0f + bob));
        path.quadTo(X(7.5f), Y(7.8f + bob), X(10.8f), Y(5.0f + bob));
        cv.drawPath(path, st);
        p.setColor(0xFFFFC107);
        cv.drawCircle(X(7.5f), Y(6.5f + bob), cell * 0.45f, p);
    }

    private int tc(int def) {
        return curTie != 0 ? curTie : def;
    }

    private void outfit(CrabLook look, float bob, float armL, float armR,
                        boolean walking, int phase, boolean legs) {
        int o = look.outfit;
        int[] main = {0, 0xFF212121, 0xFF1A2A5E, 0xFF6B7078, 0xFF0D0D0D, 0xFF7EC8F2,
                0xFFF8A5C2, 0xFF5E8C61, 0xFF1565C0, 0xFFF5F5F5, 0xFFD32F2F,
                0xFFAD1457, 0xFF90A4AE, 0xFFECEFF1,
                0xFFB71C1C, 0xFF1B5E20, 0xFF1565C0, 0xFFC62828, 0xFFFAFAFA, 0xFF2E7D32};
        if (o < 0 || o >= main.length) return;
        int col = main[o];
        // штаны закрывают ногу целиком, от тела до самой ступни, и при ходьбе тоже
        if (legs) {
            for (int c : new int[]{3, 5, 9, 11}) {
                float len = legH(c, walking, phase);
                p.setColor(o == 9 || o == 10 ? 0xFF37474F : col);
                rc(p, c, 5, 1, len);
                p.setColor(o <= 4 ? 0xFF050505 : 0x55000000);
                rc(p, c, 4.6f + len, 1, 0.4f);
            }
        }
        // куртка: низ тела, бока до плеч и рукава двигаются вместе с телом
        p.setColor(col);
        rc(p, 2, 4.2f + bob, 11, 1.8f);
        rc(p, 2, 2 + bob, 1.2f, 2.3f);
        rc(p, 11.8f, 2 + bob, 1.2f, 2.3f);
        rc(p, 0.6f, 2 + bob + armL, 1.5f, 2);
        rc(p, 12.9f, 2 + bob + armR, 1.5f, 2);
        if (o <= 4) {                      // деловые костюмы и смокинг
            p.setColor(0xFFFFFFFF);
            poly(p, 5.6f, 4.2f + bob, 9.4f, 4.2f + bob, 7.5f, 6 + bob);
            st.setColor(0x66FFFFFF);
            st.setStrokeWidth(cell * 0.15f);
            cv.drawLine(X(5.6f), Y(4.2f + bob), X(7.5f), Y(6 + bob), st);
            cv.drawLine(X(9.4f), Y(4.2f + bob), X(7.5f), Y(6 + bob), st);
            if (o == 4) {
                bowtie(bob - 0.4f);
            } else {
                p.setColor(tc(0xFFC62828));
                poly(p, 7.1f, 4.3f + bob, 7.9f, 4.3f + bob, 8.0f, 5.5f + bob, 7.5f, 6 + bob, 7.0f, 5.5f + bob);
            }
            p.setColor(0xFFFFFFFF);
            rc(p, 10.6f, 4.7f + bob, 1.3f, 0.35f);
        } else if (o == 5 || o == 6) {     // пижамы в горошек
            p.setColor(0xFFFFFFFF);
            for (int i = 0; i < 10; i++) {
                cv.drawCircle(X(2.6f + i * 1.1f), Y((i % 2 == 0 ? 4.7f : 5.5f) + bob), cell * 0.22f, p);
            }
            if ((look.acc & CrabLook.HEAD_MASK) == 0 && (look.acc2 & CrabLook.HEAD2) == 0) {
                p.setColor(hc(col));
                poly(p, 3.5f, bob + 0.1f, 8, bob - 2.4f, 13.5f, bob - 0.6f, 11.5f, bob + 0.1f);
                p.setColor(0xFFFFFFFF);
                rc(p, 3.2f, bob - 0.3f, 8.8f, 0.6f);
                cv.drawCircle(X(13.5f), Y(bob - 0.5f), cell * 0.55f, p);
            }
        } else if (o == 7) {               // худи
            p.setColor(0x33000000);
            rr(p, 5, 5 + bob, 10, 6 + bob, 0.3f);
            p.setColor(0xFFFFFFFF);
            rc(p, 6.4f, 4.2f + bob, 0.25f, 1);
            rc(p, 8.4f, 4.2f + bob, 0.25f, 1);
        } else if (o == 8) {               // супергерой
            p.setColor(0xFFFFD600);
            poly(p, 6, 4.4f + bob, 9, 4.4f + bob, 7.5f, 6 + bob);
            p.setColor(0xFFD32F2F);
            rc(p, 2, 5.5f + bob, 11, 0.5f);
        } else if (o == 9) {               // доктор
            p.setColor(0xFFB0BEC5);
            rc(p, 7.4f, 4.2f + bob, 0.2f, 1.8f);
            p.setColor(0xFFE53935);
            rc(p, 10, 4.9f + bob, 1.4f, 0.4f);
            rc(p, 10.5f, 4.4f + bob, 0.4f, 1.4f);
        } else if (o == 11) {              // кимоно
            p.setColor(0xFFFFC107);
            rc(p, 2, 5.3f + bob, 11, 0.6f);
            p.setColor(0xFFFFFFFF);
            poly(p, 5.8f, 4.2f + bob, 7.5f, 5.4f + bob, 9.2f, 4.2f + bob, 8.4f, 4.2f + bob, 7.5f, 4.9f + bob, 6.6f, 4.2f + bob);
            for (int i = 0; i < 4; i++) dot(0xFFFFB6C1, 3.2f + i * 2.8f, 4.8f + bob, 0.25f);
        } else if (o == 12) {              // рыцарь
            p.setColor(0xFFCFD8DC);
            rc(p, 2.4f, 4.4f + bob, 10.2f, 0.4f);
            rc(p, 7.3f, 4.2f + bob, 0.4f, 1.8f);
            p.setColor(0xFF546E7A);
            for (int i = 0; i < 5; i++) dot(0xFF546E7A, 3.2f + i * 2.2f, 5.6f + bob, 0.22f);
        } else if (o >= 14) {             // новогодние наряды
            xmasOutfit(o, bob);
        } else if (o == 13) {              // космонавт
            p.setColor(0xFFFF6D00);
            rc(p, 2, 5.2f + bob, 11, 0.5f);
            p.setColor(0xFF1565C0);
            rr(p, 9.6f, 4.4f + bob, 11.6f, 5.0f + bob, 0.2f);
            dot(0xFFE53935, 4, 4.8f + bob, 0.3f);
        } else {                           // спортивная форма
            p.setColor(0xFFFFFFFF);
            rc(p, 2, 4.6f + bob, 11, 0.3f);
            rc(p, 7.2f, 5.0f + bob, 0.6f, 1);
        }
    }

    private void bow(float bob) {
        p.setColor(0xFFEC407A);
        poly(p, 10.5f, bob - 0.6f, 8.9f, bob - 1.6f, 8.9f, bob + 0.4f);
        poly(p, 10.5f, bob - 0.6f, 12.1f, bob - 1.6f, 12.1f, bob + 0.4f);
        cv.drawCircle(X(10.5f), Y(bob - 0.6f), cell * 0.4f, p);
    }

    private void beard(float bob) {
        p.setColor(0xFFECEFF1);
        poly(p, 4.8f, 4.5f + bob, 10.2f, 4.5f + bob, 9.4f, 6.6f + bob, 7.5f, 7.6f + bob, 5.6f, 6.6f + bob);
    }

    private void chef(float bob) {
        p.setColor(hc(0xFFFAFAFA));
        cv.drawCircle(X(5.6f), Y(bob - 2.0f), cell * 1.2f, p);
        cv.drawCircle(X(7.5f), Y(bob - 2.6f), cell * 1.4f, p);
        cv.drawCircle(X(9.4f), Y(bob - 2.0f), cell * 1.2f, p);
        rc(p, 4.8f, bob - 1.8f, 5.4f, 1.9f);
    }

    private void dot(int color, float x, float y, float r) {
        p.setColor(color);
        cv.drawCircle(X(x), Y(y), cell * r, p);
    }

    private void propeller(float bob) {
        p.setColor(0xFFE53935);
        poly(p, 4, bob + 0.1f, 5, bob - 1.5f, 7.5f, bob - 1.7f, 7.5f, bob + 0.1f);
        p.setColor(0xFF1E88E5);
        poly(p, 7.5f, bob + 0.1f, 7.5f, bob - 1.7f, 10, bob - 1.5f, 11, bob + 0.1f);
        p.setColor(0xFFFDD835);
        rc(p, 3.6f, bob - 0.25f, 7.8f, 0.45f);
        rc(p, 7.35f, bob - 2.4f, 0.3f, 0.8f);
        float len = 0.4f + 2.2f * Math.abs((float) Math.sin(SystemClock.uptimeMillis() / 90.0));
        p.setColor(0xFF43A047);
        rr(p, 7.5f - len, bob - 2.75f, 7.5f, bob - 2.3f, 0.2f);
        p.setColor(0xFFFB8C00);
        rr(p, 7.5f, bob - 2.75f, 7.5f + len, bob - 2.3f, 0.2f);
    }

    private void cowboy(float bob) {
        p.setColor(hc(0xFF8D5524));
        rr(p, 4.5f, bob - 2.4f, 10.5f, bob, 0.8f);
        rr(p, 1.8f, bob - 0.5f, 13.2f, bob + 0.3f, 0.4f);
        p.setColor(0xFF4E2A0E);
        rc(p, 4.5f, bob - 0.9f, 6, 0.4f);
    }

    private void sweatband(float bob) {
        p.setColor(0xFF00BFA5);
        rc(p, 2, bob + 0.5f, 11, 0.8f);
        p.setColor(0xFFFFFFFF);
        rc(p, 2, bob + 0.8f, 11, 0.2f);
    }

    private void medMask(float bob) {
        st.setColor(0xFFFFFFFF);
        st.setStrokeWidth(cell * 0.15f);
        cv.drawLine(X(2), Y(3.6f + bob), X(5), Y(4.4f + bob), st);
        cv.drawLine(X(13), Y(3.6f + bob), X(10), Y(4.4f + bob), st);
        p.setColor(0xFFB3E5FC);
        rr(p, 5, 4.2f + bob, 10, 5.9f + bob, 0.4f);
    }

    private void heart(float x, float y) {
        dot(0xFFE91E63, x - 0.6f, y, 0.8f);
        dot(0xFFE91E63, x + 0.6f, y, 0.8f);
        poly(p, x - 1.35f, y + 0.3f, x + 1.35f, y + 0.3f, x, y + 1.7f);
    }

    private void heartGlasses(float bob) {
        heart(4.5f, 2.5f + bob);
        heart(10.5f, 2.5f + bob);
        p.setColor(0xFFE91E63);
        rc(p, 5.8f, 2.4f + bob, 3.4f, 0.3f);
    }

    private void earrings(float bob) {
        dot(0xFFFFD700, 2.1f, 4.6f + bob, 0.38f);
        dot(0xFFFFD700, 12.9f, 4.6f + bob, 0.38f);
    }

    private void medal(float bob) {
        p.setColor(0xFF1E88E5);
        poly(p, 9.8f, 4.4f + bob, 11.4f, 4.4f + bob, 10.6f, 5.5f + bob);
        dot(0xFFFFC107, 10.6f, 5.6f + bob, 0.55f);
    }

    private void backpack(float bob) {
        p.setColor(0xFF2E7D32);
        rr(p, 0.6f, bob - 1.0f, 14.4f, 5.4f + bob, 1.2f);
    }

    private void balloon(float bob) {
        float sway = (float) Math.sin(SystemClock.uptimeMillis() / 600.0) * 0.4f;
        st.setColor(0xFFEEEEEE);
        st.setStrokeWidth(cell * 0.12f);
        cv.drawLine(X(14), Y(2.5f + bob), X(14 + sway), Y(-1.2f), st);
        p.setColor(0xFFFF5252);
        rect.set(X(12.8f + sway), Y(-4.0f), X(15.2f + sway), Y(-1.1f));
        cv.drawOval(rect, p);
    }

    private void jetpack(float bob) {
        p.setColor(0xFF90A4AE);
        rr(p, 0f, bob - 1.4f, 2.6f, 5.6f + bob, 0.8f);
        rr(p, 12.4f, bob - 1.4f, 15f, 5.6f + bob, 0.8f);
        float f = 1 + (SystemClock.uptimeMillis() / 90 % 3) * 0.5f;
        p.setColor(0xFFFF9100);
        poly(p, 0.4f, 5.6f + bob, 2.2f, 5.6f + bob, 1.3f, 5.6f + f + bob);
        poly(p, 12.8f, 5.6f + bob, 14.6f, 5.6f + bob, 13.7f, 5.6f + f + bob);
    }

    private void fire(float bob) {
        long t = SystemClock.uptimeMillis();
        for (int i = 0; i < 7; i++) {
            float x = 1 + i * 2.15f;
            float top = -1.6f - (float) Math.abs(Math.sin(t / 160.0 + i * 1.9)) * 1.6f;
            p.setColor(i % 2 == 0 ? 0xCCFF6D00 : 0xCCFFD600);
            poly(p, x - 1.4f, 4 + bob, x, top + bob, x + 1.4f, 4 + bob);
        }
    }

    private void diamondCrown(float bob) {
        p.setColor(0xFF80DEEA);
        poly(p, 3.8f, bob, 3.8f, bob - 2.4f, 5.6f, bob - 1.3f, 7.5f, bob - 3.0f,
                9.4f, bob - 1.3f, 11.2f, bob - 2.4f, 11.2f, bob);
        dot(0xFFFFFFFF, 7.5f, bob - 0.7f, 0.4f);
        dot(0xFFE040FB, 5.4f, bob - 0.5f, 0.3f);
        dot(0xFFE040FB, 9.6f, bob - 0.5f, 0.3f);
    }

    private void rainbowHalo(float bob) {
        st.setColor(rgbColor());
        st.setStrokeWidth(cell * 0.5f);
        rect.set(X(4.2f), Y(bob - 3.5f), X(10.8f), Y(bob - 2.2f));
        cv.drawOval(rect, st);
    }

    private void saber(float y) {
        st.setColor(0x6600E5FF);
        st.setStrokeWidth(cell * 0.9f);
        cv.drawLine(X(14.2f), Y(2.4f + y), X(15.9f), Y(-2.4f + y), st);
        st.setColor(0xFFE0FFFF);
        st.setStrokeWidth(cell * 0.3f);
        cv.drawLine(X(14.2f), Y(2.4f + y), X(15.9f), Y(-2.4f + y), st);
        st.setColor(0xFF607D8B);
        st.setStrokeWidth(cell * 0.55f);
        cv.drawLine(X(13.7f), Y(3.4f + y), X(14.2f), Y(2.4f + y), st);
    }

    private void sailor(float bob) {
        p.setColor(0xFFFFFFFF);
        rr(p, 3.6f, bob - 1.6f, 11.4f, bob + 0.1f, 0.5f);
        p.setColor(0xFF1A237E);
        rc(p, 3.4f, bob - 0.5f, 8.2f, 0.5f);
        p.setColor(0xFF111111);
        rc(p, 3.2f, bob - 0.1f, 8.6f, 0.35f);
        dot(0xFFFFC107, 7.5f, bob - 0.9f, 0.3f);
    }

    private void beanie(float bob) {
        p.setColor(hc(0xFF7E57C2));
        rr(p, 3.6f, bob - 2.0f, 11.4f, bob + 0.1f, 1.0f);
        p.setColor(0x55000000);
        rc(p, 3.4f, bob - 0.6f, 8.2f, 0.7f);
        dot(0xFFFFFFFF, 7.5f, bob - 2.3f, 0.6f);
    }

    private void beret(float bob) {
        p.setColor(hc(0xFFC62828));
        rect.set(X(3.2f), Y(bob - 1.5f), X(12.2f), Y(bob + 0.2f));
        cv.drawOval(rect, p);
        rc(p, 7.3f, bob - 1.8f, 0.4f, 0.4f);
    }

    private void glasses3d(float bob) {
        p.setColor(0xAAFF1744);
        rr(p, 3, 1.8f + bob, 6, 4.1f + bob, 0.3f);
        p.setColor(0xAA00E5FF);
        rr(p, 9, 1.8f + bob, 12, 4.1f + bob, 0.3f);
        p.setColor(0xFF111111);
        rc(p, 6, 2.4f + bob, 3, 0.4f);
    }

    private void fangs(float bob) {
        p.setColor(0xFFFFFFFF);
        poly(p, 5.6f, 4.8f + bob, 6.4f, 4.8f + bob, 6.0f, 5.8f + bob);
        poly(p, 8.6f, 4.8f + bob, 9.4f, 4.8f + bob, 9.0f, 5.8f + bob);
    }

    private void dizzy(float bob) {
        double t = SystemClock.uptimeMillis() / 300.0;
        for (int i = 0; i < 3; i++) {
            double a = t + i * 2.09;
            dot(0xFFFFEB3B, 7.5f + (float) Math.cos(a) * 4f, bob - 2.4f + (float) Math.sin(a) * 0.8f, 0.35f);
        }
    }

    private void headset(float bob) {
        st.setColor(0xFF37474F);
        st.setStrokeWidth(cell * 0.4f);
        rect.set(X(2.6f), Y(bob - 2.4f), X(12.4f), Y(bob + 2.4f));
        cv.drawArc(rect, 180, 180, false, st);
        p.setColor(0xFF263238);
        rr(p, 1.7f, bob + 0.4f, 2.8f, bob + 2.2f, 0.3f);
        rr(p, 12.2f, bob + 0.4f, 13.3f, bob + 2.2f, 0.3f);
        cv.drawLine(X(2.2f), Y(bob + 2.2f), X(4f), Y(4.4f + bob), st);
        dot(0xFFE53935, 4f, 4.4f + bob, 0.3f);
    }

    private void pearls(float bob) {
        for (int i = 0; i < 7; i++) {
            dot(0xFFFFFFFF, 4.6f + i * 0.9f, 4.9f + bob + (float) Math.sin(i / 6f * Math.PI) * 0.9f, 0.3f);
        }
    }

    private void umbrella(float bob) {
        st.setColor(0xFF5D4037);
        st.setStrokeWidth(cell * 0.2f);
        cv.drawLine(X(14.2f), Y(2.8f + bob), X(14.2f), Y(bob - 1.6f), st);
        p.setColor(0xFFE53935);
        rect.set(X(11.8f), Y(bob - 3.8f), X(16.6f), Y(bob - 0.4f));
        cv.drawArc(rect, 180, 180, true, p);
    }

    private void dragon(float bob) {
        p.setColor(0xFF6A1B9A);
        poly(p, 2, 2.5f + bob, -3.5f, bob - 2.5f, -2.2f, bob + 0.8f, -3.4f, bob + 2.4f, -1, bob + 3.2f, 2, 4.5f + bob);
        poly(p, 13, 2.5f + bob, 18.5f, bob - 2.5f, 17.2f, bob + 0.8f, 18.4f, bob + 2.4f, 16, bob + 3.2f, 13, 4.5f + bob);
    }

    private void galaxy(float bob) {
        double t = SystemClock.uptimeMillis() / 1500.0;
        for (int i = 0; i < 10; i++) {
            double a = t + i * 0.63;
            dot(i % 2 == 0 ? 0xFFFFFFFF : 0xFF80D8FF, 7.5f + (float) Math.cos(a) * 9f,
                    2.5f + bob + (float) Math.sin(a) * 6f, 0.25f + 0.1f * (i % 3));
        }
    }

    private void lightning(float bob) {
        if ((SystemClock.uptimeMillis() / 200) % 2 == 0) return;
        p.setColor(0xFFFFEB3B);
        poly(p, 10.8f, bob - 3.8f, 9.2f, bob - 1.8f, 10.3f, bob - 1.8f, 9.0f, bob + 0.4f,
                11.8f, bob - 2.2f, 10.7f, bob - 2.2f);
    }

    private void robotEyes(float bob) {
        p.setColor(0xFFFF1744);
        rc(p, 3.7f, 2.4f + bob, 2.6f, 1.2f);
        rc(p, 8.7f, 2.4f + bob, 2.6f, 1.2f);
        p.setColor(0xFF90A4AE);
        rc(p, 7.4f, bob - 1.6f, 0.2f, 1.7f);
        dot((SystemClock.uptimeMillis() / 400) % 2 == 0 ? 0xFFFF1744 : 0xFF880E4F, 7.5f, bob - 1.8f, 0.4f);
    }

    // ---------- новогодняя коллекция
    private void xmasOutfit(int o, float bob) {
        if (o == 14) {                     // свитер с оленем
            p.setColor(0xFFFFFFFF);
            rc(p, 2, 4.5f + bob, 11, 0.35f);
            p.setColor(0xFF6D4C41);
            poly(p, 6.5f, 4.95f + bob, 8.5f, 4.95f + bob, 7.5f, 6 + bob);
            dot(0xFFE53935, 7.5f, 5.85f + bob, 0.22f);
        } else if (o == 15) {              // свитер с ёлкой
            p.setColor(0xFF66BB6A);
            poly(p, 7.5f, 4.3f + bob, 6.4f, 5.9f + bob, 8.6f, 5.9f + bob);
            dot(0xFFFFD600, 7.5f, 4.3f + bob, 0.2f);
            p.setColor(0xFFFFFFFF);
            rc(p, 2, 4.2f + bob, 11, 0.3f);
        } else if (o == 16) {              // свитер со снежинками
            p.setColor(0xFFFFFFFF);
            rc(p, 2, 4.8f + bob, 11, 0.3f);
            for (int i = 0; i < 5; i++) dot(0xFFFFFFFF, 3.3f + i * 2.1f, 5.5f + bob, 0.25f);
        } else if (o == 17) {              // Дед Мороз
            p.setColor(0xFFFFFFFF);
            rc(p, 2, 4.2f + bob, 11, 0.45f);
            p.setColor(0xFF212121);
            rc(p, 2, 5.2f + bob, 11, 0.7f);
            p.setColor(0xFFFFD600);
            rc(p, 7, 5.1f + bob, 1, 0.9f);
        } else if (o == 18) {              // снеговик
            for (int i = 0; i < 3; i++) dot(0xFF212121, 7.5f, 4.5f + i * 0.7f + bob, 0.2f);
            p.setColor(0xFFFF7043);
            rc(p, 3.3f, 5.3f + bob, 1.2f, 0.3f);
        } else {                           // эльф
            p.setColor(0xFFD32F2F);
            rc(p, 2, 4.2f + bob, 11, 0.4f);
            p.setColor(0xFFFFD600);
            for (int i = 0; i < 5; i++) dot(0xFFFFD600, 3.3f + i * 2.1f, 5.4f + bob, 0.25f);
        }
    }

    private void xmasAcc(CrabLook look, float bob) {
        long t = SystemClock.uptimeMillis();
        if (look.has4(CrabLook.XSOCKS)) {
            for (int c : new int[]{3, 5, 9, 11}) {
                p.setColor(0xFFD32F2F);
                rc(p, c, 6.2f, 1, 0.4f);
                p.setColor(0xFFFFFFFF);
                rc(p, c, 6.6f, 1, 0.4f);
            }
        }
        if (look.has4(CrabLook.ELF)) {
            p.setColor(0xFF2E7D32);
            poly(p, 3.5f, bob + 0.2f, 7.5f, bob - 3f, 11.5f, bob + 0.2f);
            p.setColor(0xFFD32F2F);
            rc(p, 3.3f, bob - 0.3f, 8.4f, 0.6f);
            dot(0xFFFFD600, 7.5f, bob - 3.2f, 0.5f);
        }
        if (look.has4(CrabLook.ANTLERS)) {
            st.setColor(0xFF6D4C41);
            st.setStrokeWidth(cell * 0.4f);
            cv.drawLine(X(4.5f), Y(bob), X(3.5f), Y(bob - 2f), st);
            cv.drawLine(X(3.9f), Y(bob - 1f), X(2.6f), Y(bob - 1.6f), st);
            cv.drawLine(X(10.5f), Y(bob), X(11.5f), Y(bob - 2f), st);
            cv.drawLine(X(11.1f), Y(bob - 1f), X(12.4f), Y(bob - 1.6f), st);
        }
        if (look.has4(CrabLook.ICECROWN)) {
            p.setColor(0xFFB3E5FC);
            rc(p, 4, bob - 1.0f, 7, 1.0f);
            poly(p, 4, bob - 1.0f, 4.7f, bob - 2.3f, 5.4f, bob - 1.0f);
            poly(p, 6.6f, bob - 1.0f, 7.5f, bob - 2.8f, 8.4f, bob - 1.0f);
            poly(p, 9.6f, bob - 1.0f, 10.3f, bob - 2.3f, 11, bob - 1.0f);
            dot(0xFFFFFFFF, 7.5f, bob - 0.5f, 0.2f);
        }
        if (look.has4(CrabLook.EARMUFFS)) {
            p.setColor(0xFF880E4F);
            rc(p, 2.4f, bob - 0.4f, 10.2f, 0.4f);
            dot(0xFFE91E63, 2.2f, 2.3f + bob, 1.0f);
            dot(0xFFE91E63, 12.8f, 2.3f + bob, 1.0f);
        }
        if (look.has4(CrabLook.STAR)) {
            p.setColor(0xFFFFD600);
            poly(p, 7.5f, bob - 2.8f, 8.0f, bob - 1.6f, 9.1f, bob - 1.6f, 8.2f, bob - 0.9f, 8.5f, bob + 0.1f,
                    7.5f, bob - 0.5f, 6.5f, bob + 0.1f, 6.8f, bob - 0.9f, 5.9f, bob - 1.6f, 7.0f, bob - 1.6f);
        }
        if (look.has4(CrabLook.MITTENS)) {
            dot(0xFFD32F2F, 1.0f, 4.1f + bob, 0.9f);
            dot(0xFFD32F2F, 14.0f, 4.1f + bob, 0.9f);
        }
        if (look.has4(CrabLook.CANDY)) {
            p.setColor(0xFFFFFFFF);
            rc(p, 14.4f, 3.6f + bob, 0.5f, 2.8f);
            rc(p, 13.9f, 3.3f + bob, 1.0f, 0.5f);
            p.setColor(0xFFD32F2F);
            rc(p, 14.4f, 4.2f + bob, 0.5f, 0.4f);
            rc(p, 14.4f, 5.1f + bob, 0.5f, 0.4f);
        }
        if (look.has4(CrabLook.GARLAND)) {
            int[] cols = {0xFFFF1744, 0xFFFFEA00, 0xFF00E676, 0xFF2979FF};
            st.setColor(0xFF2E7D32);
            st.setStrokeWidth(cell * 0.12f);
            cv.drawLine(X(2.5f), Y(5.2f + bob), X(12.5f), Y(5.5f + bob), st);
            for (int i = 0; i < 7; i++) {
                dot(cols[(int) ((t / 400 + i) % 4)], 2.8f + i * 1.5f, 5.3f + bob + (i % 2) * 0.25f, 0.28f);
            }
        }
        if (look.has4(CrabLook.GIFT)) {
            p.setColor(0xFFD32F2F);
            rc(p, 12.6f, 5.2f, 1.8f, 1.6f);
            p.setColor(0xFFFFD600);
            rc(p, 13.3f, 5.2f, 0.4f, 1.6f);
            rc(p, 12.6f, 5.9f, 1.8f, 0.3f);
        }
        if (look.has4(CrabLook.CARROT)) {
            p.setColor(0xFFFF7043);
            poly(p, 7.0f, 3.5f + bob, 8.0f, 3.5f + bob, 7.5f, 4.7f + bob);
        }
        if (look.has4(CrabLook.FLAKES)) {
            for (int i = 0; i < 6; i++) {
                double a = t / 900.0 + i * 1.047;
                dot(0xFFFFFFFF, 7.5f + (float) Math.cos(a) * 7.2f, 2.8f + (float) Math.sin(a) * 3.6f + bob, 0.28f);
            }
        }
    }
}
