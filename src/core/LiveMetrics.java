package core;

import java.util.concurrent.atomic.DoubleAccumulator;
import java.util.concurrent.atomic.LongAdder;

/**
 * Thread-safe real-time metric accumulator for heads-up display (HUD) widgets.
 * Leverages lock-free LongAdder and DoubleAccumulator primitives.
 */
public class LiveMetrics {

    private final LongAdder totalTrials = new LongAdder();
    private final LongAdder correctTrials = new LongAdder();
    private final LongAdder totalRtNanos = new LongAdder();
    private final DoubleAccumulator lastRtMillis = new DoubleAccumulator((cur, next) -> next, 0.0);

    public void record(TrialRecord record) {
        if ("INFO".equalsIgnoreCase(record.trial().condition())) return;
        totalTrials.increment();
        if (record.correct()) {
            correctTrials.increment();
        }
        if (!record.response().timedOut()) {
            long rt = record.response().rtNanos();
            totalRtNanos.add(rt);
            lastRtMillis.accumulate(rt / 1_000_000.0);
        }
    }

    public void reset() {
        totalTrials.reset();
        correctTrials.reset();
        totalRtNanos.reset();
        lastRtMillis.reset();
    }

    public long totalTrials() {
        return totalTrials.sum();
    }

    public long correctTrials() {
        return correctTrials.sum();
    }

    public double accuracy() {
        long total = totalTrials.sum();
        return total == 0 ? 0.0 : (double) correctTrials.sum() / total;
    }

    public double meanRtMillis() {
        long total = totalTrials.sum();
        return total == 0 ? 0.0 : (totalRtNanos.sum() / 1_000_000.0) / total;
    }

    public double lastRtMillis() {
        return lastRtMillis.get();
    }
}
