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
    /** What read()'s root check prints: the mod is in HMG-API without a NEMESIS package; HMG-API's installed version. */
    static final String MOD_ONLY = "mod-only", HMGAPI_VERSION = "hmgapi-version ";
    /** 1.1.0-beta.8: HMG-API is installed (hmgapid and uninstall.sh), and its NEMESIS package's package-version. */
    static final String HMGAPI_INSTALLED = "hmgapi-installed", HMGAPI_PACKAGE = "hmgapi-package ";
    private static final String ASSET = "split-screen-blocker/hmgapi.gen5w-split-screen-blocker-1.3.0.zip";
    private static final String NEMESIS = "/system/xbin/nemesis";

    /** 1.1.0-beta.5 (user, 2026-12-01: "1.16에서는 절대 설치되면 안돼"): the package needs NEMESIS 1.17.1 or later. */
    static final String NEMESIS_MIN = "1.17.1";

    /** HMGAPI: installed from the HMG-API app (no NEMESIS package to remove). NEMESIS_ONLY: the other version is installed. */
    enum State { STOCK, HIDDEN, HMGAPI, NEMESIS_ONLY, NO_HMGAPI, OLD_HMGAPI, UNKNOWN, OLD_NEMESIS }

    /**
     * 1.1.0-beta.6 (user, 2026-12-01): turning the option on needs HMG-API 1.1.0 (the package's depends say the same,
     * as hmgapi@>=1.0.99.10). 1.1.0-rc.10 has the same code, so it counts too; the texts only name 1.1.0.
     * HMG-API's own NEMESIS package-version rule (tools/nemesis-version.py): -rc.N of x.y.0 is x.(y-1).99.N.
     */
    static final String HMGAPI_NAME = "1.1.0";
    private static final long[] HMGAPI_MIN = {1, 0, 99, 10};

    /** The result of read(): the state, and HMG-API's version as installed.txt gives it (null when not installed). */
    interface Callback { void state(State state, String hmgapiVersion); }

    /** HMG-API's version (installed.txt "version …") in NEMESIS's dotted form, or null for a form it has no rule for. */
    static long[] hmgapiNumbers(String v) {
        if (v == null) return null;
        v = v.trim();
        if (v.matches("\\d+(\\.\\d+){3,}")) {   // NEMESIS's package-version form (1.0.99.10 = 1.1.0-rc.10)
            String[] p = v.split("\\.");
            long[] out = new long[p.length];
            for (int i = 0; i < p.length; i++) out[i] = Long.parseLong(p[i]);
            return out;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+)(?:-(alpha|beta|rc)\\.(\\d+))?").matcher(v);
        if (!m.matches()) return null;
        long x = Long.parseLong(m.group(1)), y = Long.parseLong(m.group(2)), z = Long.parseLong(m.group(3));
        if (m.group(4) == null) return new long[]{x, y, z};
        // (a NEMESIS package-version such as 1.0.99.10 is already dotted numbers: see below)
        long st = "alpha".equals(m.group(4)) ? 97 : "beta".equals(m.group(4)) ? 98 : 99, n = Long.parseLong(m.group(5));
        if (z > 0) return new long[]{x, y, z - 1, st, n};
        if (y > 0) return new long[]{x, y - 1, st, n};
        if (x > 0) return new long[]{x - 1, st, n};
        return null;
    }

    /** True for HMG-API 1.1.0 or later (and 1.1.0-rc.10, the same code). Unreadable: false. */
    static boolean hmgapiSupported(String v) {
        long[] a = hmgapiNumbers(v);
        if (a == null) return false;
        for (int i = 0; i < Math.max(a.length, HMGAPI_MIN.length); i++) {
            long x = i < a.length ? a[i] : 0, y = i < HMGAPI_MIN.length ? HMGAPI_MIN[i] : 0;
            if (x != y) return x > y;
        }
        return true;
    }

    /**
     * HMG-API's version from read()'s root check, or null when HMG-API isn't installed. The installer's
     * installed.txt "version" line first, else HMG-API's NEMESIS package-version; "" when installed but neither reads.
     */
    static String hmgapiVersion(String list) {
        if (list == null) return null;
        String installed = null, pkg = null;
        boolean seen = false;
        for (String raw : list.split("\n")) {
            String line = raw.trim();
            if (line.equals(HMGAPI_INSTALLED)) seen = true;
            if (line.startsWith(HMGAPI_VERSION.trim()) && installed == null) {
                String v = line.substring(HMGAPI_VERSION.trim().length()).trim();
                if (!v.isEmpty()) installed = v;
            }
            if (line.startsWith(HMGAPI_PACKAGE.trim()) && pkg == null) {
                String v = line.substring(HMGAPI_PACKAGE.trim().length()).trim();
                if (!v.isEmpty()) pkg = v;
            }
        }
        if (installed != null && hmgapiSupported(installed)) return installed;
        if (pkg != null && hmgapiSupported(pkg)) return pkg;
        if (installed != null) return installed;
        if (pkg != null) return pkg;
        return seen ? "" : null;
    }

    /** The root check in read() prints one token per line (`id|`, MOD_ONLY, HMGAPI_VERSION…); a failed call is UNKNOWN. */
    static State parse(int rc, String list) {
        if (rc != 0 || list == null) return State.UNKNOWN;
        boolean ours = false, other = false, modOnly = false;
        for (String line : list.split("\n")) {
            String id = line.split("\\|", 2)[0].trim();
            if (ID.equals(id)) ours = true;
            if (NEMESIS_ONLY_ID.equals(id)) other = true;
            if (MOD_ONLY.equals(id)) modOnly = true;
        }
        if (other) return State.NEMESIS_ONLY;
        if (ours) return State.HIDDEN;   // removing it never needs HMG-API's version
        if (modOnly) return State.HMGAPI;
        String v = hmgapiVersion(list);
        if (v == null) return State.NO_HMGAPI;
        return hmgapiSupported(v) ? State.STOCK : State.OLD_HMGAPI;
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
                // HMG-API counts as installed as its own NEMESIS package's preinstall checks it (hmgapid and uninstall.sh);
                // its version is the installer's installed.txt "version" line (what the HMG-API app reads).
                if (!nemesisSupported()) {
                    activity.runOnUiThread(new Runnable() { public void run() { callback.state(SplitScreen.State.OLD_NEMESIS, null); } });
                    return;
                }
                String[] r = nemesis("root", "-c", "for i in " + ID + " " + NEMESIS_ONLY_ID
                        + "; do [ -d /data/nemesis/apps/$i ] && echo \"$i|\"; done; "
                        + "[ -d /data/hmgapi/mods/" + MOD + " ] && [ ! -d /data/nemesis/apps/" + ID + " ] && echo " + MOD_ONLY + "; "
                        // 1.1.0-beta.8: shell built-ins only. beta.6-7 used sed and head, which a Gen5W's Android 4.4
                        // toolbox doesn't have, so the version came back empty even with HMG-API 1.1.0 (user's car).
                        + "if [ -x /system/bin/hmgapid ] && [ -f /data/hmgapi/uninstall.sh ]; then echo " + HMGAPI_INSTALLED + "; "
                        + "while read -r l || [ -n \"$l\" ]; do case \"$l\" in 'version '*) echo \"" + HMGAPI_VERSION + "${l#version }\";; esac; done"
                        + " < /data/hmgapi/installed.txt 2>/dev/null; "
                        + "while read -r l || [ -n \"$l\" ]; do case \"$l\" in package-version=*) echo \"" + HMGAPI_PACKAGE + "${l#package-version=}\";; esac; done"
                        + " < /data/nemesis/apps/hmgapi/NEMESIS.data 2>/dev/null; fi; true");
                final SplitScreen.State s = parse(Integer.parseInt(r[0]), r[1]);
                final String v = hmgapiVersion(r[1]);
                activity.runOnUiThread(new Runnable() { public void run() { callback.state(s, v); } });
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
