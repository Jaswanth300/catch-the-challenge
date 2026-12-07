package core;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.DoubleAccumulator;
import java.util.concurrent.atomic.LongAdder;

/**
 * Sub-millisecond psychometric clock and high-precision timer.
 * Eliminates OS scheduler jitter via a hybrid delay-spin pipeline:
 * schedules wake-up early via ScheduledExecutorService, then spins with Thread.onSpinWait()
 * to achieve nano-accurate stimulus presentation and timeout triggers.
 */
public class PrecisionClock implements AutoCloseable {

    private static final long SPIN_BUFFER_NANOS = 1_500_000L; // 1.5ms pre-wake spin window
    private static final double EWMA_ALPHA = 0.15;

    private final ScheduledExecutorService scheduler;
    private final double callOverheadNanos;

    private final LongAdder scheduledCount = new LongAdder();
    private final LongAdder executedCount = new LongAdder();
    private final DoubleAccumulator ewmaLatenessNanos = new DoubleAccumulator((cur, next) ->
            cur == 0.0 ? next : (EWMA_ALPHA * next + (1.0 - EWMA_ALPHA) * cur), 0.0);
    private final AtomicLong maxLatenessNanos = new AtomicLong(0);

    public record Diagnostics(
            long scheduledCount,
            long executedCount,
            double callOverheadNanos,
            double ewmaLatenessNanos,
            long maxLatenessNanos
    ) {}

    public PrecisionClock() {
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "PrecisionClock-Scheduler");
            t.setDaemon(true);
            t.setPriority(Thread.MAX_PRIORITY);
            return t;
        });

        // Startup calibration
        this.callOverheadNanos = calibrateCallOverhead();
    }

    private double calibrateCallOverhead() {
        long start = System.nanoTime();
        int iterations = 10_000;
        long sum = 0;
        for (int i = 0; i < iterations; i++) {
            sum += System.nanoTime();
        }
        long duration = System.nanoTime() - start;
        // prevent dead-code elimination
        if (sum == 0) System.out.print("");
        return (double) duration / iterations;
    }

    /**
     * @return Current timestamp in nanoseconds from System.nanoTime().
     */
    public long nowNanos() {
        return System.nanoTime();
    }

    /**
     * Measures elapsed duration in milliseconds between two nano timestamps.
     */
    public double elapsedMillis(long startNanos, long endNanos) {
        return (endNanos - startNanos) / 1_000_000.0;
    }

    /**
     * Schedules a task to execute at or immediately after targetNanos.
     * Uses hybrid scheduled wake + spin-wait for sub-millisecond precision.
     *
     * @param targetNanos Absolute target timestamp from nowNanos().
     * @param task Task to execute.
     * @return ScheduledFuture for the scheduled step.
     */
    public ScheduledFuture<?> scheduleAt(long targetNanos, Runnable task) {
        scheduledCount.increment();
        long now = System.nanoTime();
        long remaining = targetNanos - now;

        long lead = SPIN_BUFFER_NANOS + (long) Math.max(0, ewmaLatenessNanos.get());

        if (remaining <= lead) {
            // Within spin window: schedule immediately to spin and run
            return scheduler.schedule(() -> {
                spinUntil(targetNanos);
                executedCount.increment();
                task.run();
            }, 0, TimeUnit.NANOSECONDS);
        }

        long delayNanos = remaining - lead;
        return scheduler.schedule(() -> {
            long wakeTime = System.nanoTime();
            long wakeLateness = wakeTime - (targetNanos - lead);
            if (wakeLateness > 0) {
                ewmaLatenessNanos.accumulate(wakeLateness);
                maxLatenessNanos.accumulateAndGet(wakeLateness, Math::max);
            }

            spinUntil(targetNanos);
            executedCount.increment();
            task.run();
        }, delayNanos, TimeUnit.NANOSECONDS);
    }

    private void spinUntil(long targetNanos) {
        while (System.nanoTime() < targetNanos) {
            Thread.onSpinWait();
        }
    }

    /**
     * @return Snapshot of timing diagnostics and scheduler health.
     */
    public Diagnostics diagnostics() {
        return new Diagnostics(
                scheduledCount.sum(),
                executedCount.sum(),
                callOverheadNanos,
                ewmaLatenessNanos.get(),
                maxLatenessNanos.get()
        );
    }

    @Override
    public void close() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(200, TimeUnit.MILLISECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
