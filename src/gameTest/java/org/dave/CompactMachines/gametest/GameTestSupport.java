package org.dave.CompactMachines.gametest;

import cpw.mods.fml.common.FMLCommonHandler;

/**
 * Shared assertion and exit plumbing for the in-game test mod.
 *
 * <p>
 * Every check prints one line, so a failing CI log names the assertion without needing the HTML report. The run
 * finishes with a single {@code CM_GAMETEST_OK} or {@code CM_GAMETEST_FAILED} marker and a non-zero exit code on
 * failure; callers that launch the game from Gradle can therefore use the task result directly.
 * </p>
 */
public final class GameTestSupport {

    public static final String OK_MARKER = "CM_GAMETEST_OK";
    public static final String FAIL_MARKER = "CM_GAMETEST_FAILED";

    private static final String PASS_PREFIX = "[CM-GAMETEST] ok   ";
    private static final String FAIL_PREFIX = "[CM-GAMETEST] FAIL ";

    private static int checks;
    private static int failures;

    private GameTestSupport() {}

    public static void reset() {
        checks = 0;
        failures = 0;
    }

    public static void check(String description, boolean condition) {
        checks++;
        if (condition) {
            System.out.println(PASS_PREFIX + description);
        } else {
            failures++;
            System.out.println(FAIL_PREFIX + description);
        }
    }

    public static int checks() {
        return checks;
    }

    public static int failures() {
        return failures;
    }

    /**
     * Prints the summary, the CI marker, and terminates the game with a matching exit code.
     *
     * @param phase the harness that ran, for the log
     */
    public static void finish(String phase) {
        System.out.println("[CM-GAMETEST] " + (checks - failures) + "/" + checks + " " + phase + " checks passed");
        System.out.flush();

        if (failures > 0) {
            System.out.println(FAIL_MARKER + ": " + failures + " assertion(s) failed, see above");
            System.out.flush();
            exit(1);
        } else {
            System.out.println(OK_MARKER);
            System.out.flush();
            exit(0);
        }
    }

    /**
     * Reports an unexpected exception and terminates the game with a failure exit code.
     */
    public static void abort(String phase, Throwable throwable) {
        throwable.printStackTrace();
        System.out.println(FAIL_MARKER + ": " + phase + " harness threw " + throwable);
        System.out.flush();
        exit(1);
    }

    private static void exit(int status) {
        FMLCommonHandler.instance()
            .exitJava(status, false);
    }
}
