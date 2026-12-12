package com.crab.overlay;

import android.content.SharedPreferences;
import android.util.Base64;

public class CrabLook {
    public static final int EARS = 1;
    public static final int GLASSES = 2;
    public static final int SUNGLASSES = 4;
    public static final int PIRATE = 8;
    public static final int STOCKINGS = 16;
    public static final int BOWTIE = 32;
    public static final int CROWN = 64;
    public static final int HEADPHONES = 128;
    public static final int TOPHAT = 256;
    public static final int WIZARD = 512;
    public static final int SANTA = 1024;
    public static final int SCARF = 2048;
    public static final int MUSTACHE = 4096;
    public static final int CAP = 1 << 18;
    public static final int FLOWER = 1 << 19;
    public static final int EYEPATCH = 1 << 20;
    public static final int BLUSH = 1 << 21;
    public static final int TIE = 1 << 22;
    public static final int BOW = 1 << 28;
    public static final int BEARD = 1 << 29;
    public static final int CHEF = 1 << 30;
    // developer-only
    public static final int MILITARY = 8192;
    public static final int HALO = 16384;
    public static final int HORNS = 32768;
    public static final int MONOCLE = 65536;
    public static final int CAPE = 131072;
    public static final int ASTRO = 1 << 23;
    public static final int NINJA = 1 << 24;
    public static final int WINGS = 1 << 25;
    public static final int LASER = 1 << 26;
    public static final int CHAIN = 1 << 27;

    public static final int DEV_MASK = MILITARY | HALO | HORNS | MONOCLE | CAPE
            | ASTRO | NINJA | WINGS | LASER | CHAIN;
    public static final int HEAD_MASK = EARS | PIRATE | CROWN | HEADPHONES | TOPHAT | WIZARD
            | SANTA | MILITARY | HALO | HORNS | CAP | FLOWER | ASTRO | NINJA | BOW | CHEF;
    public static final int DEFAULT_COLOR = 0xFFD97757;

    public int color = DEFAULT_COLOR;
    public int acc = 0;
    public int flag = 0;      // 0 none, 1 CZ, 2 UA, 3 RU, 4 KZ
    public boolean rgb = false;
    public int scarfColor = 0, sockColor = 0, hatColor = 0;   // 0 = default
    public String name = "Clawd";
    public static final int PROP = 1, COWBOY = 2, SWEATBAND = 4, MEDMASK = 8, HEARTGLASS = 16,
            EARRINGS = 32, MEDAL = 64, BACKPACK = 128, BALLOON = 256;
    public static final int JETPACK = 512, DIAMOND = 1024, SABER = 2048, FIRE = 4096, RAINBOW = 8192;
    public static final int HEAD2 = PROP | COWBOY | DIAMOND;
    public static final int DEV2_MASK = JETPACK | DIAMOND | SABER | FIRE | RAINBOW;
    public int acc2 = 0, acc3 = 0, acc4 = 0;
    public static final int ELF = 1, ANTLERS = 2, ICECROWN = 4, MITTENS = 8, EARMUFFS = 16, CANDY = 32,
            GARLAND = 64, GIFT = 128, STAR = 256, CARROT = 512, FLAKES = 1024, XSOCKS = 2048;
    public static final int HEAD4 = ELF | ANTLERS | ICECROWN | EARMUFFS | STAR;
    public static final int SAILOR = 1, BEANIE = 2, BERET = 4, GLASSES3D = 8, FANGS = 16,
            DIZZY = 32, HEADSET = 64, PEARLS = 128, UMBRELLA = 256;
    public static final int D_DRAGON = 512, D_GALAXY = 1024, D_LIGHTNING = 2048, D_ROBOT = 4096;
    public static final int HEAD3 = SAILOR | BEANIE | BERET;
    public static final int DEV3_MASK = D_DRAGON | D_GALAXY | D_LIGHTNING | D_ROBOT;
    public int tieColor = 0, outfit = 0;   // outfit: 0 без костюма
    public static final String[] OUTFITS = {"Без костюма", "Чёрный деловой", "Синий деловой",
            "Серый деловой", "Смокинг", "Голубая пижама", "Розовая пижама", "Худи",
            "Супергерой", "Доктор", "Спортивная форма", "Кимоно", "Рыцарь", "Космонавт",
            "Свитер с оленем", "Свитер с ёлкой", "Свитер со снежинками", "Костюм Деда Мороза",
            "Костюм снеговика", "Костюм эльфа"};

