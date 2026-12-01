package kr.drive.home;

/** 1.1.0-beta.3 (Claude, 2026-12-01): reply reading and wake detection of the safety-screen option. */
public final class StartupNoticeCheck {
    private static int cases;

    private static void expect(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        cases++;
    }

    public static void main(String[] args) {
        expect(StartupNotice.outcome("Result: Parcel(00000000    '....')").equals("parcel-zero"), "parcel zero");
        expect(StartupNotice.outcome("Result: Parcel(fffffffb 00000026 00610043 006e006e '....&...C.a.n.n.')")
                .equals("boot-incomplete"), "pre-boot exception");
        expect(StartupNotice.outcome("Cannot broadcast before boot completed").equals("boot-incomplete"), "exception text");
        expect(StartupNotice.outcome("skip package\n").equals("package"), "factory82 package installed");
        expect(StartupNotice.outcome("no service\n").equals("no-service"), "no factory service");
        expect(StartupNotice.outcome("Result: Parcel(00000001 '....')").equals("unverified"), "other reply");
        expect(StartupNotice.outcome(null).equals("unverified"), "no reply");

        expect(!StartupNotice.resumed(-1, 600000), "first tick is not a resume");
        expect(!StartupNotice.resumed(1000, 1000), "awake");
        expect(!StartupNotice.resumed(1000, 1000 + StartupNotice.RESUME_GAP_MS - 1), "short sleep");
        expect(StartupNotice.resumed(1000, 1000 + StartupNotice.RESUME_GAP_MS), "QuickBoot sleep");

        String first = StartupNotice.command(false);
        expect(first.startsWith("[ -d " + StartupNotice.PACKAGE_DIR + " ]"), "package checked first");
        expect(first.indexOf("service check com.hkmc.factory") < first.indexOf("sys.boot_completed")
                && first.indexOf("sys.boot_completed") < first.indexOf("service call com.hkmc.factory 82"), "wait order");
        expect(first.indexOf("service call") == first.lastIndexOf("service call"), "one call per start");
        expect(StartupNotice.command(true).equals("service call com.hkmc.factory 82"), "retry is the call alone");
        System.out.println(cases + " safety notice cases passed");
    }
}
