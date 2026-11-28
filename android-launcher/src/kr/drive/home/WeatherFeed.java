package kr.drive.home;
// Adapted from Jacob Pantuso, ccnc-gen5w (MIT). See LICENSE-upstream.txt.

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The head unit's current telematics weather. Same feed as the launcher's WeatherClient, which documents
 * how it was recovered from the stock home:
 * request broadcast {@code com.hkmc.intent.action.request_weather_update}, reply
 * {@code com.hkmc.intent.action.weather_update} with {@code ReadAndSaveWeatherParcelable}
 * (bootclasspath classes, read by reflection), condition names from the stock launcher's own strings.
 */
public final class WeatherFeed {

    public static final String TAG = "ccncWeather";

    public static final class Report {
        public String condition = "", place = "";
        public double tempC = Double.NaN;
    }

    public interface Listener { void onReport(Report r); }

    private static final String ACTION_UPDATE = "com.hkmc.intent.action.weather_update";
    private static final String ACTION_REQUEST = "com.hkmc.intent.action.request_weather_update";
    // Navigation weather exchange used by Korean Gen5W units (K8 StockWeather).
    private static final String NAVI_REQUEST = "com.hkmc.intent.action.request_weather_from_navi";
    private static final String NAVI_RESPONSE = "com.hkmc.intent.action.response_weather_to_navi";
    private static final String NAVI_PREFIX = "com.hkmc.extras.weather.navi_";
    private static final String EXTRA_LIST = "ReadAndSaveWeatherParcelable";
    private static final String STOCK_LAUNCHER = "com.android.launcher3";
    private static final int STRINGS_CLASSIC = 0x7f0a00f5, STRINGS_NEW_GUI = 0x7f0a011d, CODES = 40;
    private static final long FRESH_MS = 30 * 60 * 1000L;

