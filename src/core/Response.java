package core;

/**
 * Immutable participant response record.
 * Tracks user input, reaction time in nanoseconds, timeout flags, and hint counts.
 */
public record Response(
        String answer,
        long rtNanos,
        boolean timedOut,
        int hints
) {
    public static Response timeout(long timeoutNanos) {
        return new Response("", timeoutNanos, true, 0);
    }

    public static Response answer(String answer, long rtNanos) {
        return new Response(answer, rtNanos, false, 0);
    }

    public static Response answerWithHints(String answer, long rtNanos, int hints) {
        return new Response(answer, rtNanos, false, hints);
    }
}
