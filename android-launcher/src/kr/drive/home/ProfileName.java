package kr.drive.home;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

/** Reads the currently selected driver's display name through Gen5W's published community interfaces. */
final class ProfileName {
    private static final String ACTIVE = "user_profile_driver";
    private static final String GUEST = "user_profile_guest_name";
    private static final String DRIVER_ONE = "user_profile_driver1_name";
    // "diriver" is the spelling used by the Gen5W Settings provider.
    private static final String DRIVER_TWO = "user_profile_diriver2_name";

    private final Context context;
    private final ContentResolver resolver;
    private final Runnable changed;
    private final ContentObserver observer;
    private boolean started;
    private String name = "";

    ProfileName(Context context, Runnable changed) {
        this.context = context.getApplicationContext();
        this.resolver = context.getContentResolver();
        this.changed = changed;
        this.observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override public void onChange(boolean selfChange) {
                if (started) refresh();
            }
        };
    }

    void start() {
        if (started) return;
        started = true;
        for (String key : new String[] {ACTIVE, GUEST, DRIVER_ONE, DRIVER_TWO}) {
            try {
                resolver.registerContentObserver(Settings.System.getUriFor(key), false, observer);
            } catch (RuntimeException ignored) { }
        }
        refresh();
    }

    void stop() {
        if (!started) return;
        started = false;
        try { resolver.unregisterContentObserver(observer); } catch (RuntimeException ignored) { }
        name = "";
    }

    String current() { return name; }

    private void refresh() {
        String next = read();
        if (!next.equals(name)) {
            name = next;
            changed.run();
        }
    }

    private String read() {
        int managerSlot = -1;
        try {
            Class<?> type = Class.forName("com.hkmc.userprofile.UserProfileManager");
            Object manager = type.getConstructor(Context.class).newInstance(context);
            managerSlot = ((Number) type.getMethod("getUserType").invoke(manager)).intValue();
            if (managerSlot < 0 || managerSlot > 2) return "";
            String value = (String) type.getMethod("getUserName", int.class).invoke(manager, managerSlot);
            if (value != null && !value.trim().isEmpty()) return displayName(value);
        } catch (Exception ignored) {
            // A firmware without the manager may expose the same values through Settings.
        } catch (LinkageError ignored) { }

        try {
            int slot = Settings.System.getInt(resolver, ACTIVE, -1);
            if (slot < 0 || slot > 2) return "";
            if (managerSlot >= 0 && managerSlot != slot) return "";
            String key = slot == 0 ? GUEST : slot == 1 ? DRIVER_ONE : DRIVER_TWO;
            return displayName(Settings.System.getString(resolver, key));
        } catch (RuntimeException ignored) {
            return "";
        }
    }

    private static String displayName(String value) {
        if (value == null) return "";
        return value.replaceAll("[\\p{Cntrl}]+", " ").trim();
    }
}
