package core;

import java.util.Objects;

/**
 * Immutable log record of an executed trial, linking trial stimulus, participant response,
 * correctness evaluation, and epoch timestamp in nanoseconds.
 */
public record TrialRecord(
        Trial trial,
        Response response,
        boolean correct,
        long timestampNanos
) {
    public TrialRecord {
        Objects.requireNonNull(trial, "trial cannot be null");
        Objects.requireNonNull(response, "response cannot be null");
    }

    public double rtMillis() {
        return response.rtNanos() / 1_000_000.0;
    }
}
