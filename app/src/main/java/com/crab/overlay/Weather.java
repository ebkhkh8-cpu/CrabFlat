package com.crab.overlay;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/** Погода через Open-Meteo (без ключа). */
final class Weather {
    private Weather() {
    }

    private static String get(String u) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
            StringBuilder s = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) s.append(line);
            return s.toString();
        } finally {
            c.disconnect();
        }
    }

    static String text(int code) {
        if (code == 0) return "ясно ☀";
        if (code <= 3) return "облачно ⛅";
        if (code == 45 || code == 48) return "туман 🌫";
        if (code <= 57) return "морось 🌦";
        if (code <= 67) return "дождь 🌧";
        if (code <= 77) return "снег ❄";
        if (code <= 82) return "ливень 🌧";
        if (code <= 86) return "снегопад ❄";
        return "гроза ⛈";
    }

    static String fetch(String city) throws Exception {
        JSONObject g = new JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=ru&name="
                + URLEncoder.encode(city, "UTF-8")));
        JSONArray res = g.optJSONArray("results");
        if (res == null || res.length() == 0) return "Город «" + city + "» не найден";
        JSONObject p = res.getJSONObject(0);
        JSONObject f = new JSONObject(get("https://api.open-meteo.com/v1/forecast?latitude=" + p.getDouble("latitude")
                + "&longitude=" + p.getDouble("longitude")
                + "&current=temperature_2m,apparent_temperature,wind_speed_10m,weather_code"
                + "&daily=temperature_2m_max,temperature_2m_min,weather_code&timezone=auto&forecast_days=3"));
        JSONObject cur = f.getJSONObject("current");
        StringBuilder s = new StringBuilder(p.getString("name")).append("\n")
                .append(Math.round(cur.getDouble("temperature_2m"))).append("°C, ")
                .append(text(cur.getInt("weather_code"))).append("\nОщущается ")
                .append(Math.round(cur.getDouble("apparent_temperature"))).append("°, ветер ")
                .append(Math.round(cur.getDouble("wind_speed_10m"))).append(" км/ч\n");
        JSONObject d = f.getJSONObject("daily");
        String[] names = {"Сегодня", "Завтра", "Послезавтра"};
        for (int i = 0; i < 3; i++) {
            s.append("\n").append(names[i]).append(": ")
                    .append(Math.round(d.getJSONArray("temperature_2m_min").getDouble(i))).append("…")
                    .append(Math.round(d.getJSONArray("temperature_2m_max").getDouble(i))).append("°, ")
                    .append(text(d.getJSONArray("weather_code").getInt(i)));
        }
        return s.toString();
    }
}
