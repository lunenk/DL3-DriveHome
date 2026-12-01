package kr.drive.home;

/** 1.1.0-beta.4 (Claude, 2026-12-01): reading the installed-package check and the queue reply for the split-screen option. */
public final class SplitScreenCheck {
    private static int cases;

    private static void expect(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        cases++;
    }

    public static void main(String[] args) {
        // 1.1.0-beta.6: the option installs the HMG-API version and needs HMG-API 1.1.0 (or 1.1.0-rc.10, the same code)
        String v110 = "hmgapi-version 1.1.0\n";
        expect(SplitScreen.parse(0, v110) == SplitScreen.State.STOCK, "HMG-API 1.1.0, nothing installed");
        expect(SplitScreen.parse(0, "hmgapi-version 1.1.0-rc.10\n") == SplitScreen.State.STOCK, "rc.10 counts as 1.1.0");
        expect(SplitScreen.parse(0, "hmgapi-version 1.1.1\n") == SplitScreen.State.STOCK, "1.1.1");
        expect(SplitScreen.parse(0, "hmgapi-version 1.2.0-rc.1\n") == SplitScreen.State.STOCK, "1.2.0-rc.1 is above 1.1.0");
        expect(SplitScreen.parse(0, "hmgapi-version 1.1.0-rc.9\n") == SplitScreen.State.OLD_HMGAPI, "rc.9");
        expect(SplitScreen.parse(0, "hmgapi-version 1.1.0-beta.3\n") == SplitScreen.State.OLD_HMGAPI, "beta");
        expect(SplitScreen.parse(0, "hmgapi-version 1.0.2\n") == SplitScreen.State.OLD_HMGAPI, "1.0.2");
        expect(SplitScreen.parse(0, "hmgapi-installed\n") == SplitScreen.State.OLD_HMGAPI, "installed, no version: refused");
        // 1.1.0-beta.8: the user's car (HMG-API 1.1.0) read as unknown; now built-ins only, and NEMESIS's package-version too
        expect(SplitScreen.parse(0, "hmgapi-installed\nhmgapi-version 1.1.0\nhmgapi-package 1.1.0\n") == SplitScreen.State.STOCK, "both sources");
        expect(SplitScreen.parse(0, "hmgapi-installed\nhmgapi-package 1.1.0\n") == SplitScreen.State.STOCK, "package-version only");
        expect(SplitScreen.parse(0, "hmgapi-installed\nhmgapi-package 1.0.99.10\n") == SplitScreen.State.STOCK, "1.0.99.10 package");
        expect(SplitScreen.parse(0, "hmgapi-installed\nhmgapi-package 1.0.99.9\n") == SplitScreen.State.OLD_HMGAPI, "1.0.99.9 package");
        expect(SplitScreen.parse(0, "hmgapi-installed\nhmgapi-version 1.1.0 (dev)\nhmgapi-package 1.1.0\n") == SplitScreen.State.STOCK,
                "odd installed.txt, good package");
        expect(SplitScreen.parse(0, "hmgapi-installed\r\nhmgapi-version 1.1.0\r\n") == SplitScreen.State.STOCK, "CRLF");
        expect("1.0.2".equals(SplitScreen.hmgapiVersion("hmgapi-installed\nhmgapi-version 1.0.2\n")), "old version for the message");
        expect(SplitScreen.parse(0, "hmgapi-version 1.1.0 (dev)\n") == SplitScreen.State.OLD_HMGAPI, "unknown form: refused");
        expect("1.0.2".equals(SplitScreen.hmgapiVersion("x|\nhmgapi-version 1.0.2\n")), "version for the message");
        expect(SplitScreen.hmgapiVersion("") == null, "no HMG-API: no version");
        expect(SplitScreen.parse(0, "") == SplitScreen.State.NO_HMGAPI, "no HMG-API");
        expect(SplitScreen.parse(0, "hmgapi.gen5w-split-screen-blocker|\n" + v110) == SplitScreen.State.HIDDEN, "installed");
        expect(SplitScreen.parse(0, "hmgapi.gen5w-split-screen-blocker|\n") == SplitScreen.State.HIDDEN,
                "installed, HMG-API gone: can still be removed");
        expect(SplitScreen.parse(0, "mod-only\n" + v110) == SplitScreen.State.HMGAPI, "installed from the HMG-API app");
        expect(SplitScreen.parse(0, "deflight.split-screen-blocker|\n" + v110) == SplitScreen.State.NEMESIS_ONLY, "NEMESIS-only version");
        expect(SplitScreen.parse(0, "deflight.split-screen-blocker|\nhmgapi.gen5w-split-screen-blocker|\n")
                == SplitScreen.State.NEMESIS_ONLY, "both: the NEMESIS-only one goes first");
        expect(SplitScreen.parse(0, "hmgapi.gen5w-split-screen-blocker-old|\n" + v110) == SplitScreen.State.STOCK, "id must match whole");
        expect(SplitScreen.parse(5, "") == SplitScreen.State.UNKNOWN, "failed call");
        expect(SplitScreen.parse(0, null) == SplitScreen.State.UNKNOWN, "no output");
        expect(SplitScreen.queued(0, "queued 12 hmgapi.gen5w-split-screen-blocker\n"), "queued");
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