    public boolean has(int f) {
        return (acc & f) != 0;
    }

    public boolean has4(int f) {
        return (acc4 & f) != 0;
    }

    public boolean has3(int f) {
        return (acc3 & f) != 0;
    }

    public boolean has2(int f) {
        return (acc2 & f) != 0;
    }

    public void copyFrom(CrabLook o) {
        acc2 = o.acc2;
        acc3 = o.acc3;
        acc4 = o.acc4;
        color = o.color;
        acc = o.acc;
        flag = o.flag;
        rgb = o.rgb;
        scarfColor = o.scarfColor;
        sockColor = o.sockColor;
        hatColor = o.hatColor;
        name = o.name;
        tieColor = o.tieColor;
        outfit = o.outfit;
    }

    public void load(SharedPreferences sp) {
        color = sp.getInt("look_color", DEFAULT_COLOR) | 0xFF000000;
        acc = sp.getInt("look_acc", 0);
        flag = sp.getInt("look_flag", 0);
        rgb = sp.getBoolean("look_rgb", false);
        scarfColor = sp.getInt("look_scarf", 0);
        sockColor = sp.getInt("look_sock", 0);
        hatColor = sp.getInt("look_hat", 0);
        name = sp.getString("look_name", "Clawd");
        tieColor = sp.getInt("look_tie", 0);
        acc2 = sp.getInt("look_acc2", 0);
        acc3 = sp.getInt("look_acc3", 0);
        acc4 = sp.getInt("look_acc4", 0);
        outfit = sp.getInt("look_outfit", 0);
    }

    public void save(SharedPreferences sp) {
        sp.edit().putInt("look_color", color).putInt("look_acc", acc)
                .putInt("look_flag", flag).putBoolean("look_rgb", rgb)
                .putInt("look_scarf", scarfColor).putInt("look_sock", sockColor)
                .putInt("look_hat", hatColor).putString("look_name", name)
                .putInt("look_tie", tieColor).putInt("look_acc2", acc2).putInt("look_acc3", acc3).putInt("look_acc4", acc4).putInt("look_outfit", outfit).apply();
    }

    public String encode() {
        String n = name.replace(',', ' ').replace('\n', ' ');
        String raw = color + "," + acc + "," + flag + "," + (rgb ? 1 : 0) + ","
                + scarfColor + "," + sockColor + "," + hatColor + "," + n + "," + tieColor + "," + outfit + "," + acc2 + "," + acc3 + "," + acc4;
        try {
            return "CLAWD1:" + Base64.encodeToString(raw.getBytes("UTF-8"),
                    Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        } catch (Exception e) {
            return "";
        }
    }

    public static CrabLook decode(String code) {
        try {
            if (code == null || !code.startsWith("CLAWD1:")) return null;
            byte[] b = Base64.decode(code.substring(7), Base64.URL_SAFE | Base64.NO_WRAP);
            String[] p = new String(b, "UTF-8").split(",", -1);
            if (p.length < 8) return null;
            CrabLook l = new CrabLook();
            l.color = Integer.parseInt(p[0]) | 0xFF000000;
            l.acc = Integer.parseInt(p[1]);
            l.flag = Math.max(0, Math.min(4, Integer.parseInt(p[2])));
            l.rgb = "1".equals(p[3]);
            l.scarfColor = Integer.parseInt(p[4]);
            l.sockColor = Integer.parseInt(p[5]);
            l.hatColor = Integer.parseInt(p[6]);
            if (p.length >= 10) {
                l.tieColor = Integer.parseInt(p[8]);
                l.outfit = Math.max(0, Math.min(OUTFITS.length - 1, Integer.parseInt(p[9])));
            }
            if (p.length >= 11) l.acc2 = Integer.parseInt(p[10]);
            if (p.length >= 12) l.acc3 = Integer.parseInt(p[11]);
            if (p.length >= 13) l.acc4 = Integer.parseInt(p[12]);
            String n = p[7].trim();
            l.name = n.isEmpty() ? "Clawd" : (n.length() > 20 ? n.substring(0, 20) : n);
            return l;
        } catch (Exception e) {
            return null;
        }
    }
}
