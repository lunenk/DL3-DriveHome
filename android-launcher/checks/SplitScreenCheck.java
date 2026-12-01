package kr.drive.home;

/** 1.1.0-beta.4 (Claude, 2026-12-01): reading the installed-package check and the queue reply for the split-screen option. */
public final class SplitScreenCheck {
    private static int cases;

    private static void expect(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        cases++;
    }

    public static void main(String[] args) {
        String base = "usb-handler|USB Handler|1|application\nkr.drive.home|드라이브 홈|0|application\n";
        expect(SplitScreen.parse(0, base) == SplitScreen.State.STOCK, "not installed");
        expect(SplitScreen.parse(0, base + "deflight.split-screen-blocker|Gen5W Split Screen Blocker|0|application\n")
                == SplitScreen.State.HIDDEN, "installed");
        expect(SplitScreen.parse(0, base + "hmgapi.gen5w-split-screen-blocker|Gen5W Split Screen Blocker (HMG-API)|0|application\n")
                == SplitScreen.State.HMGAPI, "HMG-API version installed");
        expect(SplitScreen.parse(0, base + "deflight.split-screen-blocker-old|x|0|application\n") == SplitScreen.State.STOCK,
                "id must match whole");
        expect(SplitScreen.parse(0, "deflight.split-screen-blocker|\n") == SplitScreen.State.HIDDEN, "root check output");
        expect(SplitScreen.parse(0, "") == SplitScreen.State.STOCK, "root check, nothing installed");
        expect(SplitScreen.parse(5, base) == SplitScreen.State.UNKNOWN, "failed call");
        expect(SplitScreen.parse(0, null) == SplitScreen.State.UNKNOWN, "no output");
        expect(SplitScreen.queued(0, "queued 12 deflight.split-screen-blocker\n"), "queued");
        expect(!SplitScreen.queued(2, "queued 12 x"), "failed exit");
        expect(!SplitScreen.queued(0, "unknown command queue"), "no queue API");
        expect(SplitScreen.supported(0, "1.17.1\n"), "1.17.1");
        expect(SplitScreen.supported(0, "1.17.2"), "1.17.2");
        expect(SplitScreen.supported(0, "1.18"), "1.18");
        expect(SplitScreen.supported(0, "2.0.0"), "2.0.0");
        expect(!SplitScreen.supported(0, "1.17"), "1.17");
        expect(!SplitScreen.supported(0, "1.16.9"), "1.16.9");
        expect(!SplitScreen.supported(0, "1.16"), "1.16");
        expect(!SplitScreen.supported(0, "1.9.99"), "1.9.99");
        expect(!SplitScreen.supported(0, "unknown command"), "unreadable");
        expect(!SplitScreen.supported(0, ""), "empty");
        expect(!SplitScreen.supported(127, "1.17.2"), "failed call");
        expect(!SplitScreen.supported(0, null), "no output");
        System.out.println(cases + " split screen cases passed");
    }
}
