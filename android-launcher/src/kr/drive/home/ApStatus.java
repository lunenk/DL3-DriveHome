package kr.drive.home;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-only Wi-Fi status for the AP icon. Dongle AP: the boot-local word the DL3 NEMESIS USB hotspot service
 * publishes. Stock AP (1.1.0-beta1, Claude, 2026-11-29): the built-in chip (SDIO, or HMG-API's marker) and
 * Android's own hotspot switch. The owner picks which in the launcher menu; a wrong pick only shows a hint.
 */
final class ApStatus {
    enum State {
        READY("정상", "Wi-Fi가 켜져 있습니다."),
        WAITING("준비 중", "Wi-Fi를 켜는 중입니다."),
        REPLUG("다시 꽂기 필요", "무선랜카드를 뽑았다가 다시 꽂아야 합니다."),
        UNRECOGNIZED("인식 안 됨", "Wi-Fi 장치를 찾지 못했습니다."),
        DRIVER("드라이버 문제", "무선랜카드 드라이버를 불러오지 못했습니다."),
        STOPPED("서비스 멈춤", "Wi-Fi 서비스가 멈췄습니다."),
        FAILED("오류", "Wi-Fi를 켜지 못했습니다."),
        UNKNOWN("확인 안 됨", "Wi-Fi 상태를 확인할 수 없습니다.");

        private final String label, description;
        State(String label, String description) {
            this.label = label;
            this.description = description;
        }
        String label() { return label; }
        String description() { return description; }
    }

    /** One reading of the property. reason is the service's fixed word (hotspot 1.5.16+), or "" (1.5.12.1). */
    static final class Report {
        final State state;
        final String reason;
        final boolean silent;   // no readable report, or a running service stopped writing for 90 s
        Report(State state, String reason, boolean silent) {
            this.state = state; this.reason = reason; this.silent = silent;
        }
    }

    private static final String PROPERTY = "sys.kp.dl3_ap_state";
    private static final long FRESH_SECONDS = 90;
    /** The built-in chip shows on SDIO once powered; HMG-API remembers one it has seen. */
    private static final String SDIO = "/sys/bus/sdio/devices", CHIP_SEEN = "/data/hmgapi/public/wifi-chip";
    /** HMG-API brings the stock projection AP up once Android's Wi-Fi service is there: give it this long after boot. */
    static final long STOCK_START_SECONDS = 180;
    private static final String SOURCE = "ap_stock";
    private static final Report NONE = new Report(State.UNKNOWN, "", false);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Context context;
    private final Runnable changed;
    private final Method readProperty;
    private Report report = NONE;
    private boolean started;

    ApStatus(Context context, Runnable changed) {
        this.context = context;
        this.changed = changed;
        Method getter = null;
        try {
            getter = Class.forName("android.os.SystemProperties").getMethod("get", String.class);
        } catch (Exception | LinkageError ignored) { /* no compatible property reader */ }
        readProperty = getter;
    }

    private static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("home_ui", Context.MODE_PRIVATE);
    }

    /** The launcher menu's choice: false the USB dongle's AP, true the built-in Wi-Fi's. Not chosen yet: the built-in one
     *  if its chip shows and the dongle's AP service isn't reporting (1.1.0-beta.2: a dongle car may have the chip too). */
    static boolean stockSource(Context context) {
        SharedPreferences p = settings(context);
        return p.contains(SOURCE) ? p.getBoolean(SOURCE, false) : chipSeen() && !dongleReporting();
    }

    private static boolean dongleReporting() {
        try {
            Object raw = Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, PROPERTY);
            return raw instanceof String && !((String) raw).trim().isEmpty();
        } catch (Exception | LinkageError ignored) {
            return false;   // unreadable: the chip decides, as before
        }
    }

    static boolean saveStockSource(Context context, boolean stock) {
        return settings(context).edit().putBoolean(SOURCE, stock).commit();
    }

    /** Read again now, after the source changed. */
    void refresh() {
        if (!started) return;
        main.removeCallbacks(poll);
        poll.run();
    }

    State state() { return report.state; }
    Report report() { return report; }

    void start() {
        if (started) return;
        started = true;
        poll.run();
    }

    void stop() {
        started = false;
        main.removeCallbacks(poll);
    }

    private final Runnable poll = new Runnable() {
        public void run() {
            if (!started) return;
            long now = SystemClock.elapsedRealtime() / 1000L;
            Report next;
            if (stockSource(context)) {
                next = stock(chipSeen(), stockApOn(), now);
            } else {
                String raw = "";
                if (readProperty != null) {
                    try {
                        raw = (String) readProperty.invoke(null, PROPERTY);
                    } catch (Exception | LinkageError ignored) { /* ordinary app cannot read on this firmware */ }
                }
                next = read(raw, now);
            }
            State before = report.state;
            report = next;
            if (next.state != before) changed.run();
            if (started) main.postDelayed(this, 3000L);
        }
    };

    static State parse(String raw, long nowSeconds) { return read(raw, nowSeconds).state; }

    static Report read(String raw, long nowSeconds) {
        if (raw == null || raw.length() > 91 || nowSeconds < 0) return NONE;
        int space = raw.indexOf(' ');
        if (space <= 0 || space > 18) return NONE;
        long stamp = 0;
        for (int i = 0; i < space; i++) {
            char digit = raw.charAt(i);
            if (digit < '0' || digit > '9') return NONE;
            stamp = stamp * 10 + (digit - '0');
        }
        String rest = raw.substring(space + 1), reason = "";
        int second = rest.indexOf(' ');
        if (second >= 0) {
            reason = rest.substring(second + 1);
            rest = rest.substring(0, second);
            if (!word(reason)) return NONE;
        }
        State state;
        switch (rest) {
            case "ready": state = State.READY; break;
            case "waiting": state = State.WAITING; break;
            case "replug": state = State.REPLUG; break;
            case "unrecognized": state = State.UNRECOGNIZED; break;
            case "driver": state = State.DRIVER; break;
            case "stopped": state = State.STOPPED; break;
            case "failed": state = State.FAILED; break;
            default: return NONE;
        }
        if (stamp > nowSeconds) return NONE;
        // The service's last word on exit stays true; a running service writes again within 60 s.
        if (state != State.STOPPED && nowSeconds - stamp > FRESH_SECONDS) return new Report(State.UNKNOWN, "", true);
        return new Report(state, reason, false);
    }

    private static boolean word(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!(c >= 'a' && c <= 'z') && c != '-') return false;
        }
        return true;
    }

    /** The built-in Wi-Fi. apOn null: Android's hotspot switch couldn't be read. */
    static Report stock(boolean chip, Boolean apOn, long nowSeconds) {
        if (apOn == null) return new Report(State.UNKNOWN, "stock-unread", false);
        if (apOn) return new Report(State.READY, "stock", false);
        boolean early = nowSeconds < STOCK_START_SECONDS;
        if (chip) return early ? new Report(State.WAITING, "stock-start", false) : new Report(State.FAILED, "stock-off", false);
        return early ? new Report(State.WAITING, "stock-find", false) : new Report(State.UNRECOGNIZED, "stock-none", false);
    }

    private static boolean chipSeen() {
        String[] devices = new File(SDIO).list();
        return (devices != null && devices.length > 0) || new File(CHIP_SEEN).exists();
    }

    /** WifiManager.isWifiApEnabled (hidden on 4.4): any failure, a missing service included, is null. */
    private Boolean stockApOn() {
        try {
            Object wifi = context.getSystemService(Context.WIFI_SERVICE);
            if (wifi == null) return null;
            return (Boolean) wifi.getClass().getMethod("isWifiApEnabled").invoke(wifi);
        } catch (Exception | LinkageError ignored) {
            return null;
        }
    }

    /** The tap's line when nothing is wrong. */
    static String ok(Report r) {
        return r.reason.startsWith("stock") ? "내장 Wi-Fi가 켜져 있습니다. 문제가 없습니다." : "무선랜카드 Wi-Fi가 켜져 있습니다. 문제가 없습니다.";
    }

    /** What the AP icon's tap shows: only what is not right, in plain words with what to do. Empty when all is well. */
    static List<String> problems(Report r, int carplayLinks) {
        List<String> lines = new ArrayList<>();
        switch (r.state) {
            case READY:
                if (carplayLinks == 0 && !r.reason.startsWith("stock")) lines.add("Wi-Fi는 켜져 있지만 무선 CarPlay로 연결된 아이폰이 없습니다.");
                break;
            case UNKNOWN:
                if (r.reason.startsWith("stock")) lines.add(reason(r));
                else if (r.silent) lines.add("Wi-Fi 서비스가 응답하지 않습니다. 차량을 다시 시작해 주세요.");
                else {
                    lines.add("무선랜카드 Wi-Fi 서비스가 상태를 알려 주지 않습니다.");
                    lines.add("내장 Wi-Fi를 쓰는 차량이면 시계를 길게 눌러 ‘Wi-Fi 표시’를 ‘순정 AP’로 바꿔 주세요.");
                }
                break;
            case STOPPED:
                lines.add("exit".equals(r.reason) || r.reason.isEmpty() ? "Wi-Fi 서비스가 멈췄습니다. 차량을 다시 시작해 주세요." : "Wi-Fi 서비스가 멈췄습니다. " + reason(r));
                break;
            default:
                lines.add(reason(r));
        }
        if (r.reason.equals("stock-none")) lines.add("무선랜카드를 쓰는 차량이면 시계를 길게 눌러 ‘Wi-Fi 표시’를 ‘동글 AP’로 바꿔 주세요.");
        return lines;
    }

    private static String reason(Report r) {
        switch (r.reason) {
            case "boot": return "Wi-Fi 서비스를 시작하는 중입니다. 잠시 기다려 주세요.";
            case "usb": return "무선랜카드를 확인하는 중입니다. 잠시 기다려 주세요.";
            case "start": return r.state == State.WAITING ? "Wi-Fi를 켜는 중입니다. 잠시 기다려 주세요."
                    : "Wi-Fi를 여러 번 켜지 못했습니다. 무선랜카드를 뽑았다가 다시 꽂아 주세요.";
            case "accoff": return "시동이 꺼져서 Wi-Fi를 껐습니다.";
            case "acc": return "시동이 켜지기를 기다리는 중입니다.";
            case "none": return "무선랜카드가 인식되지 않았습니다. 무선랜카드(AX900mini)를 꽂아 주세요.";
            case "ax-held": return "무선랜카드를 뽑았다가 다시 꽂아 주세요.";
            case "ax-out": return "무선랜카드를 뽑고 잠시 기다려 주세요.";
            case "ax-back": return "무선랜카드가 빠진 것을 확인했습니다. 이제 다시 꽂아 주세요.";
            case "held": return "무선랜카드 드라이버를 불러오지 못했습니다. 차량을 다시 시작해 주세요.";
            case "integrity": return "Wi-Fi 서비스 파일이 손상됐습니다. DL3 Wireless LAN AP를 다시 설치해 주세요.";
            case "refused": return "차량이 무선랜카드 드라이버를 받아들이지 않았습니다. 지원하는 무선랜카드(AX900mini)인지 확인해 주세요.";
            case "kernel": return "이 내비게이션 시스템은 지원하지 않습니다.";
            case "firmware": return "이 내비게이션 펌웨어는 지원하지 않습니다.";
            case "multi": return "무선랜카드가 2개 이상 꽂혀 있습니다. 1개만 꽂아 주세요.";
            case "port": return "다른 장치가 Wi-Fi 이름을 쓰고 있습니다. 차량을 다시 시작해 주세요.";
            case "hostapd": return "Wi-Fi를 켜지 못했습니다. 무선랜카드를 뽑았다가 다시 꽂아 주세요.";
            case "dhcp": return "폰에 주소를 나눠 주는 기능이 멈췄습니다. 차량을 다시 시작해 주세요.";
            case "conf": return "Wi-Fi 설정을 적용하지 못했습니다. 차량을 다시 시작해 주세요.";
            case "sync": return "차량의 Wi-Fi 이름과 비밀번호가 바뀌었습니다. 차량을 다시 시작해 주세요.";
            case "other": return "알 수 없는 문제가 생겼습니다. ‘네메시스’를 눌러 기록을 확인해 주세요.";
            case "stock-start": return "내장 Wi-Fi를 켜는 중입니다. 잠시 기다려 주세요.";
            case "stock-find": return "내장 Wi-Fi를 찾는 중입니다. 잠시 기다려 주세요.";
            case "stock-off": return "내장 Wi-Fi가 꺼져 있습니다. 차량을 다시 시작해 주세요.";
            case "stock-none": return "내장 Wi-Fi가 인식되지 않았습니다.";
            case "stock-unread": return "내장 Wi-Fi 상태를 읽을 수 없습니다.";
            default: return r.state.description();
        }
    }

    /** Established TCP 7000 (wireless CarPlay) sockets in /proc/net/tcp and tcp6 lines. */
    static int carplayLinks(Iterable<String> lines) {
        int count = 0;
        for (String line : lines) {
            String[] f = line.trim().split("\\s+");
            if (f.length > 3 && f[1].endsWith(":1B58") && "01".equals(f[3])) count++;
        }
        return count;
    }

    /** -1 when neither table can be read: then the tap says nothing about CarPlay. */
    static int carplayLinks() {
        List<String> lines = new ArrayList<>();
        boolean read = false;
        for (String file : new String[]{"/proc/net/tcp", "/proc/net/tcp6"}) {
            try (BufferedReader in = new BufferedReader(new FileReader(file))) {
                for (String line; (line = in.readLine()) != null; ) lines.add(line);
                read = true;
            } catch (IOException ignored) { /* no IPv6 table on this kernel */ }
        }
        return read ? carplayLinks(lines) : -1;
    }
}
