package kr.drive.home;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import java.io.FileInputStream;
import java.io.InputStream;

/**
 * 1.1.0-beta.3 (Claude, 2026-12-01): the launcher menu's "시동 안전 안내 자동 닫기" (off by default).
 *
 * Does what the NEMESIS store package local.hkmc.factory82 ("Auto-dismissal of safety popup on vehicle
 * startup") does: once Android is up after a start, call the stock factory service's transaction 82 as
 * root (`service call com.hkmc.factory 82`, through NEMESIS's root channel as HomeChooser does), which
 * closes the stock "동의함" safety screen. Transaction 82 is undocumented and has no known inverse.
 *
 * A start is a new kernel boot (boot_id changed), a screen-on, or a resume from QuickBoot sleep (the gap
 * between elapsedRealtime and uptimeMillis jumped), or BOOT_COMPLETED. Wakes within 15 s of a call, or
 * while one is waiting for the service, count once. When the factory82
 * package itself is installed, it is left to do the call so the transaction is not sent twice.
 */
final class StartupNotice {
    private static final String KEY = "auto_dismiss_safety";
    private static final String BOOT = "safety_boot_id";
    private static final String NEMESIS = "/system/xbin/nemesis";
    static final String PACKAGE_DIR = "/data/nemesis/apps/local.hkmc.factory82";
    static final long RESUME_GAP_MS = 45000L, COOLDOWN_MS = 15000L;

