package core;

import java.util.*;

/**
 * Immutable summary result of a completed psychometric paradigm administration.
 * Contains scaled 0-100 score, structured metrics map, categorized latency groups,
 * and individual trial records.
 */
public record ParadigmResult(
        ParadigmId id,
        double score0to100,
        LinkedHashMap<String, Object> metrics,
        Map<String, List<Long>> latencyGroups,
        List<TrialRecord> records
) {
    public ParadigmResult {
        Objects.requireNonNull(id, "id cannot be null");
        metrics = (metrics == null) ? new LinkedHashMap<>() : new LinkedHashMap<>(metrics);
        latencyGroups = (latencyGroups == null) ? Collections.emptyMap() : Collections.unmodifiableMap(latencyGroups);
        records = (records == null) ? Collections.emptyList() : List.copyOf(records);
        score0to100 = Math.max(0.0, Math.min(100.0, score0to100));
    }
}
