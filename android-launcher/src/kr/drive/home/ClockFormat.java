package kr.drive.home;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Locale;

final class ClockFormat {
    private static final String KEY = "clock_24_hour";

    private static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("home_ui", Context.MODE_PRIVATE);
    }

    static boolean is24Hour(Context context) {
        return settings(context).getBoolean(KEY, false);
    }

    static boolean save(Context context, boolean use24Hour) {
        return settings(context).edit().putBoolean(KEY, use24Hour).commit();
    }

    static String time(int hour, int minute, boolean use24Hour) {
        int displayHour = use24Hour ? hour : (hour + 11) % 12 + 1;
        return String.format(Locale.KOREA, "%02d:%02d", displayHour, minute);
    }

    static String period(int hour, boolean use24Hour) {
        if (use24Hour) return "";
        return hour < 12 ? "오전" : "오후";
    }
}