    private static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("home_ui", Context.MODE_PRIVATE);
    }

    static boolean enabled(Context context) {
        return settings(context).getBoolean(KEY, false);
    }

    /** Turning it on does not call now: the current boot counts as already started. */
    static boolean save(Context context, boolean on) {
        boolean saved = settings(context).edit().putBoolean(KEY, on).putString(BOOT, bootId()).commit();
        sync(context);
        return saved;
    }

    /** Start the watcher when the option is on, stop it when off. */
    static void sync(Context context) { sync(context, false); }

    private static void sync(Context context, boolean booted) {
        Intent watch = new Intent(context, Watch.class).putExtra(BOOT, booted);
        if (enabled(context)) context.startService(watch);
        else context.stopService(watch);
    }

    /** True when the screen has been asleep long enough to call it a new start (QuickBoot resume). */
    static boolean resumed(long previousSleepMs, long sleepMs) {
        return previousSleepMs >= 0 && sleepMs - previousSleepMs >= RESUME_GAP_MS;
    }

    /** The factory82 package's reading of the `service call` reply. Parcel zero does not prove the screen closed. */
    static String outcome(String reply) {
        if (reply == null) return "unverified";
        if (reply.contains("skip package")) return "package";
        if (reply.contains("no service")) return "no-service";
        if (reply.contains("fffffffb 00000026 00610043") || reply.contains("Cannot broadcast before boot completed"))
            return "boot-incomplete";
        if (reply.contains("Parcel(00000000")) return "parcel-zero";
        return "unverified";
    }

    /**
     * Root shell for one call: leave it to the package if installed, else call 82.
     * 1.1.0-beta.7 (user, 2026-12-01: "잠깐 동의함이 뜨는데"): the waits moved out of this shell into dismiss(),
     * which polls every 200 ms instead of every second and drops the 2 s grace before the first call.
     */
    static String command() {
        return "[ -d " + PACKAGE_DIR + " ] && { echo 'skip package'; exit 0; }; service call com.hkmc.factory 82";
    }

    /** Polling step and the waits of factory82's script: the service up to 120 s, boot up to 60 s, a retry's boot up to 30 s. */
    static final long POLL_MS = 200L, SERVICE_WAIT_MS = 120000L, BOOT_WAIT_MS = 60000L, RETRY_BOOT_WAIT_MS = 30000L;
    /** The second call: at the old timing (2 s after the first), so a too-early first call costs nothing. */
    static final long BACKUP_MS = 2000L;

    private static String root(String command) {
        try {
            Process p = new ProcessBuilder(NEMESIS, "root", "-c", command).redirectErrorStream(true).start();
            InputStream in = p.getInputStream();
            byte[] buf = new byte[512];
            StringBuilder out = new StringBuilder();
            for (int n; (n = in.read(buf)) > 0; ) out.append(new String(buf, 0, n, "UTF-8"));
            p.waitFor();
            return out.toString();
        } catch (Exception e) {
            return "error " + e.getClass().getSimpleName();
        }
    }

    private static boolean bootCompleted() {
        try {
            Object v = Class.forName("android.os.SystemProperties").getMethod("get", String.class)
                    .invoke(null, "sys.boot_completed");
            return "1".equals(v);
        } catch (Exception | LinkageError e) {
            return false;
        }
    }

    private static boolean factoryRegistered() {
        try {
            return Class.forName("android.os.ServiceManager").getMethod("checkService", String.class)
                    .invoke(null, "com.hkmc.factory") != null;
        } catch (Exception | LinkageError e) {
            return true;   // can't tell from the app: the call's own reply says
        }
    }

    /** Waits up to maxMs, checking every POLL_MS; true when ready. */
    private static boolean await(long maxMs, boolean service) {
        for (long waited = 0; ; waited += POLL_MS) {
            if (service ? factoryRegistered() : bootCompleted()) return true;
            if (waited >= maxMs) return false;
            SystemClock.sleep(POLL_MS);
        }
    }

    /**
     * One start. The factory service throws "Cannot broadcast before boot completed" before Android's boot
     * completes, so the earliest useful call is right at sys.boot_completed=1: wait for the service and the
     * boot (200 ms steps), call at once, retry at once after a pre-boot reply, then call once more 2 s later,
     * which is when beta.3-6 made their only call (factory82's grace), in case the screen wasn't up yet.
     */
    private static void dismiss() {
        if (!await(SERVICE_WAIT_MS, true)) return;
        await(BOOT_WAIT_MS, false);
        String result = outcome(root(command()));
        if ("package".equals(result) || "no-service".equals(result)) return;
        if ("boot-incomplete".equals(result) && await(RETRY_BOOT_WAIT_MS, false)) root(command());
        SystemClock.sleep(BACKUP_MS);
        root(command());
    }

    private static String bootId() {
        try (InputStream in = new FileInputStream("/proc/sys/kernel/random/boot_id")) {
            byte[] buf = new byte[64];
            int n = in.read(buf);
            return n > 0 ? new String(buf, 0, n, "US-ASCII").trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

    /** BOOT_COMPLETED (also sent again if a QuickBoot restarts Android without a new kernel boot). */
    public static final class Boot extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) { sync(context, true); }
    }

    /** Stays while the option is on: notices starts and sends the call on a background thread. */
    public static final class Watch extends Service {
        private final Handler handler = new Handler();
        private long sleepMs = -1, lastCall = -COOLDOWN_MS;
        private boolean watching;
        private volatile boolean busy;
        private final BroadcastReceiver screenOn = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { start(); }
        };
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                long now = SystemClock.elapsedRealtime() - SystemClock.uptimeMillis();
                if (resumed(sleepMs, now)) start();
                sleepMs = now;
                handler.postDelayed(this, 3000L);
            }
        };

        @Override public int onStartCommand(Intent intent, int flags, int id) {
            if (!enabled(this)) { stopSelf(); return START_NOT_STICKY; }
            if (!watching) {
                watching = true;
                registerReceiver(screenOn, new IntentFilter(Intent.ACTION_SCREEN_ON));
                tick.run();
            }
            String boot = bootId();
            SharedPreferences p = settings(this);
            boolean newBoot = !boot.isEmpty() && !boot.equals(p.getString(BOOT, ""));
            if (newBoot) p.edit().putString(BOOT, boot).commit();
            if (newBoot || (intent != null && intent.getBooleanExtra(BOOT, false))) start();
            return START_STICKY;
        }

        private void start() {
            long now = SystemClock.elapsedRealtime();
            if (!enabled(this) || busy || now - lastCall < COOLDOWN_MS) return;
            lastCall = now;
            busy = true;
            new Thread("drive-home-safety") {
                @Override public void run() {
                    try { dismiss(); } finally { busy = false; }
                }
            }.start();
        }

        @Override public void onDestroy() {
            if (watching) unregisterReceiver(screenOn);
            handler.removeCallbacksAndMessages(null);
            super.onDestroy();
        }

        @Override public IBinder onBind(Intent intent) { return null; }
    }
}
