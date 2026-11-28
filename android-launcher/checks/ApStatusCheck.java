package kr.drive.home;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class ApStatusCheck {
    private static int checks;
    private static void expect(ApStatus.State wanted, String raw, long now) {
        checks++;
        if (wanted != ApStatus.parse(raw, now)) throw new AssertionError("AP state for " + raw);
    }
    private static void shows(List<String> wanted, String raw, long now, int carplay) {
        checks++;
        List<String> got = ApStatus.problems(ApStatus.read(raw, now), carplay);
        if (!wanted.equals(got)) throw new AssertionError("AP problems for " + raw + ": " + got);
    }
    private static void links(int wanted, String... lines) {
        checks++;
        if (wanted != ApStatus.carplayLinks(Arrays.asList(lines))) throw new AssertionError("CarPlay links " + wanted);
    }

    public static void main(String[] args) {
        // hotspot 1.5.12.1: "<uptime> <state>"
        expect(ApStatus.State.READY, "100 ready", 100);
        expect(ApStatus.State.READY, "100 ready", 190);
        expect(ApStatus.State.REPLUG, "100 replug", 101);
        expect(ApStatus.State.UNRECOGNIZED, "100 unrecognized", 101);
        expect(ApStatus.State.DRIVER, "100 driver", 101);
        expect(ApStatus.State.STOPPED, "100 stopped", 101);
        expect(ApStatus.State.FAILED, "100 failed", 101);
        expect(ApStatus.State.WAITING, "100 waiting", 100);
        expect(ApStatus.State.UNKNOWN, "100 ready", 191);
        expect(ApStatus.State.UNKNOWN, "101 ready", 100);
        expect(ApStatus.State.UNKNOWN, "100 driver", 200);
        // hotspot 1.5.16: "<uptime> <state> <reason>"; the exit word stays
        expect(ApStatus.State.READY, "100 ready ok", 150);
        expect(ApStatus.State.DRIVER, "100 driver held", 150);
        expect(ApStatus.State.REPLUG, "100 replug ax-held", 150);
        expect(ApStatus.State.STOPPED, "100 stopped held", 5000);
        expect(ApStatus.State.UNKNOWN, "100 failed dhcp", 191);
        for (String raw : new String[]{null, "", "ready", "+1 ready", "-1 failed", "1.0 ready",
                " 100 ready", "100  ready", "100 ready ", "100 READY", "100 unknown", "100 ready OK",
                "100 ready ok extra", "100 ready o_k", "999999999999999999999999 ready", "not-a-number ready"}) {
            expect(ApStatus.State.UNKNOWN, raw, 100);
        }
        expect(ApStatus.State.UNKNOWN, "0 ready", -1);

        // the tap lists only what is not right
        shows(Collections.<String>emptyList(), "100 ready ok", 120, 1);
        shows(Collections.<String>emptyList(), "100 ready ok", 120, -1);
        shows(Arrays.asList("CarPlay 무선 연결 없음"), "100 ready ok", 120, 0);
        shows(Arrays.asList("× 지원 동글 미감지"), "100 unrecognized none", 120, 0);
        shows(Arrays.asList("× 드라이버 적재 실패 후 보류"), "100 driver held", 120, 0);
        shows(Arrays.asList("× AX 보류 · 뽑았다가 다시 연결"), "100 replug ax-held", 120, 0);
        shows(Arrays.asList("× 핫스팟 기동 반복 실패"), "100 failed start", 120, 0);
        shows(Arrays.asList("▲ 준비 중 · 핫스팟 기동 대기"), "100 waiting start", 120, 0);
        shows(Arrays.asList("× 서비스 중지 · 지원 대상 펌웨어 아님"), "100 stopped firmware", 9000, 0);
        shows(Arrays.asList("× 핫스팟 서비스 종료"), "100 stopped exit", 9000, 0);
        shows(Arrays.asList("× 핫스팟 서비스 응답 없음"), "100 ready ok", 300, 0);
        shows(Arrays.asList("× 핫스팟 상태 보고 없음 (1.5.16 이상 필요)"), "", 300, 0);
        shows(Arrays.asList("× 연결 오류"), "100 failed", 120, 0);
        shows(Arrays.asList("× 연결 오류"), "100 failed brand-new", 120, 0);

        links(0);
        links(0, "  sl  local_address rem_address   st tx_queue rx_queue tr tm->when retrnsmt   uid  timeout inode");
        links(1, "   0: 0100A8C0:1B58 0200A8C0:C351 01 00000000:00000000 00:00000000 00000000  1000        0 1");
        links(0, "   0: 0100A8C0:1B58 00000000:0000 0A 00000000:00000000 00:00000000 00000000  1000        0 1");
        links(0, "   0: 0100A8C0:1B59 0200A8C0:C351 01 00000000:00000000 00:00000000 00000000  1000        0 1");
        links(1, "   1: 00000000000000000000000001000000:1B58 00000000000000000000000002000000:D431 01 0 0 0 0");
        System.out.println(checks + " AP status checks passed");
    }
}
