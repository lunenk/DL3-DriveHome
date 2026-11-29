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
    private static void stock(ApStatus.State state, List<String> lines, boolean chip, Boolean apOn, long now, int carplay) {
        checks++;
        ApStatus.Report r = ApStatus.stock(chip, apOn, now);
        if (state != r.state || !lines.equals(ApStatus.problems(r, carplay))) throw new AssertionError("stock AP " + chip + " " + apOn + " " + now + ": " + r.state + " " + ApStatus.problems(r, carplay));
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

        // the tap lists only what is not right, in plain words (1.1.0-beta1)
        shows(Collections.<String>emptyList(), "100 ready ok", 120, 1);
        shows(Collections.<String>emptyList(), "100 ready ok", 120, -1);
        shows(Arrays.asList("Wi-Fi는 켜져 있지만 무선 CarPlay로 연결된 아이폰이 없습니다."), "100 ready ok", 120, 0);
        shows(Arrays.asList("무선랜카드가 인식되지 않았습니다. 무선랜카드(AX900mini)를 꽂아 주세요."), "100 unrecognized none", 120, 0);
        shows(Arrays.asList("무선랜카드 드라이버를 불러오지 못했습니다. 차량을 다시 시작해 주세요."), "100 driver held", 120, 0);
        shows(Arrays.asList("무선랜카드를 뽑았다가 다시 꽂아 주세요."), "100 replug ax-held", 120, 0);
        shows(Arrays.asList("무선랜카드를 뽑고 잠시 기다려 주세요."), "100 replug ax-out", 120, 0);
        shows(Arrays.asList("무선랜카드가 빠진 것을 확인했습니다. 이제 다시 꽂아 주세요."), "100 replug ax-back", 120, 0);
        shows(Arrays.asList("Wi-Fi를 여러 번 켜지 못했습니다. 무선랜카드를 뽑았다가 다시 꽂아 주세요."), "100 failed start", 120, 0);
        shows(Arrays.asList("Wi-Fi를 켜는 중입니다. 잠시 기다려 주세요."), "100 waiting start", 120, 0);
        shows(Arrays.asList("Wi-Fi 서비스가 멈췄습니다. 이 내비게이션 펌웨어는 지원하지 않습니다."), "100 stopped firmware", 9000, 0);
        shows(Arrays.asList("Wi-Fi 서비스가 멈췄습니다. 차량을 다시 시작해 주세요."), "100 stopped exit", 9000, 0);
        shows(Arrays.asList("Wi-Fi 서비스가 응답하지 않습니다. 차량을 다시 시작해 주세요."), "100 ready ok", 300, 0);
        shows(Arrays.asList("무선랜카드 Wi-Fi 서비스가 상태를 알려 주지 않습니다.",
                "내장 Wi-Fi를 쓰는 차량이면 시계를 길게 눌러 ‘Wi-Fi 표시’를 ‘순정 AP’로 바꿔 주세요."), "", 300, 0);
        shows(Arrays.asList("Wi-Fi를 켜지 못했습니다."), "100 failed", 120, 0);
        shows(Arrays.asList("Wi-Fi를 켜지 못했습니다."), "100 failed brand-new", 120, 0);

        // the built-in Wi-Fi (stock AP): never a crash or a wrong verdict, a hint when the dongle is the right pick
        stock(ApStatus.State.READY, Collections.<String>emptyList(), false, true, 30, 0);
        stock(ApStatus.State.READY, Collections.<String>emptyList(), true, true, 900, 0);
        stock(ApStatus.State.WAITING, Arrays.asList("내장 Wi-Fi를 켜는 중입니다. 잠시 기다려 주세요."), true, false, 60, 0);
        stock(ApStatus.State.FAILED, Arrays.asList("내장 Wi-Fi가 꺼져 있습니다. 차량을 다시 시작해 주세요."), true, false, 600, 0);
        stock(ApStatus.State.WAITING, Arrays.asList("내장 Wi-Fi를 찾는 중입니다. 잠시 기다려 주세요."), false, false, 60, 0);
        stock(ApStatus.State.UNRECOGNIZED, Arrays.asList("내장 Wi-Fi가 인식되지 않았습니다.",
                "무선랜카드를 쓰는 차량이면 시계를 길게 눌러 ‘Wi-Fi 표시’를 ‘동글 AP’로 바꿔 주세요."), false, false, 600, 1);
        stock(ApStatus.State.UNKNOWN, Arrays.asList("내장 Wi-Fi 상태를 읽을 수 없습니다."), true, null, 600, -1);
        checks++;
        if (!ApStatus.ok(ApStatus.stock(true, true, 9)).startsWith("내장 Wi-Fi")) throw new AssertionError("stock ok line");
        checks++;
        if (!ApStatus.ok(ApStatus.read("100 ready ok", 120)).startsWith("무선랜카드")) throw new AssertionError("dongle ok line");

        links(0);
        links(0, "  sl  local_address rem_address   st tx_queue rx_queue tr tm->when retrnsmt   uid  timeout inode");
        links(1, "   0: 0100A8C0:1B58 0200A8C0:C351 01 00000000:00000000 00:00000000 00000000  1000        0 1");
        links(0, "   0: 0100A8C0:1B58 00000000:0000 0A 00000000:00000000 00:00000000 00000000  1000        0 1");
        links(0, "   0: 0100A8C0:1B59 0200A8C0:C351 01 00000000:00000000 00:00000000 00000000  1000        0 1");
        links(1, "   1: 00000000000000000000000001000000:1B58 00000000000000000000000002000000:D431 01 0 0 0 0");
        System.out.println(checks + " AP status checks passed");
    }
}
