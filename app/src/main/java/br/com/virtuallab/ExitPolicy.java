package br.com.virtuallab;

/** Which closes of an app inside the space deserve a card. Plain Java: ExitPolicyTest runs on the computer. */
final class ExitPolicy {
    enum Kind { NONE, ERROR, ANR, MEMORY, EARLY_EXIT, ENGINE }

    /** An app that leaves by itself this soon did not get to run; after that it is probably the person who left. */
    static final long EARLY_MS = 30_000;
    private static final int FOREGROUND = 100;

    private ExitPolicy() { }

    /**
     * @param reason  ApplicationExitInfo.REASON_*
     * @param status  exit code, or the signal when reason is SIGNALED
     * @param closed  the app itself had closed its last screen
     */
    static Kind kind(int reason, int status, int importance, long lifeMs, boolean closed) {
        boolean front = importance <= FOREGROUND;
        switch (reason) {
            case 4: case 5: case 7: return Kind.ERROR;            // CRASH, CRASH_NATIVE, INITIALIZATION_FAILURE
            case 6: return Kind.ANR;
            case 3: return front ? Kind.MEMORY : Kind.NONE;       // LOW_MEMORY
            case 12: return front ? Kind.ENGINE : Kind.NONE;      // DEPENDENCY_DIED: the engine's service went away
            case 2: if (status == 4 || status == 6 || status == 7 || status == 8 || status == 11) return Kind.ERROR; // SIGNALED by a fault
                return status == 9 && early(front, lifeMs, closed) ? Kind.EARLY_EXIT : Kind.NONE;
            case 1: return early(front, lifeMs, closed) ? Kind.EARLY_EXIT : Kind.NONE; // EXIT_SELF
            default: return Kind.NONE;                            // the person, an update, the system
        }
    }

    private static boolean early(boolean front, long lifeMs, boolean closed) { return front && !closed && lifeMs >= 0 && lifeMs < EARLY_MS; }
}
