package core;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable aggregated session result covering an assessment battery.
 */
public record SessionSummary(
        String candidateName,
        String registerNo,
        String department,
        long startedAtNanos,
        long completedAtNanos,
        Map<ParadigmId, ParadigmResult> results,
        double compositeCq,
        int percentile
) {
    public SessionSummary {
        candidateName = (candidateName == null) ? "Unknown" : candidateName;
        registerNo = (registerNo == null) ? "000000000" : registerNo;
        department = (department == null) ? "General" : department;
        results = (results == null) ? Collections.emptyMap() : Collections.unmodifiableMap(results);
    }
}
