package kr.drive.home;

import android.app.Activity;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 1.1.0-beta.4 (Claude, 2026-12-01): the launcher menu's "우측 분할 화면" option.
 *
 * Hiding the right-hand split screen, its slide-out tab and its pop-ups is DeFlight's Gen5W Split Screen
 * Blocker (MIT). It can't be switched at run time, so the option installs or uninstalls a NEMESIS package
 * through NEMESIS's queue (the same `nemesis queue` commands the DL3 setup app uses); NEMESIS then asks for
 * the restart that applies it.
 *
 * 1.1.0-beta.6 (Claude, 2026-12-01): the package is now the HMG-API version (hmgapi.gen5w-split-screen-blocker,
 * the same id as the NEMESIS store's), because the NEMESIS-only LivePatch (deflight.split-screen-blocker) is
 * fitted to US builds and NEMESIS refused it on a DL3 (RightScreenHome: porting failed, rc=26), while the
 * HMG-API version, which finds its hook points in each car's own app, worked on the user's DL3. It needs
 * HMG-API on the car. The mod inside is DeFlight's signed release zip, unchanged (see SOURCE.txt in
 * assets/split-screen-blocker/).
 */
final class SplitScreen {
    /** The package the option installs: the HMG-API version, as a NEMESIS package. */
    static final String ID = "hmgapi.gen5w-split-screen-blocker", MOD = "gen5w-split-screen-blocker";
    /** The NEMESIS-only version of the same mod: only one of the two may be installed. */
    static final String NEMESIS_ONLY_ID = "deflight.split-screen-blocker";
    /** What read()'s root check prints when HMG-API isn't on the car, or the mod is in HMG-API without a NEMESIS package. */
    static final String NO_HMGAPI = "no-hmgapi", MOD_ONLY = "mod-only";
    private static final String ASSET = "split-screen-blocker/hmgapi.gen5w-split-screen-blocker-1.3.0.zip";
    private static final String NEMESIS = "/system/xbin/nemesis";

    /** 1.1.0-beta.5 (user, 2026-12-01: "1.16에서는 절대 설치되면 안돼"): the package needs NEMESIS 1.17.1 or later. */
    static final String NEMESIS_MIN = "1.17.1";

    /** HMGAPI: installed from the HMG-API app (no NEMESIS package to remove). NEMESIS_ONLY: the other version is installed. */
    enum State { STOCK, HIDDEN, HMGAPI, NEMESIS_ONLY, NO_HMGAPI, UNKNOWN, OLD_NEMESIS }

    interface Callback { void state(State state); }

    /** The root check in read() prints one token per line (`id|`, or NO_HMGAPI / MOD_ONLY); a failed call is UNKNOWN. */
    static State parse(int rc, String list) {
        if (rc != 0 || list == null) return State.UNKNOWN;
        boolean ours = false, other = false, hmgapi = true, modOnly = false;
        for (String line : list.split("\n")) {
            String id = line.split("\\|", 2)[0].trim();
            if (ID.equals(id)) ours = true;
            if (NEMESIS_ONLY_ID.equals(id)) other = true;
            if (NO_HMGAPI.equals(id)) hmgapi = false;
            if (MOD_ONLY.equals(id)) modOnly = true;
        }
        if (other) return State.NEMESIS_ONLY;
        if (ours) return State.HIDDEN;
        if (modOnly) return State.HMGAPI;
        return hmgapi ? State.STOCK : State.NO_HMGAPI;
    }