    private final Context ctx;
    private final Listener listener;
    private boolean registered;
    private Report telematics, navigation;
    private long telematicsAt, navigationAt;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            handle(i);
        }
    };

    public WeatherFeed(Context ctx, Listener listener) {
        this.ctx = ctx.getApplicationContext();
        this.listener = listener;
    }

    public void start() {
        if (!registered) {
            IntentFilter f = new IntentFilter(ACTION_UPDATE);
            f.addAction(NAVI_RESPONSE);
            ctx.registerReceiver(receiver, f);
            registered = true;
        }
        request();
    }

    void request() {
        for (String action : new String[]{ACTION_REQUEST, NAVI_REQUEST}) {
            try {
                ctx.sendBroadcast(new Intent(action));
            } catch (SecurityException ignored) { /* try the other firmware interface */ }
        }
    }

    public void stop() {
        if (registered) {
            try { ctx.unregisterReceiver(receiver); } catch (IllegalArgumentException ignored) {}
            registered = false;
        }
    }

    private void handle(Intent i) {
        try {
            if (NAVI_RESPONSE.equals(i.getAction())) {
                readNavigation(i.getExtras());
                return;
            }
            if (!ACTION_UPDATE.equals(i.getAction())) return;
            i.setExtrasClassLoader(ctx.getClassLoader());
            ArrayList<?> list = i.getParcelableArrayListExtra(EXTRA_LIST);
            if (list == null || list.isEmpty()) return;
            Object info = first(call(list.get(0), "getmReadAndSaveWeatherInfoList"));
            Object present = info == null ? null : first(call(info, "getmReadAndSavePresentWeatherInfoList"));
            if (present == null) return;
            Report r = new Report();
            r.tempC = valid(num(present, "getValue"));
            r.condition = conditionText((int) num(present, "getIcon"));
            r.place = str(info, "getCurrentLocTitle").trim();
            publish(r, false);
        } catch (Throwable t) {
            Log.w(TAG, "could not read weather update", t);
        }
    }

    private void readNavigation(Bundle extras) {
        if (extras == null) return;
        String result = String.valueOf(extras.get(NAVI_PREFIX + "result"));
        if (!"true".equalsIgnoreCase(result) && !"1".equals(result)) return;
        Object temp = extras.get(NAVI_PREFIX + "temp");
        if (temp == null) return;
        Report r = new Report();
        try {
            r.tempC = valid(Double.parseDouble(temp.toString().trim()));
        } catch (NumberFormatException ignored) {
            return;
        }
        if (Double.isNaN(r.tempC)) return;
        Object type = extras.get(NAVI_PREFIX + "weathertype");
        if (type instanceof String) r.condition = navigationCondition((String) type);
        publish(r, true);
    }

    private static double valid(double v) { return v >= -90.0 && v <= 60.0 ? v : Double.NaN; }

    // The K8 reference does not document numeric weather codes. Only use literal labels.
    private static String navigationCondition(String raw) {
        switch (raw.trim().toLowerCase(Locale.US)) {
            case "rain": case "rainy": case "비": return "비";
            case "shower": case "showers": case "소나기": return "소나기";
            case "snow": case "snowy": case "눈": return "눈";
            case "clear": case "sunny": case "맑음": return "맑음";
            case "cloudy": case "overcast": case "흐림": return "흐림";
            case "partly cloudy": case "구름 조금": return "구름 조금";
            case "구름 많음": return "구름 많음";
            case "fog": case "foggy": case "안개": return "안개";
            default: return "";
        }
    }

    private void publish(Report incoming, boolean fromNavigation) {
        if (Double.isNaN(incoming.tempC) && incoming.condition.isEmpty()) return;
        long now = SystemClock.elapsedRealtime();
        Report other = fromNavigation ? telematics : navigation;
        long otherAt = fromNavigation ? telematicsAt : navigationAt;
        if (fromNavigation) {
            navigation = incoming;
            navigationAt = now;
        } else {
            telematics = incoming;
            telematicsAt = now;
        }
        if (other == null || now - otherAt >= FRESH_MS) {
            listener.onReport(incoming);
            return;
        }
        Report merged = new Report();
        merged.tempC = Double.isNaN(incoming.tempC) ? other.tempC : incoming.tempC;
        merged.condition = incoming.condition.isEmpty() ? other.condition : incoming.condition;
        merged.place = incoming.place.isEmpty() ? other.place : incoming.place;
        listener.onReport(merged);
    }

    private static double num(Object o, String m) {
        try { return ((Number) call(o, m)).doubleValue(); } catch (Throwable t) { return Double.NaN; }
    }

    private static String str(Object o, String m) {
        try { Object v = call(o, m); return v == null ? "" : v.toString(); } catch (Throwable t) { return ""; }
    }

    private String conditionText(int code) {
        if (code < 1 || code > CODES) return "";
        try {
            Resources r = ctx.createPackageContext(STOCK_LAUNCHER, 0).getResources();
            int[] bases = newGui() ? new int[]{STRINGS_NEW_GUI, STRINGS_CLASSIC} : new int[]{STRINGS_CLASSIC, STRINGS_NEW_GUI};
            for (int base : bases) {
                int id = base + code - 1;
                try {
                    if (!"string".equals(r.getResourceTypeName(id))) continue;
                    String s = r.getString(id).replace('\n', ' ').trim();
                    if (!s.isEmpty()) return s;
                } catch (Resources.NotFoundException ignored) {
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "stock launcher strings unavailable", t);
        }
        return "";
    }

    private static boolean newGui() {
        try {
            Class<?> f = Class.forName("com.mobis.config.MobisBuildFeature");
            for (String n : new String[]{"USE_ADVANCEDUI_KIA", "USE_ADVANCEDUI_HYUNDAI",
                    "USE_NEW_GUI_4TH_HYUNDAI", "USE_NEW_GUI_4TH_KIA"}) {
                try {
                    Field fl = f.getField(n);
                    if (fl.getBoolean(null)) return true;
                } catch (NoSuchFieldException ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static Object call(Object o, String m) throws Exception { return o.getClass().getMethod(m).invoke(o); }

    private static Object first(Object list) {
        if (!(list instanceof List)) return null;
        List<?> l = (List<?>) list;
        return l.isEmpty() ? null : l.get(0);
    }

}
