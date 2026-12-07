package core;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

/**
 * Reusable template method base class for psychometric paradigms.
 * Manages trial queues, thread-safe record logging, and psychometric aggregation helpers.
 */
public abstract class AbstractParadigm implements Paradigm {

    public static final String WITHHOLD_SENTINEL = "WITHHOLD";

    protected final ParadigmId id;
    protected final Deque<Trial> pendingTrials = new ConcurrentLinkedDeque<>();
    protected final ConcurrentLinkedQueue<TrialRecord> trialLog = new ConcurrentLinkedQueue<>();
    protected int currentBlock = 0;

    protected AbstractParadigm(ParadigmId id) {
        this.id = Objects.requireNonNull(id, "id cannot be null");
    }

    @Override
    public ParadigmId id() {
        return id;
    }

    @Override
    public Trial next() {
        if (pendingTrials.isEmpty()) {
            refill(++currentBlock);
        }
        return pendingTrials.pollFirst();
    }

    /**
     * Hook to populate pendingTrials for the specified block.
     * If no more trials remain, leaving pendingTrials empty signals completion.
     *
     * @param block 1-based block index.
     */
    protected abstract void refill(int block);

    @Override
    public TrialRecord submit(Trial trial, Response response) {
        boolean correct = isCorrect(trial, response);
        TrialRecord record = new TrialRecord(trial, response, correct, System.nanoTime());
        trialLog.add(record);
        onOutcome(record);
        return record;
    }

    /**
     * Evaluates response correctness against trial targets.
     * Supports standard string equality, case-insensitivity, and WITHHOLD sentinels.
     */
    protected boolean isCorrect(Trial trial, Response response) {
        if (trial == null || response == null) return false;

        // Special handling for No-Go WITHHOLD sentinel: correct when participant did not respond or timed out
        if (WITHHOLD_SENTINEL.equalsIgnoreCase(trial.correct())) {
            return response.timedOut() || response.answer() == null || response.answer().trim().isEmpty();
        }

        if (response.timedOut()) {
            return false;
        }

        String target = trial.correct().trim();
        String userAns = (response.answer() == null) ? "" : response.answer().trim();
        return target.equalsIgnoreCase(userAns);
    }

    /**
     * Hook called immediately after a trial outcome is logged.
     * Ideal for advancing adaptive staircases or updating running tallies.
     */
    protected void onOutcome(TrialRecord record) {
        // Default no-op
    }

    @Override
    public Optional<String> hint(Trial trial, int hintsSoFar) {
        return Optional.empty();
    }

    /**
     * @return 0-100 normalized score computed from recorded trials.
     */
    protected abstract double scoreOf();

    // ==========================================
    // Aggregation & Psychometric Helper Methods
    // ==========================================

    public List<TrialRecord> records() {
        return List.copyOf(trialLog);
    }

    public List<TrialRecord> nonInfoRecords() {
        return trialLog.stream()
                .filter(r -> !"INFO".equalsIgnoreCase(r.trial().condition()))
                .collect(Collectors.toList());
    }

    public double accuracy() {
        List<TrialRecord> valid = nonInfoRecords();
        if (valid.isEmpty()) return 0.0;
        long correct = valid.stream().filter(TrialRecord::correct).count();
        return (double) correct / valid.size();
    }

    public List<Long> correctTrialRtsNanos() {
        return trialLog.stream()
                .filter(r -> !"INFO".equalsIgnoreCase(r.trial().condition()))
                .filter(TrialRecord::correct)
                .filter(r -> !r.response().timedOut())
                .map(r -> r.response().rtNanos())
                .collect(Collectors.toList());
    }

    public Map<String, List<Long>> groupLatenciesByCondition() {
        Map<String, List<Long>> map = new LinkedHashMap<>();
        for (TrialRecord r : trialLog) {
            if ("INFO".equalsIgnoreCase(r.trial().condition())) continue;
            if (r.correct() && !r.response().timedOut()) {
                map.computeIfAbsent(r.trial().condition(), k -> new ArrayList<>())
                        .add(r.response().rtNanos());
            }
        }
        return map;
    }
}