    /** `nemesis version` prints the bare version. Anything unreadable or below 1.17.1 is refused (fails closed). */
    static boolean supported(int rc, String version) {
        if (rc != 0 || version == null) return false;
        String v = version.trim();
        if (!v.matches("\\d+(\\.\\d+)*")) return false;
        String[] a = v.split("\\."), b = NEMESIS_MIN.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            long x = i < a.length ? Long.parseLong(a[i]) : 0, y = i < b.length ? Long.parseLong(b[i]) : 0;
            if (x != y) return x > y;
        }
        return true;
    }

    private static boolean nemesisSupported() {
        String[] v = nemesis("version");
        return supported(Integer.parseInt(v[0]), v[1]);
    }

    /** True when the queue took the job (`queued <seq> <id>`). */
    static boolean queued(int rc, String out) {
        return rc == 0 && out != null && out.contains("queued");
    }

    static void read(final Activity activity, final Callback callback) {
        new Thread("drive-home-split") {
            @Override public void run() {
                // Not `nemesis pkg-list`: on 1.17.1 it re-seeds and rewrites the registrations (see DL3 setup's Nemesis.java).
                // HMG-API counts as installed as its own NEMESIS package's preinstall checks it (hmgapid and uninstall.sh).
                if (!nemesisSupported()) {
                    activity.runOnUiThread(new Runnable() { public void run() { callback.state(SplitScreen.State.OLD_NEMESIS); } });
                    return;
                }
                String[] r = nemesis("root", "-c", "for i in " + ID + " " + NEMESIS_ONLY_ID
                        + "; do [ -d /data/nemesis/apps/$i ] && echo \"$i|\"; done; "
                        + "[ -d /data/hmgapi/mods/" + MOD + " ] && [ ! -d /data/nemesis/apps/" + ID + " ] && echo " + MOD_ONLY + "; "
                        + "{ [ -x /system/bin/hmgapid ] && [ -f /data/hmgapi/uninstall.sh ]; } || echo " + NO_HMGAPI + "; true");
                final SplitScreen.State s = parse(Integer.parseInt(r[0]), r[1]);
                activity.runOnUiThread(new Runnable() { public void run() { callback.state(s); } });
            }
        }.start();
    }

    /** Queue the install (hide) or the uninstall (stock). NEMESIS shows the job and then counts down a restart. */
    static void apply(final Activity activity, final boolean hide) {
        new Thread("drive-home-split") {
            @Override public void run() {
                String[] r;
                if (!nemesisSupported()) {
                    r = new String[]{"1", ""};   // checked again here: never queue on NEMESIS below 1.17.1
                } else if (hide) {
                    File zip = copyAsset(activity);
                    r = zip == null ? new String[]{"1", ""} : nemesis("queue", "add", zip.getAbsolutePath());
                } else {
                    r = nemesis("queue", "uninstall", ID);
                }
                final boolean ok = queued(Integer.parseInt(r[0]), r[1]);
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(activity, ok
                                ? "NEMESIS가 " + (hide ? "설치" : "제거") + "합니다. 끝나면 나오는 안내에 따라 다시 시작하세요."
                                : "NEMESIS 대기열에 넣지 못했습니다. NEMESIS " + NEMESIS_MIN + " 이상인지 확인하세요.", Toast.LENGTH_LONG).show();
                    }
                });
            }
        }.start();
    }

    private static File copyAsset(Activity activity) {
        File out = new File(activity.getFilesDir(), ID + ".zip");
        try (InputStream in = activity.getAssets().open(ASSET); OutputStream o = new FileOutputStream(out)) {
            byte[] buf = new byte[16384];
            for (int n; (n = in.read(buf)) > 0; ) o.write(buf, 0, n);
        } catch (Exception e) {
            return null;
        }
        out.setReadable(true, false);
        return out;
    }

    /** {exit code, output}. As an app uid, the nemesis CLI hands the command to its root watchdog. */
    private static String[] nemesis(String... args) {
        String[] cmd = new String[args.length + 1];
        cmd[0] = NEMESIS;
        System.arraycopy(args, 0, cmd, 1, args.length);
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            InputStream in = p.getInputStream();
            byte[] buf = new byte[4096];
            StringBuilder out = new StringBuilder();
            for (int n; (n = in.read(buf)) > 0; ) out.append(new String(buf, 0, n, "UTF-8"));
            return new String[]{Integer.toString(p.waitFor()), out.toString()};
        } catch (Exception e) {
            return new String[]{"127", ""};
        }
    }
}
