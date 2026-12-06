package com.crab.overlay;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.provider.Settings;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Текстовые команды Клоду (тройной тап по нему). */
final class Commands {
    interface Host {
        void say(String s);

        void toggleSleep();

        void togglePin();

        void stop();

        String stats();
    }

    private static final String[][] ALIAS = {{"ютуб", "youtube"}, {"телеграм", "telegram"},
            {"телега", "telegram"}, {"впн", "vpn"}, {"ватсап", "whatsapp"}, {"вацап", "whatsapp"},
            {"тикток", "tiktok"}, {"тик ток", "tiktok"}, {"инстаграм", "instagram"}, {"инста", "instagram"},
            {"хром", "chrome"}, {"браузер", "chrome"}, {"гугл", "google"}, {"карты", "maps"},
            {"почта", "gmail"}, {"дискорд", "discord"}, {"ибис", "ibis"}, {"спотифай", "spotify"},
            {"яндекс", "yandex"}, {"вк", "vk"}, {"майнкрафт", "minecraft"}, {"роблокс", "roblox"},
            {"гд", "geometry"}, {"геометри даш", "geometry"}, {"геометрия даш", "geometry"},
            {"калькулятор", "calc"}, {"галерея", "gallery"}, {"фото", "photos"}, {"часы", "clock"},
            {"контакты", "contact"}, {"телефон", "phone"}, {"камера", "camera"}, {"музыка", "music"}};
    private static final String[] OPEN_VERBS = {"открой", "запусти", "включи", "открыть", "запустить", "open"};

    private Commands() {
    }

    private static String alias(String q) {
        for (String[] a : ALIAS) if (q.equals(a[0])) return a[1];
        return null;
    }

    private static Intent find(Context c, String q) {
        PackageManager pm = c.getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        String al = alias(q);
        ResolveInfo best = null;
        int top = 0;
        for (ResolveInfo ri : apps) {
            String label = ri.loadLabel(pm).toString().toLowerCase(Locale.ROOT);
            String pkg = ri.activityInfo.packageName.toLowerCase(Locale.ROOT);
            int score = 0;
            if (label.equals(q) || (al != null && label.equals(al))) score = 3;
            else if (label.contains(q) || (al != null && (label.contains(al) || pkg.contains(al)))) score = 2;
            else if (q.matches("[a-z0-9.]+") && pkg.contains(q)) score = 1;
            if (score > top) {
                top = score;
                best = ri;
            }
        }
        if (best == null) return null;
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(best.activityInfo.packageName, best.activityInfo.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    private static void launch(Context c, Handler h, Intent i) {
        h.postDelayed(() -> {
            try {
                c.startActivity(i);
            } catch (Exception ignored) {
            }
        }, 900);
    }

    private static boolean open(Context c, Handler h, Host host, String name, String reply) {
        Intent i = find(c, name.trim());
        if (i == null) {
            host.say("Не нашёл «" + name.trim() + "»");
            return false;
        }
        host.say(reply);
        launch(c, h, i);
        return true;
    }

    static void run(Context c, Handler h, String raw, Host host) {
        String t = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT).replaceAll("[.!?]+$", "");
        if (t.isEmpty()) return;
        if (t.startsWith("нарисуй") || t.startsWith("рисуй") || t.startsWith("draw")) {
            draw(c, h, t.replaceFirst("^(нарисуй|рисуй|draw)\\s*", ""), host);
            return;
        }
        if (t.startsWith("играй в ") || t.startsWith("поиграй в ")) {
            String game = t.replaceFirst("^(поиграй|играй) в ", "");
            open(c, h, host, game, "Открываю. Играть сам пока не умею");
            return;
        }
        for (String v : OPEN_VERBS) {
            if (t.startsWith(v + " ")) {
                open(c, h, host, t.substring(v.length() + 1), "есть сэр");
                return;
            }
        }
        if (t.contains("час") || t.contains("время")) {
            Calendar k = Calendar.getInstance();
            host.say(String.format(Locale.US, "Сейчас %02d:%02d", k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE)));
        } else if (t.contains("батаре") || t.contains("заряд")) {
            host.say(host.stats());
        } else if (t.equals("спи") || t.contains("спать")) {
            host.say("есть сэр");
            host.toggleSleep();
        } else if (t.contains("закрепись") || t.equals("стой")) {
            host.say("есть сэр");
            host.togglePin();
        } else if (t.contains("выключись") || t.contains("уйди")) {
            host.say("Пока!");
            h.postDelayed(host::stop, 1200);
        } else {
            host.say("Не понял команду");
        }
    }

    private static void draw(Context c, Handler h, String what, Host host) {
        String key = Shapes.pick(what);
        if (key == null) {
            host.say("Умею: " + Shapes.LIST);
            return;
        }
        Intent ibis = null;
        for (String pkg : new String[]{"jp.ne.ibis.ibispaintx.app", "jp.ne.ibis.ibispaint"}) {
            ibis = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (ibis != null) break;
        }
        if (ibis == null) {
            host.say("ibisPaint не установлен");
            return;
        }
        if (DrawService.instance == null) {
            host.say("Включи «Помощник Клода»");
            try {
                c.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) {
            }
            return;
        }
        host.say("есть сэр");
        launch(c, h, ibis.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        h.postDelayed(() -> {
            if (DrawService.instance != null) DrawService.instance.drawShape(key);
        }, 5000);
    }
}
