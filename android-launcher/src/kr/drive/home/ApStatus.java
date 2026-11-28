package kr.drive.home;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Read-only, boot-local status published by the DL3 NEMESIS USB hotspot service. */
final class ApStatus {
    enum State {
        READY("연결됨", "USB AP가 정상 작동 중입니다."),
        WAITING("준비 중", "네메시스 핫스팟이 USB AP를 준비하고 있습니다."),
        REPLUG("재장착 필요", "네메시스 핫스팟의 동글 재장착 안내를 확인하세요."),
        UNRECOGNIZED("미인식", "네메시스 핫스팟에서 USB 동글을 인식하지 못했습니다."),
        DRIVER("드라이버 오류", "네메시스 핫스팟에서 동글 드라이버 오류를 보고했습니다."),
        STOPPED("서비스 중지", "네메시스 핫스팟 서비스가 종료됐습니다."),
        FAILED("연결 오류", "네메시스 핫스팟에서 AP 작동 오류를 보고했습니다."),
        UNKNOWN("확인 대기", "현재 USB AP 상태를 확인할 수 없습니다.");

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
    private static final Report NONE = new Report(State.UNKNOWN, "", false);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable changed;
    private final Method readProperty;
    private Report report = NONE;
    private boolean started;

    ApStatus(Runnable changed) {
        this.changed = changed;
        Method getter = null;
        try {
            getter = Class.forName("android.os.SystemProperties").getMethod("get", String.class);
        } catch (Exception | LinkageError ignored) { /* no compatible property reader */ }
        readProperty = getter;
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
            String raw = "";
            if (readProperty != null) {
                try {
                    raw = (String) readProperty.invoke(null, PROPERTY);
                } catch (Exception | LinkageError ignored) { /* ordinary app cannot read on this firmware */ }
            }
            Report next = read(raw, SystemClock.elapsedRealtime() / 1000L);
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

    /** What the AP icon's tap shows: only what is not right, in the Launch page's short words. Empty when all is well. */
    static List<String> problems(Report r, int carplayLinks) {
        List<String> lines = new ArrayList<>();
        switch (r.state) {
            case READY:
                if (carplayLinks == 0) lines.add("CarPlay 무선 연결 없음");
                break;
            case UNKNOWN:
                lines.add(r.silent ? "× 핫스팟 서비스 응답 없음" : "× 핫스팟 상태 보고 없음 (1.5.16 이상 필요)");
                break;
            case WAITING:
                lines.add("▲ 준비 중 · " + reason(r));
                break;
            case STOPPED:
                lines.add("exit".equals(r.reason) || r.reason.isEmpty() ? "× 핫스팟 서비스 종료" : "× 서비스 중지 · " + reason(r));
                break;
            default:
                lines.add("× " + reason(r));
        }
        return lines;
    }

    private static String reason(Report r) {
        switch (r.reason) {
            case "boot": return "서비스 시작 중";
            case "usb": return "USB 동글 확인 중";
            case "start": return r.state == State.WAITING ? "핫스팟 기동 대기" : "핫스팟 기동 반복 실패";
            case "accoff": return "시동 꺼짐 · USB AP 종료";
            case "acc": return "시동 켜짐 확인 대기";
            case "none": return "지원 동글 미감지";
            case "ax-held": return "AX 보류 · 뽑았다가 다시 연결";
            case "ax-out": return "AX 분리 확인 중";
            case "ax-back": return "AX 분리 확인 · 다시 연결";
            case "held": return "드라이버 적재 실패 후 보류";
            case "integrity": return "드라이버 검증 실패";
            case "refused": return "커널이 드라이버 적재 거부";
            case "kernel": return "커널 확인 실패";
            case "firmware": return "지원 대상 펌웨어 아님";
            case "multi": return "AX 장치가 여러 개 연결됨";
            case "port": return "인터페이스 이름 충돌";
            case "hostapd": return "hostapd 또는 IP 오류";
            case "dhcp": return "DHCP 확인 실패";
            case "conf": return "AP 설정 적용 실패";
            case "sync": return "순정 SSID·암호 대조 실패";
            case "other": return "기타 오류 · 네메시스 Launch에서 확인";
            default: return r.state.label();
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
