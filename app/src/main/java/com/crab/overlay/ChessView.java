package com.crab.overlay;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Random;

public class ChessView extends View {
    private static final String[] GLYPH = {"", "♟", "♞", "♝", "♜", "♛", "♚"};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private final Random rnd = new Random();
    private Chess game = new Chess();
    private ArrayList<int[]> legal = game.moves();
    private int selected = -1;
    private int[] last;
    private boolean thinking;
    static final int EASY = 0, MEDIUM = 1, HARD = 2, LEARN = 3, TWO = 4;
    private static final String[] TITLES = {"Лёгкий", "Средний", "Сложный", "Claude учится", "Вдвоём"};
    private final ArrayList<int[]> history = new ArrayList<>();
    private SharedPreferences sp;
    private Brain brain = new Brain();
    private int mode = MEDIUM;
    private boolean finished;
    private String resigned;

    public ChessView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        p.setTextAlign(Paint.Align.CENTER);
        sp = c.getSharedPreferences("crab", Context.MODE_PRIVATE);
    }

    /** Брошенная партия тоже идёт в память, даже если приложение закрыли посреди игры. */
    private void learnAbandoned() {
        java.util.List<int[]> old = Brain.unpack(sp.getString("chess_pending", ""));
        if (old.isEmpty()) return;
        Brain b = Brain.load(sp.getString("chess_brain", ""));
        b.learn(old, Brain.lean(old.get(old.size() - 1)));
        sp.edit().putString("chess_brain", b.save()).remove("chess_pending").apply();
    }

    void restart(int newMode) {
        learnAbandoned();
        mode = newMode;
        brain = Brain.load(sp.getString("chess_brain", ""));
        game = new Chess();
        legal = game.moves();
        history.clear();
        selected = -1;
        last = null;
        thinking = false;
        finished = false;
        resigned = null;
        invalidate();
    }

    void again() {
        restart(mode);
    }

    void resign() {
        if (finished || history.isEmpty()) return;
        int loser = mode == TWO ? game.side : 1;
        resigned = loser == 1 ? "Белые сдались" : "Чёрные сдались";
        thinking = false;
        end(-loser);
        legal = new ArrayList<>();
        invalidate();
    }

    private void end(int result) {
        if (finished) return;
        finished = true;
        brain = Brain.load(sp.getString("chess_brain", ""));
        float score = result != 0 || history.isEmpty() ? result
                : Brain.lean(history.get(history.size() - 1));
        brain.learn(history, score);
        sp.edit().putString("chess_brain", brain.save()).remove("chess_pending").apply();
    }

    private void play(int[] m) {
        game.move(m);
        history.add(game.b.clone());
        sp.edit().putString("chess_pending", Brain.pack(history)).apply();
        legal = game.moves();
        last = m;
        selected = -1;
        if (legal.isEmpty()) end(game.inCheck(game.side) ? -game.side : 0);
        invalidate();
    }

    private void crabTurn() {
        thinking = true;
        final Chess started = game;
        final Chess copy = new Chess(game);
        final int level = mode;
        if (level == LEARN) copy.brain = Brain.load(sp.getString("chess_brain", ""));
        final int games = brain.games;
        new Thread(() -> {
            int[] m;
            if (level == EASY) m = copy.best(rnd, 0, 150, 35);
            else if (level == MEDIUM) m = copy.best(rnd, 1, 25, 5);
            else if (level == HARD) m = copy.best(rnd, 3, 0, 0);
            else m = copy.best(rnd, games < 3 ? 1 : 2, Math.max(5, 80 - games * 5), Math.max(0, 15 - games));
            final int[] move = m;
            postDelayed(() -> {
                if (game != started || finished) return;   // партию уже начали заново
                thinking = false;
                if (move != null) play(move);
            }, 400);
        }).start();
    }

    private float size() {
        return Math.min(getWidth(), getHeight() - 44 * d) / 8f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
        if (thinking || legal.isEmpty()) return true;
        float s = size(), ox = (getWidth() - 8 * s) / 2f;
        int x = (int) Math.floor((e.getX() - ox) / s), y = (int) Math.floor(e.getY() / s);
        if (x < 0 || y < 0 || x > 7 || y > 7) return true;
        int sq = y * 8 + x;
        for (int[] m : legal) {
            if (m[0] == selected && m[1] == sq) {
                play(m);
                if (mode != TWO && !legal.isEmpty()) crabTurn();
                return true;
            }
        }
        selected = game.b[sq] * game.side > 0 ? sq : -1;
        invalidate();
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = size(), ox = (getWidth() - 8 * s) / 2f;
        for (int i = 0; i < 64; i++) {
            float l = ox + (i % 8) * s, t = (i / 8) * s;
            boolean mark = i == selected || (last != null && (i == last[0] || i == last[1]));
            p.setColor(mark ? 0xFFD97757 : ((i % 8 + i / 8) % 2 == 0 ? 0xFFF0D9B5 : 0xFFB58863));
            c.drawRect(l, t, l + s, t + s, p);
            int v = game.b[i];
            if (v != 0) {
                String g = GLYPH[Math.abs(v)] + "︎";
                p.setTextSize(s * 0.78f);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2 * d);
                p.setColor(v > 0 ? 0xFF222222 : 0xFFDDDDDD);
                c.drawText(g, l + s / 2, t + s * 0.78f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(v > 0 ? 0xFFFFFFFF : 0xFF111111);
                c.drawText(g, l + s / 2, t + s * 0.78f, p);
            }
        }
        p.setColor(0x8832A852);
        for (int[] m : legal) {
            if (m[0] == selected) c.drawCircle(ox + (m[1] % 8 + 0.5f) * s, (m[1] / 8 + 0.5f) * s, s * 0.16f, p);
        }
        String text;
        if (resigned != null) {
            text = resigned;
        } else if (legal.isEmpty()) {
            text = !game.inCheck(game.side) ? "Пат. Ничья"
                    : "Мат! Победили " + (game.side == 1 ? "чёрные" : "белые");
        } else if (thinking) {
            text = "Клод думает…";
        } else {
            text = "Ход " + (game.side == 1 ? "белых" : "чёрных") + (game.inCheck(game.side) ? " — шах!" : "");
        }
        text = TITLES[mode] + (mode == LEARN ? " (партий: " + brain.games + ")" : "") + " • " + text;
        p.setColor(0xFFFFFFFF);
        p.setTextSize(14 * d);
        c.drawText(text, getWidth() / 2f, 8 * s + 28 * d, p);
    }
}
